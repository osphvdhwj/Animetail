use std::cmp::Ordering;
use std::collections::HashSet;

/// Computes the first item index for next-chapter/episode navigation.
///
/// Missing current IDs preserve the legacy behavior: show all items when filtering
/// unread/unseen only, otherwise skip the first item because the current item is unknown.
pub fn next_items_start_index(current_index: i32, current_complete: bool, only_unread: bool, item_count: usize) -> i32 {
    let count = item_count.min(i32::MAX as usize) as i32;
    if only_unread {
        return current_index.max(0).min(count);
    }
    if current_index < 0 {
        return 1.min(count);
    }
    current_index.saturating_add(if current_complete { 1 } else { 0 }).clamp(0, count)
}

/// Returns the first unseen/unread item in the already-filtered order.
/// Zero means unseen/unread; non-zero means seen/read.
pub fn find_next_unseen_index(seen_flags: &[i32], descending: bool) -> i32 {
    let found = if descending { seen_flags.iter().rposition(|&seen| seen == 0) } else { seen_flags.iter().position(|&seen| seen == 0) };
    found.map(|index| index as i32).unwrap_or(-1)
}

fn check_tristate(flag_set: bool, mode: i32) -> bool {
    match mode {
        1 => flag_set,  // TriState.ENABLED_IS
        2 => !flag_set, // TriState.ENABLED_NOT
        _ => true,      // TriState.DISABLED
    }
}

/// Filters & sorts anime episodes or manga chapters in a single native pass.
///
/// `flags_bitmask` bits per item:
/// - bit 0 (`1`): `!seen / !read` (unviewed!)
/// - bit 1 (`2`): `bookmark`
/// - bit 2 (`4`): `fillermark`
/// - bit 3 (`8`): `is_downloaded || is_local`
///
/// `filter_modes`: `[unviewed_mode, bookmarked_mode, fillermarked_mode, downloaded_mode]` (`0=disabled, 1=is, 2=not`).
/// `sort_type`: `0=SOURCE, 1=NUMBER, 2=UPLOAD_DATE, 3=ALPHABET`.
#[allow(clippy::too_many_arguments)]
pub fn filter_and_sort_media_items(
    flags_bitmask: &[i32],
    filter_modes: &[i32],
    sort_type: i32,
    sort_descending: bool,
    source_orders: &[i64],
    numbers: &[f64],
    upload_dates: &[i64],
    names: &[String],
) -> Vec<i32> {
    let n = flags_bitmask.len();
    let f_un = *filter_modes.first().unwrap_or(&0);
    let f_bm = *filter_modes.get(1).unwrap_or(&0);
    let f_fl = *filter_modes.get(2).unwrap_or(&0);
    let f_dl = *filter_modes.get(3).unwrap_or(&0);

    let mut kept: Vec<usize> = Vec::with_capacity(n);
    for (i, &f) in flags_bitmask.iter().enumerate().take(n) {
        if check_tristate((f & 1) != 0, f_un)
            && check_tristate((f & 2) != 0, f_bm)
            && check_tristate((f & 4) != 0, f_fl)
            && check_tristate((f & 8) != 0, f_dl)
        {
            kept.push(i);
        }
    }

    let names_lower: Vec<String> = if sort_type == 3 {
        (0..n)
            .map(|i| names.get(i).map(|name| name.to_lowercase()).unwrap_or_default())
            .collect()
    } else {
        Vec::new()
    };

    kept.sort_by(|&a, &b| {
        let ord = match sort_type {
            // Note: SOURCE order is intentionally ascending when sortDescending=true (Mihon convention).
            0 => {
                let c = source_orders
                    .get(a)
                    .copied()
                    .unwrap_or(0)
                    .cmp(&source_orders.get(b).copied().unwrap_or(0));
                if sort_descending { c } else { c.reverse() }
            }
            1 => {
                let c = numbers
                    .get(a)
                    .copied()
                    .unwrap_or(0.0)
                    .total_cmp(&numbers.get(b).copied().unwrap_or(0.0));
                if sort_descending { c.reverse() } else { c }
            }
            2 => {
                let c = upload_dates
                    .get(a)
                    .copied()
                    .unwrap_or(0)
                    .cmp(&upload_dates.get(b).copied().unwrap_or(0));
                if sort_descending { c.reverse() } else { c }
            }
            3 => {
                let c = names_lower[a].cmp(&names_lower[b]);
                if sort_descending { c.reverse() } else { c }
            }
            _ => Ordering::Equal,
        };
        ord.then_with(|| a.cmp(&b))
    });

    kept.into_iter().map(|i| i as i32).collect()
}

/// Removes duplicate chapters sharing the same `chapter_number_bits` while preserving
/// first-seen order. Per distinct number, prefers `chapter_id == current_chapter_id`,
/// then `scanlator == current_scanlator`, else the first chapter.
pub fn remove_duplicate_chapter_indices(
    chapter_numbers: &[f64],
    chapter_ids: &[i64],
    scanlators: &[String],
    current_chapter_id: i64,
    current_scanlator: &str,
) -> Vec<i32> {
    let n = chapter_numbers
        .len()
        .min(chapter_ids.len())
        .min(scanlators.len());
    let mut group_order: Vec<u64> = Vec::with_capacity(n);
    let mut groups: std::collections::HashMap<u64, Vec<usize>> = std::collections::HashMap::new();

    for (i, &num) in chapter_numbers.iter().enumerate().take(n) {
        // Match Kotlin Double.toBits(): all NaN payloads share one canonical key.
        let key = if num.is_nan() { f64::NAN.to_bits() } else { num.to_bits() };
        if let Some(list) = groups.get_mut(&key) {
            list.push(i);
        } else {
            group_order.push(key);
            groups.insert(key, vec![i]);
        }
    }

    let mut out = Vec::with_capacity(group_order.len());
    for key in group_order {
        if let Some(indices) = groups.get(&key) {
            let picked = indices
                .iter()
                .copied()
                .find(|&idx| chapter_ids[idx] == current_chapter_id)
                .or_else(|| {
                    indices
                        .iter()
                        .copied()
                        .find(|&idx| scanlators[idx] == current_scanlator)
                })
                .unwrap_or(indices[0]);
            out.push(picked as i32);
        }
    }
    out
}

