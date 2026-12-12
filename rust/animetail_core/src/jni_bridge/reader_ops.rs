//! Focused JNI boundary for reader ops.
//! Kotlin native method names are preserved as part of the RustCoreEngine contract.

use super::*;

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeFilterReaderChapterIndices<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    chapter_ids: JLongArray<'local>,
    flags_bitmask: JIntArray<'local>,
    selected_chapter_id: jlong,
    skip_read: jboolean,
    skip_filtered: jboolean,
    downloaded_only: jboolean,
    unread_mode: jint,
    downloaded_mode: jint,
    bookmarked_mode: jint,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let ids = collect_jlong_array(&env, &chapter_ids);
        let flags = collect_jint_array(&env, &flags_bitmask);
        let res = reader::filter_reader_chapter_indices(
            &ids,
            &flags,
            selected_chapter_id,
            skip_read == JNI_TRUE,
            skip_filtered == JNI_TRUE,
            downloaded_only == JNI_TRUE,
            unread_mode,
            downloaded_mode,
            bookmarked_mode,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}


#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeEvaluateReaderPageTick<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    page_index: jint,
    page_number: jint,
    total_pages: jint,
    page_has_error: jboolean,
    incognito: jboolean,
    remove_after_read_slots: jint,
    download_ahead_amount: jint,
    current_chap_idx: jint,
    total_chapters: jint,
    is_downloaded_loader: jboolean,
    mark_dup_enabled: jboolean,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let res = reader::evaluate_reader_page_tick(
            page_index,
            page_number,
            total_pages,
            page_has_error == JNI_TRUE,
            incognito == JNI_TRUE,
            remove_after_read_slots,
            download_ahead_amount,
            current_chap_idx,
            total_chapters,
            is_downloaded_loader == JNI_TRUE,
            mark_dup_enabled == JNI_TRUE,
        );
        int_slice_to_jint_array(&env, &res)
    }))
    .unwrap_or(std::ptr::null_mut())
}

