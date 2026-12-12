use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JDoubleArray, JIntArray, JLongArray, JObjectArray};
use jni::sys::{jboolean, jint, jintArray, jlong, JNI_TRUE};
use jni::JNIEnv;

use crate::library;

fn collect_jstring_array(env: &mut JNIEnv<'_>, arr: &JObjectArray<'_>) -> Vec<String> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = match env.get_array_length(arr) {
        Ok(n) if n > 0 => n as usize,
        _ => return Vec::new(),
    };
    let mut vec = Vec::with_capacity(len);
    for i in 0..len {
        let elem = match env.get_object_array_element(arr, i as i32) {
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
        let jstr = jni::objects::JString::from(elem);
        let value = env.get_string(&jstr).ok().map(String::from).unwrap_or_default();
        let _ = env.delete_local_ref(jstr);
        vec.push(value);
    }
    vec
}

fn collect_jint_array(env: &JNIEnv<'_>, arr: &JIntArray<'_>) -> Vec<i32> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = env.get_array_length(arr).unwrap_or(0).max(0) as usize;
    let mut values = vec![0i32; len];
    if len > 0 && env.get_int_array_region(arr, 0, &mut values).is_err() {
        values.clear();
    }
    values
}

fn collect_jlong_array(env: &JNIEnv<'_>, arr: &JLongArray<'_>) -> Vec<i64> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = match env.get_array_length(arr) {
        Ok(n) if n > 0 => n as usize,
        _ => return Vec::new(),
    };
    let mut values = vec![0_i64; len];
    if env.get_long_array_region(arr, 0, &mut values).is_err() {
        return Vec::new();
    }
    values
}

fn collect_jdouble_array(env: &JNIEnv<'_>, arr: &JDoubleArray<'_>) -> Vec<f64> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = env.get_array_length(arr).unwrap_or(0).max(0) as usize;
    let mut values = vec![0.0f64; len];
    if len > 0 && env.get_double_array_region(arr, 0, &mut values).is_err() {
        values.clear();
    }
    values
}

fn int_slice_to_jint_array(env: &JNIEnv<'_>, values: &[i32]) -> jintArray {
    let Ok(out) = env.new_int_array(values.len() as i32) else {
        return std::ptr::null_mut();
    };
    if !values.is_empty() && env.set_int_array_region(&out, 0, values).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterLibraryIndices<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    flags_bitmask: JIntArray<'local>,
    filter_modes: JIntArray<'local>,
    item_track_masks: JLongArray<'local>,
    included_track_mask: jlong,
    excluded_track_mask: jlong,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let flags = collect_jint_array(&env, &flags_bitmask);
        let modes = collect_jint_array(&env, &filter_modes);
        let track_masks = collect_jlong_array(&env, &item_track_masks);
        let res = library::filter_library_indices(
            &flags,
            &modes,
            &track_masks,
            included_track_mask,
            excluded_track_mask,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeSortLibraryIndices<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    titles: JObjectArray<'local>,
    last_viewed: JLongArray<'local>,
    last_update: JLongArray<'local>,
    unviewed_count: JLongArray<'local>,
    total_count: JLongArray<'local>,
    latest_upload: JLongArray<'local>,
    fetched_at: JLongArray<'local>,
    date_added: JLongArray<'local>,
    tracker_score: JDoubleArray<'local>,
    airing_at: JLongArray<'local>,
    sort_type: jint,
    ascending: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let titles_vec = collect_jstring_array(&mut env, &titles);
        let lv = collect_jlong_array(&env, &last_viewed);
        let lu = collect_jlong_array(&env, &last_update);
        let uv = collect_jlong_array(&env, &unviewed_count);
        let tc = collect_jlong_array(&env, &total_count);
        let lat = collect_jlong_array(&env, &latest_upload);
        let fa = collect_jlong_array(&env, &fetched_at);
        let da = collect_jlong_array(&env, &date_added);
        let ts = collect_jdouble_array(&env, &tracker_score);
        let air = collect_jlong_array(&env, &airing_at);
        let res = library::sort_library_indices(
            &titles_vec,
            &lv,
            &lu,
            &uv,
            &tc,
            &lat,
            &fa,
            &da,
            &ts,
            &air,
            sort_type,
            ascending == JNI_TRUE,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateLibraryUpdateFilters<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    flags_bitmask: JIntArray<'local>,
    restrictions_mask: jint,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let flags = collect_jint_array(&env, &flags_bitmask);
        let res = library::evaluate_library_update_filters(&flags, restrictions_mask);
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterLibraryCategoryIndices<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    category_ids: JLongArray<'local>,
    selected_category_id: jlong,
    included_category_ids: JLongArray<'local>,
    excluded_category_ids: JLongArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let categories = collect_jlong_array(&env, &category_ids);
        let included = collect_jlong_array(&env, &included_category_ids);
        let excluded = collect_jlong_array(&env, &excluded_category_ids);
        let result = library::filter_library_category_indices(
            &categories,
            selected_category_id,
            &included,
            &excluded,
        );
        int_slice_to_jint_array(&env, &result)
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterLibraryValueIndices<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    values: JLongArray<'local>,
    selected_value: jlong,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let values = collect_jlong_array(&env, &values);
        let result = library::filter_library_value_indices(&values, selected_value);
        int_slice_to_jint_array(&env, &result)
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterLibraryStringIndices<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    values: JObjectArray<'local>,
    selected_value: jni::objects::JString<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let values = collect_jstring_array(&mut env, &values);
        let selected = env.get_string(&selected_value).ok().map(String::from).unwrap_or_default();
        let result = library::filter_library_string_indices(&values, &selected);
        int_slice_to_jint_array(&env, &result)
    }))
    .unwrap_or(std::ptr::null_mut())
}
