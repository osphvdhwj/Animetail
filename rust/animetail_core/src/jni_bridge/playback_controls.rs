//! JNI exports for playback controls, media selection, and player configuration.
//!
//! This module owns stateless playback-control calculations and selection
//! helpers. JNI symbol names remain stable for the Kotlin RustCoreEngine API.

use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JFloatArray, JIntArray, JLongArray, JObjectArray, JString};
use jni::sys::{
    jboolean, jdouble, jdoubleArray, jfloat, jfloatArray, jint, jintArray, jlong, jlongArray,
    jobjectArray, JNI_FALSE, JNI_TRUE,
};
use jni::JNIEnv;

use crate::player_engine;
use super::player_session::double_slice_to_jdouble_array;

fn extract_jstring(env: &mut JNIEnv<'_>, value: &JString<'_>) -> Option<String> {
    if value.is_null() {
        return None;
    }
    env.get_string(value).ok().map(String::from)
}

fn collect_jint_array(env: &JNIEnv<'_>, arr: &JIntArray<'_>) -> Vec<i32> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = env.get_array_length(arr).unwrap_or(0).max(0) as usize;
    let mut values = vec![0_i32; len];
    if len > 0 && env.get_int_array_region(arr, 0, &mut values).is_err() {
        values.clear();
    }
    values
}

fn collect_jlong_array(env: &JNIEnv<'_>, arr: &JLongArray<'_>) -> Vec<i64> {
    if arr.is_null() {
        return Vec::new();
    }
    let len = env.get_array_length(arr).unwrap_or(0).max(0) as usize;
    let mut values = vec![0_i64; len];
    if len > 0 && env.get_long_array_region(arr, 0, &mut values).is_err() {
        values.clear();
    }
    values
}

fn strings_to_jobject_array(env: &mut JNIEnv<'_>, items: &[String]) -> jobjectArray {
    let Ok(str_class) = env.find_class("java/lang/String") else {
        return std::ptr::null_mut();
    };
    let Ok(empty) = env.new_string("") else {
        return std::ptr::null_mut();
    };
    let Ok(out) = env.new_object_array(items.len() as i32, &str_class, &empty) else {
        return std::ptr::null_mut();
    };
    for (index, item) in items.iter().enumerate() {
        if let Ok(value) = env.new_string(item) {
            let _ = env.set_object_array_element(&out, index as i32, &value);
            let _ = env.delete_local_ref(value);
        }
    }
    out.into_raw()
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

fn float_slice_to_jfloat_array(env: &JNIEnv<'_>, values: &[f32]) -> jfloatArray {
    let Ok(out) = env.new_float_array(values.len() as i32) else {
        return std::ptr::null_mut();
    };
    if !values.is_empty() && env.set_float_array_region(&out, 0, values).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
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
