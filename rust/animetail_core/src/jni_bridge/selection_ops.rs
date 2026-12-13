//! Focused JNI boundary for selection ops.
//! Kotlin native method names are preserved as part of the RustCoreEngine contract.

use super::*;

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
pub extern "system" fn Java_eu_kanade_tachiyomi_core_common_rust_RustDomainBridge_nativeNextItemsStartIndex(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    current_index: jint,
    current_complete: jboolean,
    only_unread: jboolean,
    item_count: jint,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        crate::entries::next_items_start_index(
            current_index,
            current_complete == JNI_TRUE,
            only_unread == JNI_TRUE,
            item_count.max(0) as usize,
        )
    })).unwrap_or(0)
}

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFindNextUnseenIndex<'local>(
    env: JNIEnv<'local>, _class: JClass<'local>, seen_flags: JIntArray<'local>, descending: jboolean,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| {
        let flags = collect_jint_array(&env, &seen_flags);
        entries::find_next_unseen_index(&flags, descending == JNI_TRUE)
    })).unwrap_or(-1)
}
