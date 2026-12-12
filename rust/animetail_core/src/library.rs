use std::cmp::Ordering;

fn check_tristate(flag_set: bool, mode: i32) -> bool {
    match mode {
        1 => flag_set,  // TriState.ENABLED_IS
        2 => !flag_set, // TriState.ENABLED_NOT
        _ => true,      // TriState.DISABLED
    }
}

/// Filters anime or manga library items using unified tri-state & tracker bitmasks.
///
/// `flags_bitmask` bits per item:
/// - bit 0 (`1`): `is_local || download_count > 0`
/// - bit 1 (`2`): `unviewed_count > 0`
/// - bit 2 (`4`): `has_started`
/// - bit 3 (`8`): `has_bookmarks`
/// - bit 4 (`16`): `is_completed`
/// - bit 5 (`32`): `fetch_interval < 0`
///
/// `filter_modes`: `[downloaded, unviewed, started, bookmarked, completed, interval_custom, skip_outside_release_period]`.
pub fn filter_library_indices(
    flags_bitmask: &[i32],
    filter_modes: &[i32],
    item_track_masks: &[i64],
    included_track_mask: i64,
    excluded_track_mask: i64,
) -> Vec<i32> {
    let n = flags_bitmask.len();
    let f_dl = *filter_modes.first().unwrap_or(&0);
    let f_un = *filter_modes.get(1).unwrap_or(&0);
    let f_st = *filter_modes.get(2).unwrap_or(&0);
    let f_bk = *filter_modes.get(3).unwrap_or(&0);
    let f_cp = *filter_modes.get(4).unwrap_or(&0);
    let f_iv = *filter_modes.get(5).unwrap_or(&0);
    let check_iv = *filter_modes.get(6).unwrap_or(&0) != 0;
    let check_tracks = included_track_mask != 0 || excluded_track_mask != 0;

    let mut out = Vec::with_capacity(n);
    for (i, &f) in flags_bitmask.iter().enumerate().take(n) {
        let ok = check_tristate((f & 1) != 0, f_dl)
            && check_tristate((f & 2) != 0, f_un)
            && check_tristate((f & 4) != 0, f_st)
            && check_tristate((f & 8) != 0, f_bk)
            && check_tristate((f & 16) != 0, f_cp)
            && (!check_iv || check_tristate((f & 32) != 0, f_iv));

        if !ok {
            continue;
        }
        if check_tracks {
            let mask = *item_track_masks.get(i).unwrap_or(&0);
            if excluded_track_mask != 0 && (mask & excluded_track_mask) != 0 {
                continue;
            }
            if included_track_mask != 0 && (mask & included_track_mask) == 0 {
                continue;
            }
        }
        out.push(i as i32);
    }
    out
}

/// Sorts library indices using the unified Animetail/Mihon comparator rules.
///
/// `sort_type`:
/// - `0`: Alphabetical
/// - `1`: LastViewed (`lastSeen` / `lastRead`)
/// - `2`: LastUpdate
/// - `3`: UnviewedCount (0 always placed at end; non-zero sorted by count + direction)
/// - `4`: TotalCount
/// - `5`: LatestUpload
/// - `6`: FetchedAt
/// - `7`: DateAdded
/// - `8`: TrackerMean
/// - `9`: AiringTime (unviewed count first, airing_at == 0 pushed last)
#[allow(clippy::too_many_arguments)]
pub fn sort_library_indices(
    titles: &[String],
    last_viewed: &[i64],
    last_update: &[i64],
    unviewed_count: &[i64],
    total_count: &[i64],
    latest_upload: &[i64],
    fetched_at: &[i64],
    date_added: &[i64],
    tracker_score: &[f64],
    airing_at: &[i64],
    sort_type: i32,
    ascending: bool,
) -> Vec<i32> {
    let n = titles.len();
    if n == 0 {
        return Vec::new();
    }
    let titles_lower: Vec<String> = titles.iter().map(|s| s.to_lowercase()).collect();
    let mut indices: Vec<usize> = (0..n).collect();

    let flip = |ord: Ordering| if ascending { ord } else { ord.reverse() };

    indices.sort_by(|&a, &b| {
        let primary = match sort_type {
            0 => flip(titles_lower[a].cmp(&titles_lower[b])),
            1 => flip(last_viewed.get(a).copied().unwrap_or(0).cmp(&last_viewed.get(b).copied().unwrap_or(0))),
            2 => flip(last_update.get(a).copied().unwrap_or(0).cmp(&last_update.get(b).copied().unwrap_or(0))),
            3 => {
                let ua = unviewed_count.get(a).copied().unwrap_or(0);
                let ub = unviewed_count.get(b).copied().unwrap_or(0);
                if ua == ub {
                    Ordering::Equal
                } else if ua == 0 {
                    Ordering::Greater
                } else if ub == 0 {
                    Ordering::Less
                } else {
                    flip(ua.cmp(&ub))
                }
            }
            4 => flip(total_count.get(a).copied().unwrap_or(0).cmp(&total_count.get(b).copied().unwrap_or(0))),
            5 => flip(latest_upload.get(a).copied().unwrap_or(0).cmp(&latest_upload.get(b).copied().unwrap_or(0))),
            6 => flip(fetched_at.get(a).copied().unwrap_or(0).cmp(&fetched_at.get(b).copied().unwrap_or(0))),
            7 => flip(date_added.get(a).copied().unwrap_or(0).cmp(&date_added.get(b).copied().unwrap_or(0))),
            8 => {
                let sa = tracker_score.get(a).copied().unwrap_or(-1.0);
                let sb = tracker_score.get(b).copied().unwrap_or(-1.0);
                flip(sa.total_cmp(&sb))
            }
            9 => {
                let ua = unviewed_count.get(a).copied().unwrap_or(0);
                let ub = unviewed_count.get(b).copied().unwrap_or(0);
                if ua != ub {
                    flip(ua.cmp(&ub))
                } else {
                    let aa = airing_at.get(a).copied().unwrap_or(0);
                    let ab = airing_at.get(b).copied().unwrap_or(0);
                    if aa == ab {
                        Ordering::Equal
                    } else if aa == 0 {
                        Ordering::Greater
                    } else if ab == 0 {
                        Ordering::Less
                    } else {
                        flip(aa.cmp(&ab))
                    }
                }
            }
            _ => flip(titles_lower[a].cmp(&titles_lower[b])),
        };

        primary
            .then_with(|| titles_lower[a].cmp(&titles_lower[b]))
            .then_with(|| a.cmp(&b))
    });

    indices.into_iter().map(|i| i as i32).collect()
}

