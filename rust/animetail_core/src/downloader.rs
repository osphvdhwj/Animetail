use std::collections::{HashMap, HashSet};

/// Determines whether a favorite entry is eligible for automatic new-item downloads.
/// Exclusion always wins; an empty inclusion list means all non-excluded categories.
pub fn should_download_new_items(
    favorite: bool,
    category_ids: &[i64],
    included_category_ids: &[i64],
    excluded_category_ids: &[i64],
) -> bool {
    if !favorite { return false; }
    let categories: &[i64] = if category_ids.is_empty() { &[0] } else { category_ids };
    if categories.iter().any(|id| excluded_category_ids.contains(id)) {
        return false;
    }
    included_category_ids.is_empty()
        || categories.iter().any(|id| included_category_ids.contains(id))
}


/// Selects active queue indices up to `max_sources` distinct sources and `max_per_source` per source,
/// ignoring entries whose status exceeds `max_active_status` (e.g. already DOWNLOADED/ERROR).
pub fn select_active_download_indices(
    source_ids: &[i64],
    statuses: &[i32],
    max_active_status: i32,
    max_sources: i32,
    max_per_source: i32,
) -> Vec<i32> {
    if max_sources <= 0 || max_per_source <= 0 {
        return Vec::new();
    }
    let n = source_ids.len().min(statuses.len());
    let max_s = max_sources as usize;
    let max_p = max_per_source as usize;

    // Keep the first-seen source order while using an index map for O(1)
    // bucket lookup. The previous Vec::find scan became quadratic as source
    // diversity and queue size grew.
    let mut source_order: Vec<(i64, Vec<i32>)> = Vec::new();
    let mut source_positions: HashMap<i64, usize> = HashMap::with_capacity(max_s.min(n));
    for i in 0..n {
        if statuses[i] > max_active_status {
            continue;
        }
        let sid = source_ids[i];
        if let Some(&bucket_idx) = source_positions.get(&sid) {
            let list = &mut source_order[bucket_idx].1;
            if list.len() < max_p {
                list.push(i as i32);
            }
        } else if source_order.len() < max_s {
            source_positions.insert(sid, source_order.len());
            source_order.push((sid, vec![i as i32]));
        }
    }

    let mut out = Vec::new();
    for (_, list) in source_order {
        out.extend(list);
    }
    out
}

/// Evaluates multi-select range update used across Anime/Manga Updates & history screens.
///
/// Returns `[new_start_pos, new_end_pos, ...ids_to_select]`.
/// `selected_ids` holds all currently selected item IDs before applying the toggle on `selected_index`.
pub fn compute_shift_selection_range(
    item_ids: &[i64],
    selected_ids: &[i64],
    selected_index: i32,
    selected: bool,
    from_long_press: bool,
    start_pos: i32,
    end_pos: i32,
) -> (i32, i32, Vec<i64>) {
    if selected_index < 0 || (selected_index as usize) >= item_ids.len() {
        return (start_pos, end_pos, selected_ids.to_vec());
    }
    let target_id = item_ids[selected_index as usize];
    let mut set: HashSet<i64> = selected_ids.iter().copied().collect();
    if set.contains(&target_id) == selected {
        return (start_pos, end_pos, selected_ids.to_vec());
    }

    let first_selection = !item_ids.iter().any(|id| set.contains(id));
    if selected {
        set.insert(target_id);
    } else {
        set.remove(&target_id);
    }

    let mut new_start = start_pos;
    let mut new_end = end_pos;

    if selected && from_long_press {
        if first_selection {
            new_start = selected_index;
            new_end = selected_index;
        } else if selected_index < start_pos {
            for idx in (selected_index + 1)..start_pos {
                set.insert(item_ids[idx as usize]);
            }
            new_start = selected_index;
        } else if selected_index > end_pos {
            for idx in (end_pos + 1)..selected_index {
                set.insert(item_ids[idx as usize]);
            }
            new_end = selected_index;
        }
    } else if !from_long_press {
        if !selected {
            if selected_index == start_pos {
                new_start = item_ids
                    .iter()
                    .position(|id| set.contains(id))
                    .map(|p| p as i32)
                    .unwrap_or(-1);
            } else if selected_index == end_pos {
                new_end = item_ids
                    .iter()
                    .rposition(|id| set.contains(id))
                    .map(|p| p as i32)
                    .unwrap_or(-1);
            }
        } else {
            if start_pos < 0 || selected_index < start_pos {
                new_start = selected_index;
            }
            if selected_index > end_pos {
                new_end = selected_index;
            }
        }
    }

    let ordered: Vec<i64> = set.into_iter().collect();
    (new_start, new_end, ordered)
}

#[cfg(test)]
mod tests {
    use super::*;


    #[test]
    fn automatic_download_category_rules_match_preferences() {
        assert!(should_download_new_items(true, &[1], &[], &[]));
        assert!(should_download_new_items(true, &[1], &[1, 2], &[]));
        assert!(!should_download_new_items(true, &[1], &[2], &[]));
        assert!(!should_download_new_items(true, &[1, 2], &[1], &[2]));
        assert!(!should_download_new_items(false, &[1], &[], &[]));
        assert!(should_download_new_items(true, &[], &[0], &[]));
        assert!(!should_download_new_items(true, &[], &[], &[0]));
    }

    #[test]
    fn selects_active_downloads_per_source_and_limit() {
        let active = select_active_download_indices(
            &[10, 10, 10, 20, 30, 40],
            &[1, 1, 1, 2, 1, 1],
            2, // max active
            2, // max sources
            2, // max per source
        );
        // Takes source 10 (indices 0, 1) and source 20 (index 3); ignores 30/40 (>2 sources)
        assert_eq!(active, vec![0, 1, 3]);

        // Interleaved queue items remain grouped in the order each source first appeared.
        let interleaved = select_active_download_indices(
            &[20, 10, 20, 10, 30, 20],
            &[1, 1, 1, 1, 1, 1],
            2,
            2,
            2,
        );
        assert_eq!(interleaved, vec![0, 2, 1, 3]);
    }

    #[test]
    fn computes_shift_selection_range_forward_and_backward() {
        let ids = [100, 101, 102, 103, 104];
        let (s1, e1, sel1) = compute_shift_selection_range(&ids, &[], 1, true, true, -1, -1);
        assert_eq!((s1, e1), (1, 1));
        assert_eq!(sel1, vec![101]);

        let (s2, e2, sel2) = compute_shift_selection_range(&ids, &sel1, 4, true, true, s1, e1);
        assert_eq!((s2, e2), (1, 4));
        let mut sorted = sel2;
        sorted.sort();
        assert_eq!(sorted, vec![101, 102, 103, 104]);
    }
}
