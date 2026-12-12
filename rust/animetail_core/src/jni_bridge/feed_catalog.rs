//! Focused JNI boundary for feed catalog.
//! Kotlin native method names are preserved as part of the RustCoreEngine contract.

use super::*;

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

