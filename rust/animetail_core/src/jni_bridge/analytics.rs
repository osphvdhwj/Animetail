//! JNI exports for recommendation and library analytics operations.
//!
//! The exported names are part of the Kotlin/Rust JNI contract and are checked
//! by the repository's JNI parity script.

use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JDoubleArray, JObjectArray, JString};
use jni::sys::{jdouble, jint, jintArray};
use jni::JNIEnv;

use crate::{recommend, stats};

fn extract_jstring(env: &mut JNIEnv<'_>, value: &JString<'_>) -> Option<String> {
    if value.is_null() {
        return None;
    }
    env.get_string(value).ok().map(String::from)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeRankByGenreAffinity<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    target_genres: JString<'local>,
    candidate_genres: JObjectArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty_array = |env: &JNIEnv<'_>| -> jintArray {
            env.new_int_array(0)
                .map(|arr| arr.into_raw())
                .unwrap_or(std::ptr::null_mut())
        };

        let Some(target) = extract_jstring(&mut env, &target_genres) else {
            return empty_array(&env);
        };
        if candidate_genres.is_null() {
            return empty_array(&env);
        }

        let len = match env.get_array_length(&candidate_genres) {
            Ok(n) if n > 0 => n as usize,
            _ => return empty_array(&env),
        };

        let mut vec = Vec::with_capacity(len);
        for i in 0..len {
            let elem = match env.get_object_array_element(&candidate_genres, i as i32) {
                Ok(obj) => obj,
                Err(_) => {
                    vec.push(String::new());
                    continue;
                }
            };
            if elem.is_null() {
                vec.push(String::new());
                continue;
            }
            let jstr = JString::from(elem);
            let s = env.get_string(&jstr).ok().map(String::from).unwrap_or_default();
            let _ = env.delete_local_ref(jstr);
            vec.push(s);
        }

        let ranked = recommend::rank_by_genre_affinity(&target, &vec);
        let Ok(out) = env.new_int_array(ranked.len() as i32) else {
            return std::ptr::null_mut();
        };
        if !ranked.is_empty() && env.set_int_array_region(&out, 0, &ranked).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeTopTagCounts<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    raw_tag_lists: JObjectArray<'local>,
    top_n: jint,
) -> jni::sys::jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let Ok(str_class) = env.find_class("java/lang/String") else {
            return std::ptr::null_mut();
        };
        let Ok(empty_str) = env.new_string("") else {
            return std::ptr::null_mut();
        };

        if raw_tag_lists.is_null() || top_n <= 0 {
            return env
                .new_object_array(0, &str_class, &empty_str)
                .map(|a| a.into_raw())
                .unwrap_or(std::ptr::null_mut());
        }
        let len = match env.get_array_length(&raw_tag_lists) {
            Ok(n) if n > 0 => n as usize,
            _ => {
                return env
                    .new_object_array(0, &str_class, &empty_str)
                    .map(|a| a.into_raw())
                    .unwrap_or(std::ptr::null_mut());
            }
        };

        let mut vec = Vec::with_capacity(len);
        for i in 0..len {
            let elem = match env.get_object_array_element(&raw_tag_lists, i as i32) {
                Ok(obj) => obj,
                Err(_) => continue,
            };
            if elem.is_null() {
                continue;
            }
            let jstr = JString::from(elem);
            if let Ok(s) = env.get_string(&jstr) {
                vec.push(String::from(s));
            }
            let _ = env.delete_local_ref(jstr);
        }

        let top = stats::top_tag_counts(&vec, top_n as usize);
        let Ok(out) = env.new_object_array(top.len() as i32, &str_class, &empty_str) else {
            return std::ptr::null_mut();
        };
        for (idx, (tag, count)) in top.iter().enumerate() {
            if let Ok(encoded) = env.new_string(format!("{tag}\t{count}")) {
                let _ = env.set_object_array_element(&out, idx as i32, &encoded);
                let _ = env.delete_local_ref(encoded);
            }
        }
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeScoreHistogram10<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    scores: JDoubleArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let len = if scores.is_null() {
            0
        } else {
            env.get_array_length(&scores).unwrap_or(0).max(0) as usize
        };
        let mut buf = vec![0.0 as jdouble; len];
        if len > 0 && env.get_double_array_region(&scores, 0, &mut buf).is_err() {
            buf.clear();
        }
        let hist = stats::score_histogram_10(&buf);
        let Ok(out) = env.new_int_array(10) else {
            return std::ptr::null_mut();
        };
        if env.set_int_array_region(&out, 0, &hist).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeClassifyLibraryFormats<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, values: JObjectArray<'local>, media_type: jint,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        if values.is_null() {
            return env.new_int_array(0).map(|a| a.into_raw()).unwrap_or(std::ptr::null_mut());
        }
        let len = env.get_array_length(&values).unwrap_or(0).max(0) as usize;
        let mut input = Vec::with_capacity(len);
        for i in 0..len {
            let item = match env.get_object_array_element(&values, i as i32) {
                Ok(item) => item,
                Err(_) => { input.push(String::new()); continue; }
            };
            if item.is_null() { input.push(String::new()); continue; }
            let value = JString::from(item);
            input.push(env.get_string(&value).ok().map(String::from).unwrap_or_default());
            let _ = env.delete_local_ref(value);
        }
        let output: Vec<jint> = input.iter().map(|v| stats::classify_library_format(v, media_type)).collect();
        let Ok(array) = env.new_int_array(output.len() as i32) else { return std::ptr::null_mut(); };
        if !output.is_empty() && env.set_int_array_region(&array, 0, &output).is_err() { return std::ptr::null_mut(); }
        array.into_raw()
    })).unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeTopValueCounts<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, values: JObjectArray<'local>, top_n: jint,
) -> jni::sys::jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let Ok(str_class) = env.find_class("java/lang/String") else { return std::ptr::null_mut(); };
        let Ok(empty) = env.new_string("") else { return std::ptr::null_mut(); };
        if values.is_null() || top_n <= 0 {
            return env.new_object_array(0, &str_class, &empty).map(|a| a.into_raw()).unwrap_or(std::ptr::null_mut());
        }
        let len = env.get_array_length(&values).unwrap_or(0).max(0) as usize;
        let mut input = Vec::with_capacity(len);
        for i in 0..len {
            let Ok(item) = env.get_object_array_element(&values, i as i32) else { continue; };
            if item.is_null() { continue; }
            let value = JString::from(item);
            input.push(env.get_string(&value).ok().map(String::from).unwrap_or_default());
            let _ = env.delete_local_ref(value);
        }
        let top = stats::top_value_counts(&input, top_n as usize);
        let Ok(output) = env.new_object_array(top.len() as i32, &str_class, &empty) else { return std::ptr::null_mut(); };
        for (index, (value, count)) in top.iter().enumerate() {
            if let Ok(encoded) = env.new_string(format!("{value}\t{count}")) {
                let _ = env.set_object_array_element(&output, index as i32, &encoded);
                let _ = env.delete_local_ref(encoded);
            }
        }
        output.into_raw()
    })).unwrap_or(std::ptr::null_mut())
}
