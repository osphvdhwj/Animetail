//! Focused JNI boundary for sync restore.
//! Kotlin native method names are preserved as part of the RustCoreEngine contract.

use super::*;

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlanChapterSync<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    match_source_urls: JObjectArray<'local>,
    retained_source_urls: JObjectArray<'local>,
    db_urls: JObjectArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let matching = collect_jstring_array(&mut env, &match_source_urls);
        let retained = collect_jstring_array(&mut env, &retained_source_urls);
        let db = collect_jstring_array(&mut env, &db_urls);
        let plan = sync::plan_chapter_sync(&matching, &retained, &db);
        int_slice_to_jint_array(&env, &plan)
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlanSeasonSync<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    source_urls: JObjectArray<'local>,
    db_urls: JObjectArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let source = collect_jstring_array(&mut env, &source_urls);
        let db = collect_jstring_array(&mut env, &db_urls);
        let plan = sync::plan_season_sync(&source, &db);
        int_slice_to_jint_array(&env, &plan)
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
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativePlanRelatedAnimeGroups<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    group_sizes: JIntArray<'local>,
    urls: JObjectArray<'local>,
    current_url: JString<'local>,
    max_per_group: jint,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let sizes = collect_jint_array(&env, &group_sizes);
        let urls = collect_jstring_array(&mut env, &urls);
        let current = extract_jstring(&mut env, &current_url).unwrap_or_default();
        let plan = sync::plan_related_anime_groups(
            &sizes, &urls, &current, max_per_group.max(0) as usize,
        );
        int_slice_to_jint_array(&env, &plan)
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeSortBackupEntryIndices<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    backup_source_ids: JLongArray<'local>,
    backup_urls: JObjectArray<'local>,
    backup_modified_at: JLongArray<'local>,
    local_source_ids: JLongArray<'local>,
    local_urls: JObjectArray<'local>,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let backup_sources = collect_jlong_array(&env, &backup_source_ids);
        let backup_urls = collect_jstring_array(&mut env, &backup_urls);
        let modified = collect_jlong_array(&env, &backup_modified_at);
        let local_sources = collect_jlong_array(&env, &local_source_ids);
        let local_urls = collect_jstring_array(&mut env, &local_urls);
        let result = sync::sort_backup_entry_indices(
            &backup_sources, &backup_urls, &modified, &local_sources, &local_urls,
        );
        int_slice_to_jint_array(&env, &result)
    }))
    .unwrap_or(std::ptr::null_mut())
}
