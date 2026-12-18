use std::panic::{catch_unwind, AssertUnwindSafe};

mod analytics;
mod domain_ops;
mod deep_search;
mod storage_ops;
mod startup_ops;
mod sync_restore;
mod feed_catalog;
mod selection_ops;
mod reader_ops;
mod local_metadata;
mod local_format;
mod recognition;
mod player_session;
mod playback_controls;
#[path = "jni_bridge/library.rs"]
mod library_ops;

use jni::objects::{JObject, JClass, JDoubleArray, JFloatArray, JIntArray, JLongArray, JObjectArray, JString};
use jni::sys::{
    jboolean, jfloat, jfloatArray, jint, jintArray, jlong, jlongArray,
    jobjectArray, jstring, JNI_FALSE, JNI_TRUE,
};
use jni::JNIEnv;

use crate::{
    classify, downloader, entries, episode, library, main_nav, migration, player,
    reader, search, startup, storage_path, sync, title,
    track_parse, track_status, ENGINE_VERSION,
};

fn extract_jstring(env: &mut JNIEnv<'_>, s: &JString<'_>) -> Option<String> {
    if s.is_null() {
        return None;
    }
    env.get_string(s).ok().map(String::from)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEngineVersion<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        env.new_string(ENGINE_VERSION)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut())
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFuzzyScore<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    query: JString<'local>,
    candidate: JString<'local>,
) -> jfloat {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(q) = extract_jstring(&mut env, &query) else {
            return 0.0;
        };
        let Some(c) = extract_jstring(&mut env, &candidate) else {
            return 0.0;
        };
        search::fuzzy_score(&q, &c)
    }))
    .unwrap_or(0.0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeBatchFuzzyScores<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, query: JString<'local>, candidates: JObjectArray<'local>,
) -> jfloatArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty = |env: &JNIEnv<'_>| env.new_float_array(0).map(|a| a.into_raw()).unwrap_or(std::ptr::null_mut());
        let Some(q) = extract_jstring(&mut env, &query) else { return empty(&env); };
        if candidates.is_null() { return empty(&env); }
        let len = match env.get_array_length(&candidates) { Ok(n) => n as usize, Err(_) => return empty(&env) };
        if len == 0 { return empty(&env); }
        let mut values = Vec::with_capacity(len);
        for index in 0..len {
            let value = match env.get_object_array_element(&candidates, index as i32) {
                Ok(object) if !object.is_null() => {
                    let string = JString::from(object);
                    let text = env.get_string(&string).ok().map(String::from).unwrap_or_default();
                    let _ = env.delete_local_ref(string);
                    text
                }
                _ => String::new(),
            };
            values.push(value);
        }
        let scores = search::batch_fuzzy_scores(&q, &values);
        let Ok(output) = env.new_float_array(scores.len() as i32) else { return std::ptr::null_mut(); };
        if env.set_float_array_region(&output, 0, &scores).is_err() { return std::ptr::null_mut(); }
        output.into_raw()
    })).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeRankIndices<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    query: JString<'local>,
    candidates: JObjectArray<'local>,
    min_score: jfloat,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty_array = |env: &JNIEnv<'_>| -> jintArray {
            env.new_int_array(0)
                .map(|arr| arr.into_raw())
                .unwrap_or(std::ptr::null_mut())
        };

        let Some(q) = extract_jstring(&mut env, &query) else {
            return empty_array(&env);
        };
        if candidates.is_null() {
            return empty_array(&env);
        }

        let len = match env.get_array_length(&candidates) {
            Ok(n) if n > 0 => n as usize,
            _ => return empty_array(&env),
        };

        let mut cand_vec = Vec::with_capacity(len);
        for i in 0..len {
            let elem = match env.get_object_array_element(&candidates, i as i32) {
                Ok(obj) => obj,
                Err(_) => {
                    cand_vec.push(String::new());
                    continue;
                }
            };
            if elem.is_null() {
                cand_vec.push(String::new());
                continue;
            }
            let jstr = JString::from(elem);
            let s = env.get_string(&jstr).ok().map(String::from).unwrap_or_default();
            let _ = env.delete_local_ref(jstr);
            cand_vec.push(s);
        }

        let ranked = search::rank_indices(&q, &cand_vec, min_score);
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
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeCanonicalTitle<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    raw: JString<'local>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(input) = extract_jstring(&mut env, &raw) else {
            return env
                .new_string("")
                .map(|s| s.into_raw())
                .unwrap_or(std::ptr::null_mut());
        };
        let canonical = title::canonical_title(&input);
        env.new_string(&canonical)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut())
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFastHash64<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    input: JString<'local>,
) -> jlong {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(text) = extract_jstring(&mut env, &input) else {
            return 0;
        };
        title::fast_hash64(&text) as jlong
    }))
    .unwrap_or(0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeExtractMediaNumber<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    raw: JString<'local>,
) -> jfloat {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(text) = extract_jstring(&mut env, &raw) else {
            return -1.0;
        };
        episode::extract_media_number(&text)
    }))
    .unwrap_or(-1.0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeNaturalSortIndices<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    items: JObjectArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty_array = |env: &JNIEnv<'_>| -> jintArray {
            env.new_int_array(0)
                .map(|arr| arr.into_raw())
                .unwrap_or(std::ptr::null_mut())
        };

        if items.is_null() {
            return empty_array(&env);
        }

        let len = match env.get_array_length(&items) {
            Ok(n) if n > 0 => n as usize,
            _ => return empty_array(&env),
        };

        let mut vec = Vec::with_capacity(len);
        for i in 0..len {
            let elem = match env.get_object_array_element(&items, i as i32) {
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

        let sorted = episode::natural_sort_indices(&vec);
        let Ok(out) = env.new_int_array(sorted.len() as i32) else {
            return std::ptr::null_mut();
        };
        if !sorted.is_empty() && env.set_int_array_region(&out, 0, &sorted).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeClassifyChapterTypes<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    titles: JObjectArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let empty_array = |env: &JNIEnv<'_>| -> jintArray {
            env.new_int_array(0)
                .map(|arr| arr.into_raw())
                .unwrap_or(std::ptr::null_mut())
        };
        if titles.is_null() {
            return empty_array(&env);
        }
        let len = match env.get_array_length(&titles) {
            Ok(n) if n > 0 => n as usize,
            _ => return empty_array(&env),
        };
        let mut vec = Vec::with_capacity(len);
        for i in 0..len {
            let elem = match env.get_object_array_element(&titles, i as i32) {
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
        let types = player::batch_classify_chapter_types(&vec);
        let Ok(out) = env.new_int_array(types.len() as i32) else {
            return std::ptr::null_mut();
        };
        if !types.is_empty() && env.set_int_array_region(&out, 0, &types).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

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
        let jstr = JString::from(elem);
        let s = env.get_string(&jstr).ok().map(String::from).unwrap_or_default();
        let _ = env.delete_local_ref(jstr);
        vec.push(s);
    }
    vec
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePickPreferredTrackIndex<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    track_names: JObjectArray<'local>,
    track_langs: JObjectArray<'local>,
    pref_lang_specs: JObjectArray<'local>,
    whitelist: JObjectArray<'local>,
    blacklist: JObjectArray<'local>,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        let names = collect_jstring_array(&mut env, &track_names);
        let langs = collect_jstring_array(&mut env, &track_langs);
        let prefs = collect_jstring_array(&mut env, &pref_lang_specs);
        let white = collect_jstring_array(&mut env, &whitelist);
        let black = collect_jstring_array(&mut env, &blacklist);
        player::pick_preferred_track_index(&names, &langs, &prefs, &white, &black)
    }))
    .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeClassifyMediaKind<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    title: JString<'local>,
    genres: JString<'local>,
    source_name: JString<'local>,
    is_anime: jboolean,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        let t = extract_jstring(&mut env, &title).unwrap_or_default();
        let g = extract_jstring(&mut env, &genres).unwrap_or_default();
        let s = extract_jstring(&mut env, &source_name).unwrap_or_default();
        classify::classify_media_kind(&t, &g, &s, is_anime == JNI_TRUE)
    }))
    .unwrap_or(if is_anime == JNI_TRUE { 0 } else { 3 })
}

