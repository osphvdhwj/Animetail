use std::collections::{HashMap, HashSet};

/// Merges local and remote versioned entries (manga/anime/chapters/episodes/categories)
/// matched by composite string key.
///
/// Output is a flattened slice of 3-int tuples `[choice, local_idx, remote_idx]`:
/// - `choice = 0`: local only (`remote_idx = -1`)
/// - `choice = 1`: remote only (`local_idx = -1`)
/// - `choice = 2`: both exist, keep local (`local_version >= remote_version` or `local > remote` when `strict_gt`)
/// - `choice = 3`: both exist, take remote
pub fn merge_versioned_key_pairs(
    local_keys: &[String],
    local_versions: &[i64],
    remote_keys: &[String],
    remote_versions: &[i64],
    strict_gt: bool,
) -> Vec<i32> {
    let mut local_map: HashMap<&str, usize> = HashMap::with_capacity(local_keys.len());
    for (i, k) in local_keys.iter().enumerate() {
        local_map.insert(k.as_str(), i);
    }
    let mut remote_map: HashMap<&str, usize> = HashMap::with_capacity(remote_keys.len());
    for (i, k) in remote_keys.iter().enumerate() {
        remote_map.insert(k.as_str(), i);
    }

    let mut seen: HashSet<&str> = HashSet::with_capacity(local_keys.len() + remote_keys.len());
    let mut out = Vec::with_capacity((local_keys.len() + remote_keys.len()) * 3);

    for key in local_keys.iter().chain(remote_keys.iter()) {
        let k = key.as_str();
        if !seen.insert(k) {
            continue;
        }
        let li = local_map.get(k).copied();
        let ri = remote_map.get(k).copied();
        match (li, ri) {
            (Some(l), None) => out.extend_from_slice(&[0, l as i32, -1]),
            (None, Some(r)) => out.extend_from_slice(&[1, -1, r as i32]),
            (Some(l), Some(r)) => {
                let lv = local_versions.get(l).copied().unwrap_or(0);
                let rv = remote_versions.get(r).copied().unwrap_or(0);
                let local_wins = if strict_gt { lv > rv } else { lv >= rv };
                let choice = if local_wins { 2 } else { 3 };
                out.extend_from_slice(&[choice, l as i32, r as i32]);
            }
            (None, None) => {}
        }
    }
    out
}

/// Plans chapter URL reconciliation before the database layer applies updates.
///
/// Returns a packed IntArray: the first match_source_urls.len() values map each
/// prepared incoming URL to the first matching database index (or -1); the remaining
/// db_urls.len() values are 1 when that database row should be removed, else 0.
/// retained_source_urls preserves the original pre-prepare URL set used by the Kotlin sync flow.
pub fn plan_chapter_sync(
    match_source_urls: &[String],
    retained_source_urls: &[String],
    db_urls: &[String],
) -> Vec<i32> {
    let mut db_by_url: HashMap<&str, usize> = HashMap::with_capacity(db_urls.len());
    for (index, url) in db_urls.iter().enumerate() {
        db_by_url.entry(url.as_str()).or_insert(index);
    }
    let retained_set: HashSet<&str> = retained_source_urls.iter().map(String::as_str).collect();
    let mut out = Vec::with_capacity(match_source_urls.len() + db_urls.len());
    out.extend(match_source_urls.iter().map(|url| {
        db_by_url.get(url.as_str()).map(|index| *index as i32).unwrap_or(-1)
    }));
    out.extend(db_urls.iter().map(|url| (!retained_set.contains(url.as_str())) as i32));
    out
}

/// Plans anime season URL reconciliation before Kotlin applies database updates.
/// Returns source-to-database indices followed by one removal flag per database row.
/// Duplicate database URLs resolve to the first row, matching the Kotlin lookup behavior.
pub fn plan_season_sync(source_urls: &[String], db_urls: &[String]) -> Vec<i32> {
    plan_chapter_sync(source_urls, source_urls, db_urls)
}

