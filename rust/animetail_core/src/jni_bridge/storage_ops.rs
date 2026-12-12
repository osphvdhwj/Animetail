//! Focused JNI boundary for storage ops.
//! Kotlin native method names are preserved as part of the RustCoreEngine contract.

use super::*;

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