fn collect_jfloat_array(env: &JNIEnv<'_>, arr: &JFloatArray<'_>) -> Vec<f32> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = env.get_array_length(arr).unwrap_or(0).max(0) as usize;
    let mut buf = vec![0.0f32; len];
    if len > 0 && env.get_float_array_region(arr, 0, &mut buf).is_err() {
        buf.clear();
    }
    buf
}

fn collect_jdouble_array(env: &JNIEnv<'_>, arr: &JDoubleArray<'_>) -> Vec<f64> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = env.get_array_length(arr).unwrap_or(0).max(0) as usize;
    let mut buf = vec![0.0f64; len];
    if len > 0 && env.get_double_array_region(arr, 0, &mut buf).is_err() {
        buf.clear();
    }
    buf
}

fn collect_jint_array(env: &JNIEnv<'_>, arr: &JIntArray<'_>) -> Vec<i32> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = env.get_array_length(arr).unwrap_or(0).max(0) as usize;
    let mut buf = vec![0i32; len];
    if len > 0 && env.get_int_array_region(arr, 0, &mut buf).is_err() {
        buf.clear();
    }
    buf
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeMergeTimelineChapters<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    player_names: JObjectArray<'local>,
    player_starts: JFloatArray<'local>,
    player_types: JIntArray<'local>,
    player_indices: JIntArray<'local>,
    stamp_names: JObjectArray<'local>,
    stamp_starts: JDoubleArray<'local>,
    stamp_ends: JDoubleArray<'local>,
    stamp_types: JIntArray<'local>,
    duration_sec: jint,
) -> jni::sys::jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let Ok(str_class) = env.find_class("java/lang/String") else {
            return std::ptr::null_mut();
        };
        let Ok(empty_str) = env.new_string("") else {
            return std::ptr::null_mut();
        };

        let p_names = collect_jstring_array(&mut env, &player_names);
        let p_starts = collect_jfloat_array(&env, &player_starts);
        let p_types = collect_jint_array(&env, &player_types);
        let p_indices = collect_jint_array(&env, &player_indices);
        let s_names = collect_jstring_array(&mut env, &stamp_names);
        let s_starts = collect_jdouble_array(&env, &stamp_starts);
        let s_ends = collect_jdouble_array(&env, &stamp_ends);
        let s_types = collect_jint_array(&env, &stamp_types);

        let merged = player::merge_timeline_chapters(
            &p_names,
            &p_starts,
            &p_types,
            &p_indices,
            &s_names,
            &s_starts,
            &s_ends,
            &s_types,
            duration_sec,
        );

        let Ok(out) = env.new_object_array(merged.len() as i32, &str_class, &empty_str) else {
            return std::ptr::null_mut();
        };
        for (idx, seg) in merged.iter().enumerate() {
            let safe_name = seg.name.replace('\t', " ");
            let encoded = format!("{}\t{}\t{}\t{}", seg.index, seg.start, seg.chapter_type, safe_name);
            if let Ok(jstr) = env.new_string(encoded) {
                let _ = env.set_object_array_element(&out, idx as i32, &jstr);
                let _ = env.delete_local_ref(jstr);
            }
        }
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluatePlaybackTick<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    position_sec: jfloat,
    duration_sec: jfloat,
    chapter_starts: JFloatArray<'local>,
    chapter_types: JIntArray<'local>,
    intro_skip_enabled: jboolean,
    auto_skip: jboolean,
    netflix_style: jboolean,
    waiting_skip_intro: jint,
    default_waiting_time: jint,
    watched_progress_threshold: jfloat,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let starts = collect_jfloat_array(&env, &chapter_starts);
        let types = collect_jint_array(&env, &chapter_types);
        let res = player::evaluate_playback_tick(
            position_sec,
            duration_sec,
            &starts,
            &types,
            intro_skip_enabled == JNI_TRUE,
            auto_skip == JNI_TRUE,
            netflix_style == JNI_TRUE,
            waiting_skip_intro,
            default_waiting_time,
            watched_progress_threshold,
        );
        let Ok(out) = env.new_int_array(6) else {
            return std::ptr::null_mut();
        };
        if env.set_int_array_region(&out, 0, &res).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