/// Evaluates episode or chapter backup/sync merge conflicts against existing DB items.
///
/// For each backup item, produces 5 ints `[action, local_idx, next_seen, next_bm_fl, use_local_pos]`:
/// - `action = 0`: skip (identical comparison key)
/// - `action = 1`: insert new item (`local_idx = -1`)
/// - `action = 2`: update existing item at `local_idx`:
///   - `next_seen` = `0|1`
///   - `next_bm_fl` = bit0(`bookmark`) | bit1(`fillermark`)
///   - `use_local_pos` = `1` if `lastSecondSeen`/`lastPageRead` should come from `db`, `0` from `backup`
#[allow(clippy::too_many_arguments)]
pub fn resolve_restore_item_states(
    local_urls: &[String],
    local_flags: &[i32], // bit0=seen/read, bit1=bookmark, bit2=fillermark, bit3=pos_nonzero
    local_comp_hashes: &[i64],
    remote_urls: &[String],
    remote_flags: &[i32],
    remote_comp_hashes: &[i64],
    is_sync: bool,
) -> Vec<i32> {
    let mut local_by_url: HashMap<&str, usize> = HashMap::with_capacity(local_urls.len());
    for (i, u) in local_urls.iter().enumerate() {
        local_by_url.insert(u.as_str(), i);
    }

    let n = remote_urls.len();
    let mut out = Vec::with_capacity(n * 5);

    for (i, remote_url) in remote_urls.iter().enumerate().take(n) {
        let Some(&li) = local_by_url.get(remote_url.as_str()) else {
            out.extend_from_slice(&[1, -1, 0, 0, 0]);
            continue;
        };
        let l_hash = local_comp_hashes.get(li).copied().unwrap_or(0);
        let r_hash = remote_comp_hashes.get(i).copied().unwrap_or(0);
        if l_hash != 0 && l_hash == r_hash {
            out.extend_from_slice(&[0, li as i32, 0, 0, 0]);
            continue;
        }

        let lf = local_flags.get(li).copied().unwrap_or(0);
        let rf = remote_flags.get(i).copied().unwrap_or(0);

        let l_seen = (lf & 1) != 0;
        let l_bm = (lf & 2) != 0;
        let l_fl = (lf & 4) != 0;
        let l_pos_nz = (lf & 8) != 0;

        let r_seen = (rf & 1) != 0;
        let r_bm = (rf & 2) != 0;
        let r_fl = (rf & 4) != 0;
        let r_pos_nz = (rf & 8) != 0;

        let bm = (r_bm || l_bm) as i32;
        let fl = (r_fl || l_fl) as i32;
        let bm_fl = bm | (fl << 1);

        let (next_seen, use_local_pos) = if is_sync {
            (r_seen as i32, 0)
        } else if l_seen && !r_seen {
            (1, 1)
        } else if !r_pos_nz && l_pos_nz {
            (r_seen as i32, 1)
        } else {
            (r_seen as i32, 0)
        };

        out.extend_from_slice(&[2, li as i32, next_seen, bm_fl, use_local_pos]);
    }
    out
}

/// Selects related-anime URL indices per source group, preserving group order.
/// The packed result is [group_count, group_index, item_count, item_indices...].
/// URLs are deduplicated within each group, the current anime is excluded, and
/// the per-group limit is applied after filtering.
pub fn plan_related_anime_groups(
    group_sizes: &[i32],
    urls: &[String],
    current_url: &str,
    max_per_group: usize,
) -> Vec<i32> {
    let mut output = Vec::new();
    if max_per_group == 0 { return vec![0]; }
    let mut offset = 0usize;
    let mut groups = Vec::<(usize, Vec<usize>)>::new();
    for (group_index, raw_size) in group_sizes.iter().enumerate() {
        let size = (*raw_size).max(0) as usize;
        let end = offset.saturating_add(size).min(urls.len());
        let mut seen = HashSet::<&str>::with_capacity(end.saturating_sub(offset));
        let mut selected = Vec::new();
        for (index, url) in urls.iter().enumerate().take(end).skip(offset) {
            if url != current_url && seen.insert(url.as_str()) {
                selected.push(index);
                if selected.len() == max_per_group { break; }
            }
        }
        if !selected.is_empty() {
            groups.push((group_index, selected));
        }
        offset = end;
    }
    output.push(groups.len() as i32);
    for (group_index, indices) in groups {
        output.push(group_index as i32);
        output.push(indices.len() as i32);
        output.extend(indices.into_iter().map(|index| index as i32));
    }
    output
}


/// Selects unseen/unread entry indices at or below a remote tracker progress value.
/// The caller supplies entries in ascending recognized-number order.
pub fn plan_track_progress_updates(
    entry_numbers: &[f64],
    seen_flags: &[i32],
    remote_progress: f64,
) -> Vec<i32> {
    if !remote_progress.is_finite() { return Vec::new(); }
    entry_numbers.iter().zip(seen_flags.iter()).enumerate()
        .filter_map(|(index, (number, seen))| {
            (number.is_finite() && *number <= remote_progress && (*seen & 1) == 0).then_some(index as i32)
        })
        .collect()
}


