fn check_mode(bit_set: bool, mode: i32) -> bool {
    match mode {
        1 => bit_set,
        2 => !bit_set,
        _ => true,
    }
}

/// Filters reader chapter list while always preserving `selected_chapter_id` (before optional `downloaded_only` trim).
///
/// `flags_bitmask` bits per chapter:
/// - bit 0 (`1`): `read`
/// - bit 1 (`2`): `downloaded || is_local_manga`
/// - bit 2 (`4`): `bookmarked`
///
/// Filter modes: `0 = all`, `1 = include_only`, `2 = exclude_only`.
#[allow(clippy::too_many_arguments)]
pub fn filter_reader_chapter_indices(
    chapter_ids: &[i64],
    flags_bitmask: &[i32],
    selected_chapter_id: i64,
    skip_read: bool,
    skip_filtered: bool,
    downloaded_only: bool,
    unread_mode: i32,
    downloaded_mode: i32,
    bookmarked_mode: i32,
) -> Vec<i32> {
    let n = chapter_ids.len().min(flags_bitmask.len());
    let mut selected_idx = None;
    let mut intermediate = Vec::with_capacity(n);

    for i in 0..n {
        if chapter_ids[i] == selected_chapter_id {
            selected_idx = Some(i as i32);
        }
        let f = flags_bitmask[i];
        let is_read = (f & 1) != 0;
        let is_dl = (f & 2) != 0;
        let is_bm = (f & 4) != 0;

        let exclude = if skip_read && is_read {
            true
        } else if skip_filtered {
            !check_mode(is_read, unread_mode)
                || !check_mode(is_dl, downloaded_mode)
                || !check_mode(is_bm, bookmarked_mode)
        } else {
            false
        };

        if !exclude {
            intermediate.push(i as i32);
        }
    }

    if let Some(sel) = selected_idx {
        if (skip_read || skip_filtered) && !intermediate.contains(&sel) {
            intermediate.push(sel);
        }
    }

    if downloaded_only {
        intermediate.retain(|&idx| (flags_bitmask[idx as usize] & 2) != 0);
    }

    intermediate
}

/// Evaluates all side effects when a reader page becomes active.
///
/// Returns `[should_save_progress, mark_complete, should_update_track, delete_target_idx, should_mark_dups, should_download_ahead]`:
/// - `delete_target_idx` is `-1` when nothing should be deleted.
#[allow(clippy::too_many_arguments)]
pub fn evaluate_reader_page_tick(
    page_index: i32,
    page_number: i32,
    total_pages: i32,
    page_has_error: bool,
    incognito: bool,
    remove_after_read_slots: i32,
    download_ahead_amount: i32,
    current_chap_idx: i32,
    total_chapters: i32,
    is_downloaded_loader: bool,
    mark_dup_enabled: bool,
) -> [i32; 6] {
    let save_progress = (!incognito && !page_has_error) as i32;
    let mark_complete =
        (save_progress == 1 && total_pages > 0 && page_index == total_pages - 1) as i32;
    let update_track = mark_complete;
    let delete_target = if mark_complete == 1 && remove_after_read_slots >= 0 {
        let target = i64::from(current_chap_idx) - i64::from(remove_after_read_slots);
        if target >= 0 && target < i64::from(total_chapters) {
            target as i32
        } else {
            -1
        }
    } else {
        -1
    };
    let mark_dups = (mark_complete == 1 && mark_dup_enabled) as i32;
    let download_ahead = (download_ahead_amount > 0
        && is_downloaded_loader
        && total_pages > 0
        && (page_number as f64 / total_pages as f64) > 0.25) as i32;

    [
        save_progress,
        mark_complete,
        update_track,
        delete_target,
        mark_dups,
        download_ahead,
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn preserves_selected_chapter_when_skip_read_enabled() {
        let kept = filter_reader_chapter_indices(
            &[1, 2, 3],
            &[1, 0, 1], // chap 1 read (selected), chap 2 unread, chap 3 read
            1,
            true,
            false,
            false,
            0,
            0,
            0,
        );
        assert_eq!(kept, vec![1, 0]);
    }

    #[test]
    fn evaluates_page_tick_completion_and_download_ahead() {
        let tick = evaluate_reader_page_tick(19, 20, 20, false, false, 2, 3, 5, 10, true, true);
        assert_eq!(tick, [1, 1, 1, 3, 1, 1]);

        let incog = evaluate_reader_page_tick(19, 20, 20, false, true, 2, 3, 5, 10, true, false);
        assert_eq!(incog, [0, 0, 0, -1, 0, 1]);

        // Invalid/extreme chapter indices are treated as no deletion, without i32 overflow.
        let extreme = evaluate_reader_page_tick(
            19, 20, 20, false, false, i32::MAX, 3, i32::MIN, 10, true, false,
        );
        assert_eq!(extreme[3], -1);
    }
}
