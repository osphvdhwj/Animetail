//! JNI exports for stateful playback-session operations.
//!
//! These functions preserve the Kotlin native method names while keeping
//! session lifecycle and A-B loop state behind a focused JNI boundary.

use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::JClass;
use jni::sys::{jboolean, jdouble, jdoubleArray, jint, jlong, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;

use crate::player_engine;

pub(super) fn double_slice_to_jdouble_array(env: &JNIEnv<'_>, vals: &[f64]) -> jdoubleArray {
    let Ok(out) = env.new_double_array(vals.len() as i32) else {
        return std::ptr::null_mut();
    };
    if !vals.is_empty() && env.set_double_array_region(&out, 0, vals).is_err() {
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
