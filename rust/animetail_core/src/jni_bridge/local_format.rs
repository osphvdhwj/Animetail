//! JNI boundary for deterministic local-media format classification.

use super::*;
use jni::objects::JByteArray;

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeClassifyLocalFormat<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    is_directory: jboolean,
    extension: JString<'local>,
    magic_prefix: JByteArray<'local>,
) -> jint {
    const UNKNOWN: jint = 4;

    catch_unwind(AssertUnwindSafe(|| {
        let extension = if extension.is_null() {
            None
        } else {
            let Some(value) = extract_jstring(&mut env, &extension) else {
                return UNKNOWN;
            };
            Some(value)
        };

        // The classifier needs at most eight bytes (the RAR v5 signature).
        // Cap the JNI copy even if a future caller supplies a larger array.
        let magic_prefix = if magic_prefix.is_null() {
            None
        } else {
            let length = match env.get_array_length(&magic_prefix) {
                Ok(length) => (length.max(0) as usize).min(8),
                Err(_) => return UNKNOWN,
            };
            let mut bytes = vec![0_i8; length];
            if length > 0 && env.get_byte_array_region(&magic_prefix, 0, &mut bytes).is_err() {
                return UNKNOWN;
            }
            Some(bytes.into_iter().map(|byte| byte as u8).collect())
        };

        let probe = crate::local_media::format::FormatProbe {
            is_directory: is_directory == JNI_TRUE,
            extension,
            magic_prefix,
        };
        crate::local_media::format::classify_local_format(&probe) as jint
    }))
    .unwrap_or(UNKNOWN)
}
