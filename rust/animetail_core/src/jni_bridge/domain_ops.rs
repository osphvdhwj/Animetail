//! JNI exports for domain-level calculations shared outside the app module.
use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JDoubleArray};
use jni::sys::{jdouble, jint};
use jni::JNIEnv;

use crate::chapter;

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeMissingChaptersCount(
    mut env: JNIEnv<'_>,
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