/// Returns the last contiguous seen/read entry number from already ascending entries.
/// Stops at the first unseen entry and returns 0.0 when the first entry is unseen.
pub fn continuous_progress(entry_numbers: &[f64], seen_flags: &[i32]) -> f64 {
    let mut progress = 0.0;
    for (number, seen) in entry_numbers.iter().zip(seen_flags.iter()) {
        // A seen row without a finite recognized number cannot extend a contiguous
        // progress prefix. Never let NaN/Infinity poison the value sent to trackers.
        if (*seen & 1) == 0 || !number.is_finite() { break; }
        progress = *number;
    }
    progress
}

/// Selects tracker rows that are logged in and whose progress is behind the requested value.
/// Mirrors Kotlin's `target <= current` guard, including NaN behavior.
pub fn plan_eligible_tracker_indices(logged_in_flags: &[i32], current_progress: &[f64], target_progress: f64) -> Vec<i32> {
    logged_in_flags.iter().zip(current_progress.iter()).enumerate()
        .filter_map(|(index, (logged_in, current))| {
            (*logged_in != 0 && !matches!(target_progress.partial_cmp(current), Some(std::cmp::Ordering::Less | std::cmp::Ordering::Equal))).then_some(index as i32)
        }).collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn continuous_progress_stops_at_first_unseen_entry() {
        assert_eq!(continuous_progress(&[1.0, 2.0, 3.0, 4.0], &[1, 1, 0, 1]), 2.0);
        assert_eq!(continuous_progress(&[1.0, 2.0], &[0, 1]), 0.0);
        assert_eq!(continuous_progress(&[1.0, 2.0], &[1]), 1.0);
        assert_eq!(continuous_progress(&[f64::NAN, 2.0], &[1, 1]), 0.0);
        assert_eq!(continuous_progress(&[1.0, f64::INFINITY, 3.0], &[1, 1, 1]), 1.0);
        assert_eq!(continuous_progress(&[1.0, f64::NAN, 3.0], &[1, 1, 1]), 1.0);
        assert_eq!(continuous_progress(&[], &[]), 0.0);
    }

    #[test]
    fn plans_eligible_trackers_respects_login_and_progress_guard() {
        assert_eq!(plan_eligible_tracker_indices(&[1, 1, 0, 1], &[2.0, 5.0, 0.0, 1.0], 3.0), vec![0, 3]);
        assert_eq!(plan_eligible_tracker_indices(&[1], &[2.0], f64::NAN), vec![0]);
        assert!(plan_eligible_tracker_indices(&[0], &[0.0], 1.0).is_empty());
    }

    #[test]
    fn plans_track_progress_updates_only_unseen_entries_within_remote_progress() {
        assert_eq!(plan_track_progress_updates(&[1.0, 2.0, 3.0, 4.0], &[1, 0, 0, 1], 3.0), vec![1, 2]);
        assert!(plan_track_progress_updates(&[1.0, 2.0], &[0, 0], f64::NAN).is_empty());
        assert!(plan_track_progress_updates(&[], &[], 5.0).is_empty());
    }

    #[test]
    fn plans_chapter_sync_matches_first_duplicate_and_marks_missing_rows() {
        let plan = plan_chapter_sync(
            &["new".into(), "existing".into(), "shared".into()],
            &["existing".into(), "shared".into()],
            &["existing".into(), "removed".into(), "shared".into(), "shared".into()],
        );
        assert_eq!(plan, vec![-1, 0, 2, 0, 1, 0, 0]);
    }

    #[test]
    fn plans_chapter_sync_with_empty_inputs() {
        assert!(plan_chapter_sync(&[], &[], &[]).is_empty());
        assert_eq!(plan_chapter_sync(&[], &[], &["gone".into()]), vec![1]);
        assert_eq!(plan_chapter_sync(&["fresh".into()], &["fresh".into()], &[]), vec![-1]);
    }

    #[test]
    fn plans_season_sync_matches_first_duplicate_and_marks_removed_rows() {
        let plan = plan_season_sync(
            &["new".into(), "existing".into(), "shared".into()],
            &["existing".into(), "removed".into(), "shared".into(), "shared".into()],
        );
        assert_eq!(plan, vec![-1, 0, 2, 0, 1, 0, 0]);
    }

    #[test]
    fn plans_season_sync_with_empty_inputs() {
        assert!(plan_season_sync(&[], &[]).is_empty());
        assert_eq!(plan_season_sync(&[], &["gone".into()]), vec![1]);
        assert_eq!(plan_season_sync(&["fresh".into()], &[]), vec![-1]);
    }

    #[test]
    fn plans_related_anime_groups_with_dedup_exclusion_limit_and_empty_groups() {
        let plan = plan_related_anime_groups(
            &[5, 2, 1],
            &["self".into(), "a".into(), "a".into(), "b".into(), "c".into(),
              "self".into(), "d".into(), "self".into(),],
            "self",
            2,
        );
        assert_eq!(plan, vec![2, 0, 2, 1, 3, 1, 1, 6]);
    }

    #[test]
    fn plans_related_anime_groups_with_zero_limit_and_empty_input() {
        assert_eq!(plan_related_anime_groups(&[], &[], "self", 10), vec![0]);
        assert_eq!(plan_related_anime_groups(&[1], &["a".into()], "self", 0), vec![0]);
    }

    #[test]
    fn merges_versioned_entries_choosing_higher_version() {
        let merged = merge_versioned_key_pairs(
            &["a".into(), "b".into()],
            &[5, 2],
            &["b".into(), "c".into()],
            &[9, 1],
            false,
        );
        assert_eq!(merged, vec![0, 0, -1, 3, 1, 0, 1, -1, 1]);
    }

    #[test]
    fn resolves_backup_restore_and_sync_conflicts() {
        let res = resolve_restore_item_states(
            &["u1".into(), "u2".into()],
            &[0b1001, 0b0010], // u1 seen+pos>0, u2 bookmark
            &[11, 22],
            &["u1".into(), "u2".into(), "u3".into()],
            &[0b0000, 0b0001, 0b0000],
            &[99, 88, 77],
            false,
        );
        // u1 -> update preserving seen=1 & local pos; u2 -> update seen=1 + merged bm=1; u3 -> insert
        assert_eq!(
            res,
            vec![
                2, 0, 1, 0, 1,
                2, 1, 1, 1, 0,
                1, -1, 0, 0, 0
            ]
        );
    }
}