/// Evaluates whether library entries should be updated or skipped during background update jobs.
///
/// `flags_bitmask` per entry:
/// - bit 0 (`1`): `updateStrategy == ALWAYS_UPDATE`
/// - bit 1 (`2`): `status == COMPLETED`
/// - bit 2 (`4`): `unviewed_count != 0`
/// - bit 3 (`8`): `total_count > 0 && !has_started`
/// - bit 4 (`16`): `next_update > fetch_window_upper_bound`
///
/// `restrictions_mask`: bit0=NON_COMPLETED, bit1=HAS_UNVIEWED, bit2=NON_VIEWED, bit3=OUTSIDE_RELEASE_PERIOD.
///
/// Return code per entry:
/// `0 = UPDATE`, `1 = SKIP_NOT_ALWAYS_UPDATE`, `2 = SKIP_COMPLETED`,
/// `3 = SKIP_NOT_CAUGHT_UP`, `4 = SKIP_NOT_STARTED`, `5 = SKIP_OUTSIDE_RELEASE_PERIOD`.
pub fn evaluate_library_update_filters(flags_bitmask: &[i32], restrictions_mask: i32) -> Vec<i32> {
    flags_bitmask
        .iter()
        .map(|&f| {
            if (f & 1) == 0 {
                1
            } else if (restrictions_mask & 1) != 0 && (f & 2) != 0 {
                2
            } else if (restrictions_mask & 2) != 0 && (f & 4) != 0 {
                3
            } else if (restrictions_mask & 4) != 0 && (f & 8) != 0 {
                4
            } else if (restrictions_mask & 8) != 0 && (f & 16) != 0 {
                5
            } else {
                0
            }
        })
        .collect()
}

/// Filters grouped history entries by minimum epoch day.
/// `header_epoch_days[i] == i64::MIN` marks an item row; any other value is a header epoch day.
pub fn filter_history_indices(header_epoch_days: &[i64], min_epoch_day: i64) -> Vec<i32> {
    let mut kept = Vec::with_capacity(header_epoch_days.len());
    let mut include_group = false;
    for (idx, &day) in header_epoch_days.iter().enumerate() {
        if day != i64::MIN {
            include_group = day >= min_epoch_day;
            if include_group {
                kept.push(idx as i32);
            }
        } else if include_group {
            kept.push(idx as i32);
        }
    }
    kept
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn filters_library_items_by_flags_and_trackers() {
        let kept = filter_library_indices(
            &[0b000011, 0b000111, 0b010010, 0b100001],
            &[1, 1, 0, 0, 0, 0, 0], // require downloaded + unviewed
            &[0b01, 0b10, 0b01, 0b01],
            0b01,
            0b10,
        );
        // idx 0 matches dl+unviewed & track bit0 without bit1
        // idx 1 excluded by track bit1
        // idx 2 excluded by downloaded=0
        // idx 3 excluded by unviewed=0
        assert_eq!(kept, vec![0]);
    }

    #[test]
    fn sorts_unviewed_with_zeros_always_last_and_alpha_tiebreak() {
        let titles = vec!["Beta".to_string(), "Alpha".to_string(), "Zero".to_string()];
        let unviewed = vec![5, 2, 0];
        let z = vec![0; 3];
        let f = vec![0.0; 3];

        let asc = sort_library_indices(&titles, &z, &z, &unviewed, &z, &z, &z, &z, &f, &z, 3, true);
        assert_eq!(asc, vec![1, 0, 2]); // 2, 5, 0

        let desc = sort_library_indices(&titles, &z, &z, &unviewed, &z, &z, &z, &z, &f, &z, 3, false);
        assert_eq!(desc, vec![0, 1, 2]); // 5, 2, 0
    }

    #[test]
    fn evaluates_update_restrictions() {
        let res = evaluate_library_update_filters(&[0b00000, 0b00011, 0b00101, 0b01001, 0b10001, 0b00001], 0b1111);
        assert_eq!(res, vec![1, 2, 3, 4, 5, 0]);
    }

    #[test]
    fn filters_history_groups_by_min_epoch_day() {
        let days = [100, i64::MIN, i64::MIN, 95, i64::MIN, 80, i64::MIN];
        assert_eq!(filter_history_indices(&days, 95), vec![0, 1, 2, 3, 4]);
        assert_eq!(filter_history_indices(&days, 100), vec![0, 1, 2]);
        assert_eq!(filter_history_indices(&days, 101), Vec::<i32>::new());
    }
}


