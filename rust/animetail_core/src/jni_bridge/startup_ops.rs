//! Focused JNI boundary for startup ops.
//! Kotlin native method names are preserved as part of the RustCoreEngine contract.

use super::*;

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