/// Returns stable backup-entry indices: new entries first, then newest modified first.
/// Equal keys retain their original order, matching Kotlin's stable sortedWith behavior.
pub fn sort_backup_entry_indices(
    backup_source_ids: &[i64],
    backup_urls: &[String],
    backup_modified_at: &[i64],
    local_source_ids: &[i64],
    local_urls: &[String],
) -> Vec<i32> {
    let local: HashSet<(i64, &str)> = local_source_ids.iter().zip(local_urls.iter())
        .map(|(source, url)| (*source, url.as_str()))
        .collect();
    let count = backup_source_ids.len().min(backup_urls.len());
    let mut indices: Vec<usize> = (0..count).collect();
    indices.sort_by(|&a, &b| {
        let a_exists = local.contains(&(backup_source_ids[a], backup_urls[a].as_str()));
        let b_exists = local.contains(&(backup_source_ids[b], backup_urls[b].as_str()));
        a_exists.cmp(&b_exists).then_with(|| {
            backup_modified_at.get(b).copied().unwrap_or(0)
                .cmp(&backup_modified_at.get(a).copied().unwrap_or(0))
        })
    });
    indices.into_iter().map(|i| i as i32).collect()
}

#[cfg(test)]
mod backup_order_tests {
    use super::sort_backup_entry_indices;

    #[test]
    fn sorts_new_first_then_newest_and_preserves_equal_order() {
        let plan = sort_backup_entry_indices(
            &[1, 1, 2, 1, 2],
            &["old".into(), "new".into(), "local".into(), "same".into(), "new2".into()],
            &[10, 30, 100, 30, 20],
            &[1, 2],
            &["same".into(), "local".into()],
        );
        assert_eq!(plan, vec![1, 4, 0, 2, 3]);
    }

    #[test]
    fn matches_backup_identity_by_source_and_url_and_keeps_equal_timestamp_order() {
        let plan = sort_backup_entry_indices(
            &[1, 2, 1, 1],
            &["shared".into(), "shared".into(), "fresh-a".into(), "fresh-b".into()],
            &[5, 5, 10, 10],
            &[1],
            &["shared".into()],
        );
        assert_eq!(plan, vec![2, 3, 1, 0]);
    }

    #[test]
    fn handles_empty_and_mismatched_input_arrays() {
        assert!(sort_backup_entry_indices(&[], &[], &[], &[], &[]).is_empty());
        assert_eq!(
            sort_backup_entry_indices(&[1, 2], &["a".into()], &[], &[], &[]),
            vec![0],
        );
    }
}