/// Selects library candidates by category for both manga and anime update jobs.
/// A concrete category takes precedence over include/exclude preferences. In global mode,
/// an empty include list means all categories; exclusions are always applied.
pub fn filter_library_category_indices(
    category_ids: &[i64],
    selected_category_id: i64,
    included_category_ids: &[i64],
    excluded_category_ids: &[i64],
) -> Vec<i32> {
    use std::collections::HashSet;

    if selected_category_id != -1 {
        return category_ids.iter().enumerate()
            .filter_map(|(index, id)| (*id == selected_category_id).then_some(index as i32))
            .collect();
    }

    let included: HashSet<i64> = included_category_ids.iter().copied().collect();
    let excluded: HashSet<i64> = excluded_category_ids.iter().copied().collect();
    let filter_included = !included.is_empty();

    category_ids.iter().enumerate()
        .filter_map(|(index, id)| {
            ((!filter_included || included.contains(id)) && !excluded.contains(id))
                .then_some(index as i32)
        })
        .collect()
}

#[cfg(test)]
mod category_selection_tests {
    use super::filter_library_category_indices;

    #[test]
    fn selects_explicit_category_without_applying_global_preferences() {
        assert_eq!(
            filter_library_category_indices(&[1, 2, 1, 3], 1, &[2], &[1]),
            vec![0, 2],
        );
    }

    #[test]
    fn applies_include_and_exclude_categories_in_global_mode() {
        assert_eq!(
            filter_library_category_indices(&[1, 2, 3, 2, 4], -1, &[2, 3], &[3]),
            vec![1, 3],
        );
    }

    #[test]
    fn empty_include_means_all_except_excluded_and_empty_library_is_safe() {
        assert_eq!(
            filter_library_category_indices(&[1, 2, 3], -1, &[], &[2]),
            vec![0, 2],
        );
        assert!(filter_library_category_indices(&[], -1, &[], &[]).is_empty());
    }
}


/// Returns indices whose numeric library grouping value matches the selected value.
pub fn filter_library_value_indices(values: &[i64], selected_value: i64) -> Vec<i32> {
    values.iter().enumerate()
        .filter_map(|(index, value)| (*value == selected_value).then_some(index as i32))
        .collect()
}

#[cfg(test)]
mod value_selection_tests {
    use super::filter_library_value_indices;

    #[test]
    fn filters_source_and_status_values_without_reordering_candidates() {
        assert_eq!(filter_library_value_indices(&[9, 4, 9, 2, 4], 4), vec![1, 4]);
        assert_eq!(filter_library_value_indices(&[1, 2, 3], 99), Vec::<i32>::new());
        assert!(filter_library_value_indices(&[], 1).is_empty());
    }
}


/// Returns the original positions of entries whose tag value matches exactly.
pub fn filter_library_string_indices(values: &[String], selected_value: &str) -> Vec<i32> {
    values.iter().enumerate()
        .filter_map(|(index, value)| (value == selected_value).then_some(index as i32))
        .collect()
}

#[cfg(test)]
mod string_selection_tests {
    use super::filter_library_string_indices;

    #[test]
    fn filters_exact_tag_values_and_preserves_original_order() {
        let values = vec!["Action".to_string(), "Drama".to_string(), "Action".to_string(), "Comedy".to_string()];
        assert_eq!(filter_library_string_indices(&values, "Action"), vec![0, 2]);
        assert!(filter_library_string_indices(&values, "action").is_empty());
        assert!(filter_library_string_indices(&[], "Action").is_empty());
    }
}