/// Filters & sorts feed candidate sources (enabled languages, non-disabled IDs,
/// pinned sources first, then case-insensitive `"(lang) name"`).
pub fn filter_and_sort_feed_sources(
    source_ids: &[i64],
    names: &[String],
    langs: &[String],
    enabled_langs: &[String],
    disabled_ids: &[i64],
    pinned_ids: &[i64],
) -> Vec<i32> {
    let n = source_ids.len().min(names.len()).min(langs.len());
    let lang_set: HashSet<&str> = enabled_langs.iter().map(String::as_str).collect();
    let disabled_set: HashSet<i64> = disabled_ids.iter().copied().collect();
    let pinned_set: HashSet<i64> = pinned_ids.iter().copied().collect();

    let mut kept: Vec<usize> = (0..n)
        .filter(|&i| {
            !disabled_set.contains(&source_ids[i]) && lang_set.contains(langs[i].as_str())
        })
        .collect();

    let labels_lower: Vec<String> = (0..n)
        .map(|i| format!("({}) {}", langs[i], names[i]).to_lowercase())
        .collect();

    kept.sort_by(|&a, &b| {
        let not_pinned_a = !pinned_set.contains(&source_ids[a]);
        let not_pinned_b = !pinned_set.contains(&source_ids[b]);
        not_pinned_a
            .cmp(&not_pinned_b)
            .then_with(|| labels_lower[a].cmp(&labels_lower[b]))
            .then_with(|| a.cmp(&b))
    });

    kept.into_iter().map(|i| i as i32).collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn next_items_start_index_preserves_history_navigation_semantics() {
        assert_eq!(next_items_start_index(2, false, false, 5), 2);
        assert_eq!(next_items_start_index(2, true, false, 5), 3);
        assert_eq!(next_items_start_index(2, true, true, 5), 2);
        assert_eq!(next_items_start_index(-1, false, true, 5), 0);
        assert_eq!(next_items_start_index(-1, false, false, 5), 1);
        assert_eq!(next_items_start_index(-1, false, false, 0), 0);
        assert_eq!(next_items_start_index(8, false, false, 5), 5);
        assert_eq!(next_items_start_index(i32::MAX, true, false, i32::MAX as usize), i32::MAX);
    }

    #[test]
    fn finds_next_unseen_in_display_order() {
        assert_eq!(find_next_unseen_index(&[1, 0, 1, 0], false), 1);
        assert_eq!(find_next_unseen_index(&[1, 0, 1, 0], true), 3);
        assert_eq!(find_next_unseen_index(&[1, 1], false), -1);
        assert_eq!(find_next_unseen_index(&[], true), -1);
    }

    #[test]
    fn filters_and_sorts_episodes_by_source_and_number() {
        // idx 0: unseen + dl, idx 1: seen + dl, idx 2: unseen + not dl
        let flags = [0b1001, 0b1000, 0b0001];
        let kept = filter_and_sort_media_items(
            &flags,
            &[1, 0, 0, 0], // unseen only
            0,             // SOURCE sort
            true,          // sortDescending=true -> ascending source_order
            &[30, 10, 20],
            &[1.0, 2.0, 3.0],
            &[0, 0, 0],
            &[],
        );
        assert_eq!(kept, vec![2, 0]); // source_order 20 before 30
    }

    #[test]
    fn alphabetic_sort_handles_short_name_arrays_without_panicking() {
        let sorted = filter_and_sort_media_items(
            &[0, 0, 0],
            &[0, 0, 0, 0],
            3,
            false,
            &[],
            &[],
            &[],
            &["Beta".into()],
        );
        assert_eq!(sorted, vec![1, 2, 0]);
    }

    #[test]
    fn collapses_duplicate_chapters_by_current_id_then_scanlator() {
        let kept = remove_duplicate_chapter_indices(
            &[1.0, 1.0, 2.0, 2.0],
            &[10, 11, 20, 21],
            &["GroupA".into(), "GroupB".into(), "GroupA".into(), "GroupB".into()],
            11,
            "GroupA",
        );
        assert_eq!(kept, vec![1, 2]);
    }

    #[test]
    fn canonicalizes_nan_payloads_like_kotlin_double_to_bits() {
        let first_nan = f64::from_bits(0x7ff8_0000_0000_0001);
        let second_nan = f64::from_bits(0x7ff8_0000_0000_0002);
        let kept = remove_duplicate_chapter_indices(
            &[first_nan, second_nan, 1.0],
            &[10, 11, 12],
            &["A".into(), "B".into(), "C".into()],
            11,
            "",
        );
        assert_eq!(kept, vec![1, 2]);
    }

    #[test]
    fn sorts_feed_sources_with_pinned_first_and_alpha_labels() {
        let idx = filter_and_sort_feed_sources(
            &[1, 2, 3],
            &["Zeta".into(), "Alpha".into(), "Beta".into()],
            &["en".into(), "en".into(), "jp".into()],
            &["en".into()],
            &[],
            &[1], // id 1 (Zeta) is pinned
        );
        assert_eq!(idx, vec![0, 1]);
    }
}
