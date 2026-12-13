//! Focused JNI boundary for deep search.
//! Kotlin native method names are preserved as part of the RustCoreEngine contract.

use super::*;

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeCleanDeepSearchTitle<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    title: JString<'local>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let raw = extract_jstring(&mut env, &title).unwrap_or_default();
        let cleaned = migration::clean_deep_search_title(&raw);
        env.new_string(cleaned)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut())
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeBuildDeepSearchQueries<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    cleaned_title: JString<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let cleaned = extract_jstring(&mut env, &cleaned_title).unwrap_or_default();
        let queries = migration::build_deep_search_queries(&cleaned);
        strings_to_jobject_array(&mut env, &queries)
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeBatchCanonicalHashes<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    titles: JObjectArray<'local>,
) -> jlongArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty = |env: &JNIEnv<'_>| -> jlongArray {
            env.new_long_array(0)
                .map(|a| a.into_raw())
                .unwrap_or(std::ptr::null_mut())
        };
        if titles.is_null() {
            return empty(&env);
        }
        let len = match env.get_array_length(&titles) {
            Ok(n) if n > 0 => n as usize,
            _ => return empty(&env),
        };
        let mut vec = Vec::with_capacity(len);
        for i in 0..len {
            let elem = match env.get_object_array_element(&titles, i as i32) {
                Ok(obj) if !obj.is_null() => obj,
                _ => {
                    vec.push(String::new());
                    continue;
                }
            };
            let jstr = JString::from(elem);
            let s = env.get_string(&jstr).ok().map(String::from).unwrap_or_default();
            let _ = env.delete_local_ref(jstr);
            vec.push(s);
        }
        let hashes = title::batch_canonical_hashes(&vec);
        let out = match env.new_long_array(hashes.len() as i32) {
            Ok(a) => a,
            Err(_) => return empty(&env),
        };
        let _ = env.set_long_array_region(&out, 0, &hashes);
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterHistoryIndices<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    header_epoch_days: JLongArray<'local>,
    min_epoch_day: jlong,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty = |env: &JNIEnv<'_>| -> jintArray {
            env.new_int_array(0)
                .map(|a| a.into_raw())
                .unwrap_or(std::ptr::null_mut())
        };
        if header_epoch_days.is_null() {
            return empty(&env);
        }
        let len = match env.get_array_length(&header_epoch_days) {
            Ok(n) if n > 0 => n as usize,
            _ => return empty(&env),
        };
        let mut buf = vec![0i64; len];
        if env.get_long_array_region(&header_epoch_days, 0, &mut buf).is_err() {
            return empty(&env);
        }
        let kept = library::filter_history_indices(&buf, min_epoch_day);
        let out = match env.new_int_array(kept.len() as i32) {
            Ok(a) => a,
            Err(_) => return empty(&env),
        };
        let _ = env.set_int_array_region(&out, 0, &kept);
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeParseLibrarySearchTokens<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, query: JString<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let raw = extract_jstring(&mut env, &query).unwrap_or_default();
        let (positive_count, negative_tokens) = search::parse_library_search_tokens(&raw);
        let mut encoded = Vec::with_capacity(negative_tokens.len() + 1);
        encoded.push(positive_count.to_string());
        encoded.extend(negative_tokens);
        strings_to_jobject_array(&mut env, &encoded)
    })).unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeTokenizeLibrarySearchQuery<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    query: JString<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let raw = extract_jstring(&mut env, &query).unwrap_or_default();
        let tokens = crate::library_search::tokenize_library_search(&raw);
        let mut encoded = Vec::with_capacity(tokens.len() * 4);
        for token in &tokens { token.encode(&mut encoded); }
        strings_to_jobject_array(&mut env, &encoded)
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeParseLibrarySearchQuery<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    query: JString<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let raw = extract_jstring(&mut env, &query).unwrap_or_default();
        let encoded = crate::library_search::parse_library_search_query(&raw);
        strings_to_jobject_array(&mut env, &encoded)
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeShouldDownloadNewItems<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    favorite: jboolean,
    category_ids: JLongArray<'local>,
    included_category_ids: JLongArray<'local>,
    excluded_category_ids: JLongArray<'local>,
) -> jboolean {
    catch_unwind(AssertUnwindSafe(|| {
        let read_ids = |env: &mut JNIEnv<'local>, array: &JLongArray<'local>| -> Option<Vec<i64>> {
            if array.is_null() { return Some(Vec::new()); }
            let len = env.get_array_length(array).ok()? as usize;
            let mut values = vec![0i64; len];
            if len > 0 && env.get_long_array_region(array, 0, &mut values).is_err() {
                return None;
            }
            Some(values)
        };
        let categories = match read_ids(&mut env, &category_ids) { Some(v) => v, None => return 0 };
        let included = match read_ids(&mut env, &included_category_ids) { Some(v) => v, None => return 0 };
        let excluded = match read_ids(&mut env, &excluded_category_ids) { Some(v) => v, None => return 0 };
        if crate::downloader::should_download_new_items(favorite != 0, &categories, &included, &excluded) { 1 } else { 0 }
    }))
    .unwrap_or(0)
}
