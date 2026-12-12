//! JNI exports for domain-level calculations shared outside the app module.
use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JDoubleArray};
use jni::sys::{jdouble, jint};
use jni::JNIEnv;

use crate::chapter;

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeMissingChaptersCount(
    env: JNIEnv<'_>,
    _class: JClass<'_>,
    numbers: JDoubleArray<'_>,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        if numbers.is_null() {
            return 0;
        }
        let len = env.get_array_length(&numbers).unwrap_or(0).max(0) as usize;
        let mut values = vec![0.0_f64; len];
        if len > 0 && env.get_double_array_region(&numbers, 0, &mut values).is_err() {
            return 0;
        }
        chapter::missing_chapters_count(&values)
    }))
    .unwrap_or(0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeCalculateChapterGap(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    higher: jdouble,
    lower: jdouble,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| chapter::calculate_chapter_gap(higher, lower)))
        .unwrap_or(0)
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeParseChapterNumber(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    manga_title: jni::objects::JString<'_>,
    chapter_name: jni::objects::JString<'_>,
    existing_number: jni::sys::jdouble,
) -> jni::sys::jdouble {
    catch_unwind(AssertUnwindSafe(|| {
        let title: String = match env.get_string(&manga_title) {
            Ok(value) => value.into(),
            Err(_) => return -1.0,
        };
        let name: String = match env.get_string(&chapter_name) {
            Ok(value) => value.into(),
            Err(_) => return -1.0,
        };
        crate::recognition::parse_entry_number(&title, &name, existing_number, false)
    }))
    .unwrap_or(-1.0)
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeParseEpisodeNumber(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    anime_title: jni::objects::JString<'_>,
    episode_name: jni::objects::JString<'_>,
    existing_number: jni::sys::jdouble,
) -> jni::sys::jdouble {
    catch_unwind(AssertUnwindSafe(|| {
        let title: String = match env.get_string(&anime_title) {
            Ok(value) => value.into(),
            Err(_) => return -1.0,
        };
        let name: String = match env.get_string(&episode_name) {
            Ok(value) => value.into(),
            Err(_) => return -1.0,
        };
        crate::recognition::parse_entry_number(&title, &name, existing_number, true)
    })).unwrap_or(-1.0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeParseSeasonNumber(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    anime_title: jni::objects::JString<'_>,
    season_name: jni::objects::JString<'_>,
    existing_number: jni::sys::jdouble,
) -> jni::sys::jdouble {
    catch_unwind(AssertUnwindSafe(|| {
        let title: String = match env.get_string(&anime_title) {
            Ok(value) => value.into(),
            Err(_) => return existing_number,
        };
        let name: String = match env.get_string(&season_name) {
            Ok(value) => value.into(),
            Err(_) => return existing_number,
        };
        crate::recognition::parse_season_number(&title, &name, existing_number)
    })).unwrap_or(existing_number)
}