fn collect_jlong_array(env: &JNIEnv<'_>, arr: &JLongArray<'_>) -> Vec<i64> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = match env.get_array_length(arr) {
        Ok(n) if n > 0 => n as usize,
        _ => return Vec::new(),
    };
    let mut buf = vec![0_i64; len];
    if env.get_long_array_region(arr, 0, &mut buf).is_err() {
        return Vec::new();
    }
    buf
}

fn strings_to_jobject_array(env: &mut JNIEnv<'_>, items: &[String]) -> jobjectArray {
    let Ok(str_class) = env.find_class("java/lang/String") else {
        return std::ptr::null_mut();
    };
    let Ok(empty_str) = env.new_string("") else {
        return std::ptr::null_mut();
    };
    let Ok(out) = env.new_object_array(items.len() as i32, &str_class, &empty_str) else {
        return std::ptr::null_mut();
    };
    for (idx, item) in items.iter().enumerate() {
        if let Ok(jstr) = env.new_string(item) {
            let _ = env.set_object_array_element(&out, idx as i32, &jstr);
            let _ = env.delete_local_ref(jstr);
        }
    }
    out.into_raw()
}

fn int_slice_to_jint_array(env: &JNIEnv<'_>, vals: &[i32]) -> jintArray {
    let Ok(out) = env.new_int_array(vals.len() as i32) else {
        return std::ptr::null_mut();
    };
    if !vals.is_empty() && env.set_int_array_region(&out, 0, vals).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

fn long_slice_to_jlong_array(env: &JNIEnv<'_>, vals: &[i64]) -> jlongArray {
    let Ok(out) = env.new_long_array(vals.len() as i32) else {
        return std::ptr::null_mut();
    };
    if !vals.is_empty() && env.set_long_array_region(&out, 0, vals).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeParseAniSkipResponse<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    json_body: JString<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let body = extract_jstring(&mut env, &json_body).unwrap_or_default();
        let parsed = track_parse::parse_aniskip_response(&body);
        strings_to_jobject_array(&mut env, &parsed)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeExtractAnilistMalId<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    json_body: JString<'local>,
) -> jlong {
    catch_unwind(AssertUnwindSafe(|| {
        let body = extract_jstring(&mut env, &json_body).unwrap_or_default();
        track_parse::extract_anilist_mal_id(&body)
    }))
    .unwrap_or(0)
}



#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeContinuousProgress<'local>(
    env: JNIEnv<'local>, _class: JClass<'local>, entry_numbers: JDoubleArray<'local>, seen_flags: JIntArray<'local>,
) -> jni::sys::jdouble {
    catch_unwind(AssertUnwindSafe(|| {
        let numbers = collect_jdouble_array(&env, &entry_numbers);
        let flags = collect_jint_array(&env, &seen_flags);
        sync::continuous_progress(&numbers, &flags)
    })).unwrap_or(0.0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlanEligibleTrackerIndices<'local>(
    env: JNIEnv<'local>, _class: JClass<'local>, logged_in_flags: JIntArray<'local>,
    current_progress: JDoubleArray<'local>, target_progress: jni::sys::jdouble,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        if logged_in_flags.is_null() || current_progress.is_null() {
            return env.new_int_array(0).map(|array| array.into_raw()).unwrap_or(std::ptr::null_mut());
        }
        let flags_len = match env.get_array_length(&logged_in_flags) { Ok(v) => v as usize, Err(_) => return env.new_int_array(0).map(|a| a.into_raw()).unwrap_or(std::ptr::null_mut()) };
        let progress_len = match env.get_array_length(&current_progress) { Ok(v) => v as usize, Err(_) => return env.new_int_array(0).map(|a| a.into_raw()).unwrap_or(std::ptr::null_mut()) };
        let len = flags_len.min(progress_len);
        let mut flags = vec![0i32; len];
        let mut progress = vec![0.0f64; len];
        if env.get_int_array_region(&logged_in_flags, 0, &mut flags).is_err()
            || env.get_double_array_region(&current_progress, 0, &mut progress).is_err() {
            return env.new_int_array(0).map(|a| a.into_raw()).unwrap_or(std::ptr::null_mut());
        }
        let indices = sync::plan_eligible_tracker_indices(&flags, &progress, target_progress);
        let Ok(output) = env.new_int_array(indices.len() as i32) else { return std::ptr::null_mut(); };
        if !indices.is_empty() && env.set_int_array_region(&output, 0, &indices).is_err() { return std::ptr::null_mut(); }
        output.into_raw()
    })).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlanTrackProgressUpdates<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    entry_numbers: JDoubleArray<'local>,
    seen_flags: JIntArray<'local>,
    remote_progress: jni::sys::jdouble,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        if entry_numbers.is_null() || seen_flags.is_null() {
            return env.new_int_array(0).map(|array| array.into_raw()).unwrap_or(std::ptr::null_mut());
        }
        let numbers_len = match env.get_array_length(&entry_numbers) {
            Ok(value) => value as usize,
            Err(_) => return env.new_int_array(0).map(|array| array.into_raw()).unwrap_or(std::ptr::null_mut()),
        };
        let flags_len = match env.get_array_length(&seen_flags) {
            Ok(value) => value as usize,
            Err(_) => return env.new_int_array(0).map(|array| array.into_raw()).unwrap_or(std::ptr::null_mut()),
        };
        let len = numbers_len.min(flags_len);
        let mut numbers = vec![0.0f64; len];
        let mut flags = vec![0i32; len];
        if env.get_double_array_region(&entry_numbers, 0, &mut numbers).is_err()
            || env.get_int_array_region(&seen_flags, 0, &mut flags).is_err()
        {
            return env.new_int_array(0).map(|array| array.into_raw()).unwrap_or(std::ptr::null_mut());
        }
        let indices = sync::plan_track_progress_updates(&numbers, &flags, remote_progress);
        let Ok(output) = env.new_int_array(indices.len() as i32) else { return std::ptr::null_mut(); };
        if !indices.is_empty() && env.set_int_array_region(&output, 0, &indices).is_err() {
            return std::ptr::null_mut();
        }
        output.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeParseTrackerStatus(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    tracker_id: jlong,
    status: jlong,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| track_status::parse_tracker_status(tracker_id, status)))
        .unwrap_or(-1)
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeAnilistScoreToApi<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    score: jni::sys::jdouble,
    score_type: JString<'local>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(format) = extract_jstring(&mut env, &score_type) else {
            return std::ptr::null_mut();
        };
        let value = track_status::anilist_score_to_api(score, &format).unwrap_or_default();
        env.new_string(value)
            .map(|string| string.into_raw())
            .unwrap_or(std::ptr::null_mut())
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeKitsuIndexToScore<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    index: jint,
    rating_type: JString<'local>,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(rating) = extract_jstring(&mut env, &rating_type) else { return -1; };
        track_status::kitsu_index_to_score(index, &rating).unwrap_or(-1)
    })).unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeKitsuDisplayScoreIndex<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    score: jni::sys::jdouble,
    rating_type: JString<'local>,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(rating) = extract_jstring(&mut env, &rating_type) else { return -1; };
        track_status::kitsu_display_score_index(score, &rating).unwrap_or(-1)
    })).unwrap_or(-1)
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeAnilistIndexToScore<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, index: jint, score_type: JString<'local>,
) -> jni::sys::jdouble {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(format) = extract_jstring(&mut env, &score_type) else { return f64::NAN; };
        track_status::anilist_index_to_score(index, &format).unwrap_or(f64::NAN)
    })).unwrap_or(f64::NAN)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeAnilistDisplayScore<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, score: jni::sys::jdouble, score_type: JString<'local>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(format) = extract_jstring(&mut env, &score_type) else { return std::ptr::null_mut(); };
        let Some(value) = track_status::anilist_display_score(score, &format) else { return std::ptr::null_mut(); };
        env.new_string(value).map(|string| string.into_raw()).unwrap_or(std::ptr::null_mut())
    })).unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFormatIntegerTrackerScore(
    env: JNIEnv<'_>, _class: JClass<'_>, score: jni::sys::jdouble,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        env.new_string(track_status::format_integer_tracker_score(score))
            .map(|string| string.into_raw()).unwrap_or(std::ptr::null_mut())
    })).unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeNormalizeLocalMediaPlaylistName<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    name: JString<'local>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(input) = extract_jstring(&mut env, &name) else {
            return env.new_string("").map(|value| value.into_raw()).unwrap_or(std::ptr::null_mut());
        };
        let normalized = crate::local_media_playlist::normalize_playlist_name(&input);
        env.new_string(normalized).map(|value| value.into_raw()).unwrap_or(std::ptr::null_mut())
    })).unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeNormalizeLocalMediaPlaylists<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    encoded: JString<'local>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(input) = extract_jstring(&mut env, &encoded) else {
            return env.new_string("").map(|value| value.into_raw()).unwrap_or(std::ptr::null_mut());
        };
        let normalized = crate::local_media_playlist::normalize(&input);
        env.new_string(normalized).map(|value| value.into_raw()).unwrap_or(std::ptr::null_mut())
    })).unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeOrderLocalMediaPlaylistUris<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    input: JObjectArray<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        if input.is_null() { return std::ptr::null_mut(); }
        let Ok(length) = env.get_array_length(&input) else { return std::ptr::null_mut(); };
        let mut uris = Vec::with_capacity(length as usize);
        for index in 0..length {
            let Ok(value) = env.get_object_array_element(&input, index) else { return std::ptr::null_mut(); };
            let value = JString::from(value);
            if let Some(uri) = extract_jstring(&mut env, &value) { uris.push(uri); }
        }
        let ordered = crate::local_media_playlist::ordered_unique_uris(&uris);
        let Ok(string_class) = env.find_class("java/lang/String") else { return std::ptr::null_mut(); };
        let Ok(output) = env.new_object_array(ordered.len() as i32, string_class, JObject::null()) else { return std::ptr::null_mut(); };
        for (index, uri) in ordered.iter().enumerate() {
            let Ok(value) = env.new_string(uri) else { return std::ptr::null_mut(); };
            if env.set_object_array_element(&output, index as i32, value).is_err() { return std::ptr::null_mut(); }
        }
        output.into_raw()
    })).unwrap_or(std::ptr::null_mut())
}

 
#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeRemoveLocalMediaQueueItem<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, input: JObjectArray<'local>, index: jint,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        if input.is_null() { return std::ptr::null_mut(); }
        let Ok(length) = env.get_array_length(&input) else { return std::ptr::null_mut(); };
        let mut uris = Vec::with_capacity(length as usize);
        for position in 0..length {
            let Ok(value) = env.get_object_array_element(&input, position) else { return std::ptr::null_mut(); };
            let value = JString::from(value);
            if let Some(uri) = extract_jstring(&mut env, &value) { uris.push(uri); }
        }
        let values = crate::local_media_playlist::remove_queue_item(&uris, index.max(0) as usize);
        let Ok(class) = env.find_class("java/lang/String") else { return std::ptr::null_mut(); };
        let Ok(output) = env.new_object_array(values.len() as i32, class, JObject::null()) else { return std::ptr::null_mut(); };
        for (position, uri) in values.iter().enumerate() {
            let Ok(value) = env.new_string(uri) else { return std::ptr::null_mut(); };
            if env.set_object_array_element(&output, position as i32, value).is_err() { return std::ptr::null_mut(); }
        }
        output.into_raw()
    })).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeMoveLocalMediaQueueItem<'local>(
    mut env: JNIEnv<'local>, _class: JClass<'local>, input: JObjectArray<'local>, from: jint, to: jint,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        if input.is_null() { return std::ptr::null_mut(); }
        let Ok(length) = env.get_array_length(&input) else { return std::ptr::null_mut(); };
        let mut uris = Vec::with_capacity(length as usize);
        for position in 0..length {
            let Ok(value) = env.get_object_array_element(&input, position) else { return std::ptr::null_mut(); };
            let value = JString::from(value);
            if let Some(uri) = extract_jstring(&mut env, &value) { uris.push(uri); }
        }
        let values = crate::local_media_playlist::move_queue_item(&uris, from.max(0) as usize, to.max(0) as usize);
        let Ok(class) = env.find_class("java/lang/String") else { return std::ptr::null_mut(); };
        let Ok(output) = env.new_object_array(values.len() as i32, class, JObject::null()) else { return std::ptr::null_mut(); };
        for (position, uri) in values.iter().enumerate() {
            let Ok(value) = env.new_string(uri) else { return std::ptr::null_mut(); };
            if env.set_object_array_element(&output, position as i32, value).is_err() { return std::ptr::null_mut(); }
        }
        output.into_raw()
    })).unwrap_or(std::ptr::null_mut())
}
