use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JDoubleArray, JFloatArray, JIntArray, JLongArray, JObjectArray, JString};
use jni::sys::{
    jboolean, jdouble, jdoubleArray, jfloat, jfloatArray, jint, jintArray, jlong, jlongArray,
    jobjectArray, jstring, JNI_FALSE, JNI_TRUE,
};
use jni::JNIEnv;

use crate::{
    classify, downloader, entries, episode, library, main_nav, migration, player, player_engine,
    reader, recognition, recommend, search, startup, stats, storage_path, sync, title,
    track_parse, ENGINE_VERSION,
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

        let parsed = recognition::batch_parse_entry_numbers(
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
        recognition::parse_season_number(&title, &name, existing_number)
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
        let parsed = recognition::batch_parse_season_numbers(&title, &names, &existing);
        let Ok(out) = env.new_double_array(parsed.len() as i32) else { return std::ptr::null_mut(); };
        if !parsed.is_empty() && env.set_double_array_region(&out, 0, &parsed).is_err() {
            return std::ptr::null_mut();
        }
        out.into_raw()
    })).unwrap_or(std::ptr::null_mut())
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

fn double_slice_to_jdouble_array(env: &JNIEnv<'_>, vals: &[f64]) -> jdoubleArray {
    let Ok(out) = env.new_double_array(vals.len() as i32) else {
        return std::ptr::null_mut();
    };
    if !vals.is_empty() && env.set_double_array_region(&out, 0, vals).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

fn float_slice_to_jfloat_array(env: &JNIEnv<'_>, vals: &[f32]) -> jfloatArray {
    let Ok(out) = env.new_float_array(vals.len() as i32) else {
        return std::ptr::null_mut();
    };
    if !vals.is_empty() && env.set_float_array_region(&out, 0, vals).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlayerCreateSession<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    episode_id: jlong,
) -> jlong {
    catch_unwind(AssertUnwindSafe(|| player_engine::create_session(episode_id))).unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlayerDestroySession<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    session_id: jlong,
) -> jboolean {
    catch_unwind(AssertUnwindSafe(|| {
        if player_engine::destroy_session(session_id) {
            JNI_TRUE
        } else {
            JNI_FALSE
        }
    }))
    .unwrap_or(JNI_FALSE)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlayerStepSleepTimer<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    session_id: jlong,
    set_seconds: jint,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        player_engine::session_step_sleep_timer(session_id, set_seconds)
    }))
    .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlayerToggleABLoopSession<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    session_id: jlong,
    current_pos: jdouble,
) -> jdoubleArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = player_engine::session_toggle_ab_loop(session_id, current_pos);
        double_slice_to_jdouble_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlayerClearABLoopSession<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    session_id: jlong,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        player_engine::session_clear_ab_loop(session_id);
    }));
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlayerEvaluateABLoop<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    point_a: jdouble,
    point_b: jdouble,
    current_pos: jdouble,
) -> jdoubleArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = player_engine::evaluate_ab_loop_toggle(point_a, point_b, current_pos);
        double_slice_to_jdouble_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeParseMpvConfOptionNames<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    conf: JString<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let conf_str = extract_jstring(&mut env, &conf).unwrap_or_default();
        let names = player_engine::parse_mpv_conf_option_names(&conf_str);
        strings_to_jobject_array(&mut env, &names)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeComputeVideoOutAspect<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    aspect: jdouble,
    rotate_deg: jint,
) -> jdouble {
    catch_unwind(AssertUnwindSafe(|| {
        player_engine::compute_video_out_aspect(aspect, rotate_deg)
    }))
    .unwrap_or(0.0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeComputeVideoAspectOverride<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    aspect_mode: jint,
    width_px: jint,
    height_px: jint,
) -> jdoubleArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = player_engine::compute_video_aspect_override(aspect_mode, width_px, height_px);
        double_slice_to_jdouble_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateHorizontalSeekDrag<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    start_pos_sec: jint,
    current_pos_sec: jfloat,
    duration_sec: jfloat,
    start_x: jfloat,
    cur_x: jfloat,
    drag_amount: jfloat,
    sens_percent: jint,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = player_engine::evaluate_horizontal_seek_drag(
            start_pos_sec,
            current_pos_sec,
            duration_sec,
            start_x,
            cur_x,
            drag_amount,
            sens_percent,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateHoldSpeedDrag<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    start_speed_idx: jint,
    start_x: jfloat,
    cur_x: jfloat,
    speeds_len: jint,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        player_engine::evaluate_hold_speed_drag(start_speed_idx, start_x, cur_x, speeds_len)
    }))
    .unwrap_or(0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateVerticalDrag<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    is_brightness: jboolean,
    orig_brightness: jfloat,
    orig_vol: jint,
    orig_mpv_vol: jint,
    cur_vol: jint,
    cur_mpv_vol: jint,
    max_vol: jint,
    boost_cap: jint,
    start_y: jfloat,
    mpv_start_y: jfloat,
    cur_y: jfloat,
    delta_y: jfloat,
    sens_percent: jint,
) -> jfloatArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = player_engine::evaluate_vertical_drag(
            is_brightness == JNI_TRUE,
            orig_brightness,
            orig_vol,
            orig_mpv_vol,
            cur_vol,
            cur_mpv_vol,
            max_vol,
            boost_cap,
            start_y,
            mpv_start_y,
            cur_y,
            delta_y,
            sens_percent,
        );
        float_slice_to_jfloat_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeComputePinchZoomLog2<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    current_zoom_log2: jdouble,
    zoom_factor: jfloat,
) -> jdouble {
    catch_unwind(AssertUnwindSafe(|| {
        player_engine::compute_pinch_zoom_log2(current_zoom_log2, zoom_factor)
    }))
    .unwrap_or(0.0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateSeekAccumulation<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    pos_sec: jfloat,
    duration_sec: jfloat,
    current_accum: jint,
    value: jint,
    is_absolute: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = player_engine::evaluate_seek_accumulation(
            pos_sec,
            duration_sec,
            current_accum,
            value,
            is_absolute == JNI_TRUE,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFindThumbnailTileIndex<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    sorted_times_ms: JLongArray<'local>,
    target_ms: jlong,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        let times = collect_jlong_array(&env, &sorted_times_ms);
        player_engine::find_thumbnail_tile_index(&times, target_ms)
    }))
    .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeSelectBestHosterVideo<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    hoster_indices: JIntArray<'local>,
    video_indices: JIntArray<'local>,
    preferred: JIntArray<'local>,
    has_url: JIntArray<'local>,
    states: JIntArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let h_idx = collect_jint_array(&env, &hoster_indices);
        let v_idx = collect_jint_array(&env, &video_indices);
        let pref = collect_jint_array(&env, &preferred);
        let url_ok = collect_jint_array(&env, &has_url);
        let st = collect_jint_array(&env, &states);
        let res = player_engine::select_best_hoster_video(&h_idx, &v_idx, &pref, &url_ok, &st);
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterPlaylistIndices<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    episode_ids: JLongArray<'local>,
    flags_bitmask: JIntArray<'local>,
    selected_episode_id: jlong,
    unseen_mode: jint,
    downloaded_mode: jint,
    bookmarked_mode: jint,
    fillermarked_mode: jint,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let ids = collect_jlong_array(&env, &episode_ids);
        let flags = collect_jint_array(&env, &flags_bitmask);
        let res = player_engine::filter_playlist_indices(
            &ids,
            &flags,
            selected_episode_id,
            unseen_mode,
            downloaded_mode,
            bookmarked_mode,
            fillermarked_mode,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluatePostCompleteDecisions<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    current_ep_idx: jint,
    playlist_len: jint,
    remove_after_seen_slots: jint,
    download_ahead_amount: jint,
    incognito: jboolean,
    has_trackers: jboolean,
    auto_update_track: jboolean,
    mark_dup_enabled: jboolean,
    is_network_stream: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = player_engine::evaluate_post_complete_decisions(
            current_ep_idx,
            playlist_len,
            remove_after_seen_slots,
            download_ahead_amount,
            incognito == JNI_TRUE,
            has_trackers == JNI_TRUE,
            auto_update_track == JNI_TRUE,
            mark_dup_enabled == JNI_TRUE,
            is_network_stream == JNI_TRUE,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeComputeSkipIntroLength<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    default_len: jint,
    anime_len: jint,
    disable_skip: jboolean,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        player_engine::compute_skip_intro_length(default_len, anime_len, disable_skip == JNI_TRUE)
    }))
    .unwrap_or(default_len.max(0))
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeParseLuaInvocation<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    property: JString<'local>,
    value: JString<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let prop = extract_jstring(&mut env, &property).unwrap_or_default();
        let val = extract_jstring(&mut env, &value).unwrap_or_default();
        let (op, args) = player_engine::parse_lua_invocation(&prop, &val);
        let mut combined = Vec::with_capacity(1 + args.len());
        combined.push(op.to_string());
        combined.extend(args);
        strings_to_jobject_array(&mut env, &combined)
    }))
    .unwrap_or(std::ptr::null_mut())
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
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterReaderChapterIndices<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    chapter_ids: JLongArray<'local>,
    flags_bitmask: JIntArray<'local>,
    selected_chapter_id: jlong,
    skip_read: jboolean,
    skip_filtered: jboolean,
    downloaded_only: jboolean,
    unread_mode: jint,
    downloaded_mode: jint,
    bookmarked_mode: jint,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let ids = collect_jlong_array(&env, &chapter_ids);
        let flags = collect_jint_array(&env, &flags_bitmask);
        let res = reader::filter_reader_chapter_indices(
            &ids,
            &flags,
            selected_chapter_id,
            skip_read == JNI_TRUE,
            skip_filtered == JNI_TRUE,
            downloaded_only == JNI_TRUE,
            unread_mode,
            downloaded_mode,
            bookmarked_mode,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateReaderPageTick<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    page_index: jint,
    page_number: jint,
    total_pages: jint,
    page_has_error: jboolean,
    incognito: jboolean,
    remove_after_read_slots: jint,
    download_ahead_amount: jint,
    current_chap_idx: jint,
    total_chapters: jint,
    is_downloaded_loader: jboolean,
    mark_dup_enabled: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = reader::evaluate_reader_page_tick(
            page_index,
            page_number,
            total_pages,
            page_has_error == JNI_TRUE,
            incognito == JNI_TRUE,
            remove_after_read_slots,
            download_ahead_amount,
            current_chap_idx,
            total_chapters,
            is_downloaded_loader == JNI_TRUE,
            mark_dup_enabled == JNI_TRUE,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeSelectActiveDownloadIndices<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    source_ids: JLongArray<'local>,
    statuses: JIntArray<'local>,
    max_active_status: jint,
    max_sources: jint,
    max_per_source: jint,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let sids = collect_jlong_array(&env, &source_ids);
        let st = collect_jint_array(&env, &statuses);
        let res = downloader::select_active_download_indices(
            &sids,
            &st,
            max_active_status,
            max_sources,
            max_per_source,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeComputeShiftSelectionRange<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    item_ids: JLongArray<'local>,
    selected_ids: JLongArray<'local>,
    selected_index: jint,
    selected: jboolean,
    from_long_press: jboolean,
    start_pos: jint,
    end_pos: jint,
) -> jlongArray {
    catch_unwind(AssertUnwindSafe(|| {
        let items = collect_jlong_array(&env, &item_ids);
        let sel = collect_jlong_array(&env, &selected_ids);
        let (ns, ne, next_ids) = downloader::compute_shift_selection_range(
            &items,
            &sel,
            selected_index,
            selected == JNI_TRUE,
            from_long_press == JNI_TRUE,
            start_pos,
            end_pos,
        );
        let mut packed = Vec::with_capacity(2 + next_ids.len());
        packed.push(ns as i64);
        packed.push(ne as i64);
        packed.extend(next_ids);
        long_slice_to_jlong_array(&env, &packed)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterAndSortMediaItems<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    flags_bitmask: JIntArray<'local>,
    filter_modes: JIntArray<'local>,
    sort_type: jint,
    sort_descending: jboolean,
    source_orders: JLongArray<'local>,
    numbers: JDoubleArray<'local>,
    upload_dates: JLongArray<'local>,
    names: JObjectArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let flags = collect_jint_array(&env, &flags_bitmask);
        let modes = collect_jint_array(&env, &filter_modes);
        let orders = collect_jlong_array(&env, &source_orders);
        let nums = collect_jdouble_array(&env, &numbers);
        let dates = collect_jlong_array(&env, &upload_dates);
        let names_vec = collect_jstring_array(&mut env, &names);
        let res = entries::filter_and_sort_media_items(
            &flags,
            &modes,
            sort_type,
            sort_descending == JNI_TRUE,
            &orders,
            &nums,
            &dates,
            &names_vec,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeRemoveDuplicateChapterIndices<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    chapter_numbers: JDoubleArray<'local>,
    chapter_ids: JLongArray<'local>,
    scanlators: JObjectArray<'local>,
    current_chapter_id: jlong,
    current_scanlator: JString<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let nums = collect_jdouble_array(&env, &chapter_numbers);
        let ids = collect_jlong_array(&env, &chapter_ids);
        let scans = collect_jstring_array(&mut env, &scanlators);
        let cur_scan = extract_jstring(&mut env, &current_scanlator).unwrap_or_default();
        let res = entries::remove_duplicate_chapter_indices(
            &nums,
            &ids,
            &scans,
            current_chapter_id,
            &cur_scan,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterAndSortFeedSources<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    source_ids: JLongArray<'local>,
    names: JObjectArray<'local>,
    langs: JObjectArray<'local>,
    enabled_langs: JObjectArray<'local>,
    disabled_ids: JLongArray<'local>,
    pinned_ids: JLongArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let sids = collect_jlong_array(&env, &source_ids);
        let names_vec = collect_jstring_array(&mut env, &names);
        let langs_vec = collect_jstring_array(&mut env, &langs);
        let enabled_vec = collect_jstring_array(&mut env, &enabled_langs);
        let disabled_vec = collect_jlong_array(&env, &disabled_ids);
        let pinned_vec = collect_jlong_array(&env, &pinned_ids);
        let res = entries::filter_and_sort_feed_sources(
            &sids,
            &names_vec,
            &langs_vec,
            &enabled_vec,
            &disabled_vec,
            &pinned_vec,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeMergeVersionedKeyPairs<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    local_keys: JObjectArray<'local>,
    local_versions: JLongArray<'local>,
    remote_keys: JObjectArray<'local>,
    remote_versions: JLongArray<'local>,
    strict_gt: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let lk = collect_jstring_array(&mut env, &local_keys);
        let lv = collect_jlong_array(&env, &local_versions);
        let rk = collect_jstring_array(&mut env, &remote_keys);
        let rv = collect_jlong_array(&env, &remote_versions);
        let res = sync::merge_versioned_key_pairs(&lk, &lv, &rk, &rv, strict_gt == JNI_TRUE);
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeResolveRestoreItemStates<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    local_urls: JObjectArray<'local>,
    local_flags: JIntArray<'local>,
    local_comp_hashes: JLongArray<'local>,
    remote_urls: JObjectArray<'local>,
    remote_flags: JIntArray<'local>,
    remote_comp_hashes: JLongArray<'local>,
    is_sync: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let lu = collect_jstring_array(&mut env, &local_urls);
        let lf = collect_jint_array(&env, &local_flags);
        let lh = collect_jlong_array(&env, &local_comp_hashes);
        let ru = collect_jstring_array(&mut env, &remote_urls);
        let rf = collect_jint_array(&env, &remote_flags);
        let rh = collect_jlong_array(&env, &remote_comp_hashes);
        let res = sync::resolve_restore_item_states(
            &lu,
            &lf,
            &lh,
            &ru,
            &rf,
            &rh,
            is_sync == JNI_TRUE,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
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
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateStartupPlan<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    sdk_int: jint,
    package_name: JString<'local>,
    process_name: JString<'local>,
    is_debug_build: jboolean,
    verbose_logging: jboolean,
    sync_enabled: jboolean,
    sync_on_app_start: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let pkg = extract_jstring(&mut env, &package_name).unwrap_or_default();
        let proc_name = extract_jstring(&mut env, &process_name).unwrap_or_default();
        let res = startup::evaluate_startup_plan(
            sdk_int,
            &pkg,
            &proc_name,
            is_debug_build == JNI_TRUE,
            verbose_logging == JNI_TRUE,
            sync_enabled == JNI_TRUE,
            sync_on_app_start == JNI_TRUE,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateImageLoaderConfig<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    animator_duration_scale: jfloat,
    is_low_ram: jboolean,
    verbose_logging: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = startup::evaluate_image_loader_config(
            animator_duration_scale,
            is_low_ram == JNI_TRUE,
            verbose_logging == JNI_TRUE,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeShouldSpoofChromiumPackageName<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    class_names: JObjectArray<'local>,
    method_names: JObjectArray<'local>,
) -> jboolean {
    catch_unwind(AssertUnwindSafe(|| {
        let cls = collect_jstring_array(&mut env, &class_names);
        let mth = collect_jstring_array(&mut env, &method_names);
        if startup::should_spoof_chromium_package_name(&cls, &mth) {
            JNI_TRUE
        } else {
            JNI_FALSE
        }
    }))
    .unwrap_or(JNI_FALSE)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateLifecycleSyncTrigger<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    is_start: jboolean,
    sync_enabled: jboolean,
    sync_on_app_resume: jboolean,
    sync_on_app_start: jboolean,
) -> jboolean {
    catch_unwind(AssertUnwindSafe(|| {
        if startup::evaluate_lifecycle_sync_trigger(
            is_start == JNI_TRUE,
            sync_enabled == JNI_TRUE,
            sync_on_app_resume == JNI_TRUE,
            sync_on_app_start == JNI_TRUE,
        ) {
            JNI_TRUE
        } else {
            JNI_FALSE
        }
    }))
    .unwrap_or(JNI_FALSE)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateSplashKeepOnScreen<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    elapsed_ms: jlong,
    ready: jboolean,
) -> jboolean {
    catch_unwind(AssertUnwindSafe(|| {
        if main_nav::evaluate_splash_keep_on_screen(elapsed_ms, ready == JNI_TRUE) {
            JNI_TRUE
        } else {
            JNI_FALSE
        }
    }))
    .unwrap_or(JNI_FALSE)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeResolveMainIntent<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    action: JString<'local>,
    mime_type: JString<'local>,
    data_scheme: JString<'local>,
    data_host: JString<'local>,
    data_uri: JString<'local>,
    has_video_ext: jboolean,
    shortcut_kind: jint,
    has_manga_extra: jboolean,
    has_anime_extra: jboolean,
    search_query: JString<'local>,
    search_filter: JString<'local>,
    search_type: JString<'local>,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let act = extract_jstring(&mut env, &action).unwrap_or_default();
        let mime = extract_jstring(&mut env, &mime_type).unwrap_or_default();
        let scheme = extract_jstring(&mut env, &data_scheme).unwrap_or_default();
        let host = extract_jstring(&mut env, &data_host).unwrap_or_default();
        let uri = extract_jstring(&mut env, &data_uri).unwrap_or_default();
        let q = extract_jstring(&mut env, &search_query).unwrap_or_default();
        let filt = extract_jstring(&mut env, &search_filter).unwrap_or_default();
        let stype = extract_jstring(&mut env, &search_type).unwrap_or_default();
        let (op, args) = main_nav::resolve_main_intent(
            &act,
            &mime,
            &scheme,
            &host,
            &uri,
            has_video_ext == JNI_TRUE,
            shortcut_kind,
            has_manga_extra == JNI_TRUE,
            has_anime_extra == JNI_TRUE,
            &q,
            &filt,
            &stype,
        );
        let mut combined = Vec::with_capacity(1 + args.len());
        combined.push(op.to_string());
        combined.extend(args);
        strings_to_jobject_array(&mut env, &combined)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeShouldShowChangelog<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    did_migration: jboolean,
    is_debug: jboolean,
) -> jboolean {
    catch_unwind(AssertUnwindSafe(|| {
        if main_nav::should_show_changelog(did_migration == JNI_TRUE, is_debug == JNI_TRUE) {
            JNI_TRUE
        } else {
            JNI_FALSE
        }
    }))
    .unwrap_or(JNI_FALSE)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeBuildValidFilename<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    orig_name: JString<'local>,
    max_bytes: jint,
    disallow_non_ascii: jboolean,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let name = extract_jstring(&mut env, &orig_name).unwrap_or_default();
        let limit = max_bytes.max(0) as usize;
        let sanitized =
            storage_path::build_valid_filename(&name, limit, disallow_non_ascii == JNI_TRUE);
        env.new_string(sanitized)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut())
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeGetMediaItemDirName<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    item_name: JString<'local>,
    has_scanlator: jboolean,
    scanlator: JString<'local>,
    item_url: JString<'local>,
    is_manga: jboolean,
    include_hash: jboolean,
    disallow_non_ascii: jboolean,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let name = extract_jstring(&mut env, &item_name).unwrap_or_default();
        let sc = if has_scanlator == JNI_TRUE {
            Some(extract_jstring(&mut env, &scanlator).unwrap_or_default())
        } else {
            None
        };
        let url = extract_jstring(&mut env, &item_url).unwrap_or_default();
        let out = if is_manga == JNI_TRUE {
            storage_path::get_chapter_dir_name(
                &name,
                sc.as_deref(),
                &url,
                include_hash == JNI_TRUE,
                disallow_non_ascii == JNI_TRUE,
            )
        } else {
            storage_path::get_episode_dir_name(
                &name,
                sc.as_deref(),
                &url,
                include_hash == JNI_TRUE,
                disallow_non_ascii == JNI_TRUE,
            )
        };
        env.new_string(out)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut())
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeGetValidMediaDirNames<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    item_name: JString<'local>,
    has_scanlator: jboolean,
    scanlator: JString<'local>,
    item_url: JString<'local>,
    is_manga: jboolean,
    include_hash: jboolean,
    disallow_non_ascii: jboolean,
) -> jobjectArray {
    catch_unwind(AssertUnwindSafe(|| {
        let name = extract_jstring(&mut env, &item_name).unwrap_or_default();
        let sc = if has_scanlator == JNI_TRUE {
            Some(extract_jstring(&mut env, &scanlator).unwrap_or_default())
        } else {
            None
        };
        let url = extract_jstring(&mut env, &item_url).unwrap_or_default();
        let list = if is_manga == JNI_TRUE {
            storage_path::get_valid_chapter_dir_names(
                &name,
                sc.as_deref(),
                &url,
                include_hash == JNI_TRUE,
                disallow_non_ascii == JNI_TRUE,
            )
        } else {
            storage_path::get_valid_episode_dir_names(
                &name,
                sc.as_deref(),
                &url,
                include_hash == JNI_TRUE,
                disallow_non_ascii == JNI_TRUE,
            )
        };
        strings_to_jobject_array(&mut env, &list)
    }))
    .unwrap_or(std::ptr::null_mut())
}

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
