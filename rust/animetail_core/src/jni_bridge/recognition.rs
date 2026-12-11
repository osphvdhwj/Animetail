//! JNI exports for episode, chapter, and season recognition.
//!
//! Keep this boundary aligned with the matching Kotlin declarations and the
//! pure Rust recognition implementation in the parent crate.

use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JDoubleArray, JObjectArray, JString};
use jni::sys::{jboolean, jdouble, jdoubleArray, JNI_TRUE};
use jni::JNIEnv;

use crate::recognition as recognition_engine;

fn extract_jstring(env: &mut JNIEnv<'_>, value: &JString<'_>) -> Option<String> {
    if value.is_null() {
        return None;
    }
    env.get_string(value).ok().map(String::from)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeBatchParseEntryNumbers<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    media_title: JString<'local>,
    entry_names: JObjectArray<'local>,
    existing_numbers: JDoubleArray<'local>,
    is_anime: jboolean,
) -> jdoubleArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty_array = |env: &JNIEnv<'_>| -> jdoubleArray {
            env.new_double_array(0)
                .map(|arr| arr.into_raw())
                .unwrap_or(std::ptr::null_mut())
        };

        if entry_names.is_null() {
            return empty_array(&env);
        }

        let len = match env.get_array_length(&entry_names) {
            Ok(n) if n > 0 => n as usize,
            _ => return empty_array(&env),
        };

        let title_str = extract_jstring(&mut env, &media_title).unwrap_or_default();

        let mut names = Vec::with_capacity(len);
        for i in 0..len {
            let elem = match env.get_object_array_element(&entry_names, i as i32) {
                Ok(obj) => obj,
                Err(_) => {
                    names.push(String::new());
                    continue;
                }
            };
            if elem.is_null() {
                names.push(String::new());
                continue;
            }
            let jstr = JString::from(elem);
            let s = env.get_string(&jstr).ok().map(String::from).unwrap_or_default();
            let _ = env.delete_local_ref(jstr);
            names.push(s);
        }

        let mut existing = vec![-1.0f64; len];
        if !existing_numbers.is_null() {
            let existing_len = env.get_array_length(&existing_numbers).unwrap_or(0).max(0) as usize;
            let copy_len = len.min(existing_len);
            if copy_len > 0 {
                let mut tmp = vec![0.0 as jdouble; copy_len];
                if env.get_double_array_region(&existing_numbers, 0, &mut tmp).is_ok() {
                    existing[..copy_len].copy_from_slice(&tmp[..copy_len]);
                }
            }
        }

        let parsed = recognition_engine::batch_parse_entry_numbers(
            &title_str,
            &names,
            &existing,
            is_anime == JNI_TRUE,
        );
        let Ok(out) = env.new_double_array(parsed.len() as i32) else {
            return std::ptr::null_mut();
        };
        if !parsed.is_empty() && env.set_double_array_region(&out, 0, &parsed).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeParseSeasonNumber<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, anime_title: JString<'local>,
    season_name: JString<'local>, existing_number: jdouble,
) -> jdouble {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(title) = extract_jstring(&mut env, &anime_title) else { return existing_number; };
        let Some(name) = extract_jstring(&mut env, &season_name) else { return existing_number; };
        recognition_engine::parse_season_number(&title, &name, existing_number)
    })).unwrap_or(existing_number)
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeBatchParseSeasonNumbers<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    anime_title: JString<'local>,
    season_names: JObjectArray<'local>,
    existing_numbers: JDoubleArray<'local>,
) -> jdoubleArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty_array = |env: &JNIEnv<'_>| -> jdoubleArray {
            env.new_double_array(0).map(|arr| arr.into_raw()).unwrap_or(std::ptr::null_mut())
        };
        if season_names.is_null() { return empty_array(&env); }
        let len = match env.get_array_length(&season_names) {
            Ok(n) if n > 0 => n as usize,
            _ => return empty_array(&env),
        };
        let title = extract_jstring(&mut env, &anime_title).unwrap_or_default();
        let mut names = Vec::with_capacity(len);
        for i in 0..len {
            let elem = match env.get_object_array_element(&season_names, i as i32) {
                Ok(obj) => obj,
                Err(_) => { names.push(String::new()); continue; }
            };
            if elem.is_null() { names.push(String::new()); continue; }
            let jstr = JString::from(elem);
            let value = env.get_string(&jstr).ok().map(String::from).unwrap_or_default();
            let _ = env.delete_local_ref(jstr);
            names.push(value);
        }
        let mut existing = vec![-1.0f64; len];
        if !existing_numbers.is_null() {
            let existing_len = env.get_array_length(&existing_numbers).unwrap_or(0).max(0) as usize;
            let copy_len = len.min(existing_len);
            if copy_len > 0 {
                let mut tmp = vec![0.0 as jdouble; copy_len];
                if env.get_double_array_region(&existing_numbers, 0, &mut tmp).is_ok() {
                    existing[..copy_len].copy_from_slice(&tmp[..copy_len]);
                }
            }
        }
        let parsed = recognition_engine::batch_parse_season_numbers(&title, &names, &existing);
        let Ok(out) = env.new_double_array(parsed.len() as i32) else { return std::ptr::null_mut(); };
        if !parsed.is_empty() && env.set_double_array_region(&out, 0, &parsed).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    })).unwrap_or(std::ptr::null_mut())
}

