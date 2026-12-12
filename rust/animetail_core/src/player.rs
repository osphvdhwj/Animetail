//! Video chapter classification (Opening / Ending / Recap / MixedOp / Other) for embedded MKV/MP4 chapters.

/// Maps an embedded video chapter title to a `ChapterType` ordinal:
/// - `1`: Opening (`OP`, `Opening`, `Intro`, etc.)
/// - `2`: Ending (`ED`, `Ending`, `Outro`, `Credits`, etc.)
/// - `3`: Recap (`Recap`, `Previously`, `Summary`)
/// - `4`: MixedOp (`Mixed OP`, `Mixed Opening`)
/// - `0`: Other
pub fn classify_chapter_type(title: &str) -> i32 {
    let lower = title.trim().to_ascii_lowercase();
    if lower.is_empty() {
        return 0;
    }

    if lower.contains("mixed op")
        || lower.contains("mixed-op")
        || lower.contains("mixed opening")
        || lower == "mixedop"
    {
        return 4;
    }

    if has_word_or_prefix(&lower, "opening")
        || has_word_or_prefix(&lower, "intro")
        || is_numbered_short_tag(&lower, "op")
        || lower.contains("opening theme")
    {
        return 1;
    }

    if has_word_or_prefix(&lower, "ending")
        || has_word_or_prefix(&lower, "outro")
        || has_word_or_prefix(&lower, "credits")
        || is_numbered_short_tag(&lower, "ed")
        || lower.contains("ending theme")
    {
        return 2;
    }

    if has_word_or_prefix(&lower, "recap")
        || lower.contains("previously on")
        || has_word_or_prefix(&lower, "summary")
    {
        return 3;
    }

    0
}

/// Batch-classifies embedded chapter titles in one JNI call.
pub fn batch_classify_chapter_types(titles: &[String]) -> Vec<i32> {
    titles.iter().map(|t| classify_chapter_type(t)).collect()
}

/// Selects the preferred audio/subtitle track index given `track_names`, `track_langs`,
/// `pref_lang_specs` (each `"iso3|iso2|english|local"`), `whitelist`, and `blacklist`.
/// Returns `-1` when no track matches any preferred language.
pub fn pick_preferred_track_index(
    track_names: &[String],
    track_langs: &[String],
    pref_lang_specs: &[String],
    whitelist: &[String],
    blacklist: &[String],
) -> i32 {
    if track_names.is_empty() || pref_lang_specs.is_empty() {
        return -1;
    }

    let names_lower: Vec<String> = track_names.iter().map(|s| s.to_lowercase()).collect();
    let langs_lower: Vec<String> = track_langs.iter().map(|s| s.to_lowercase()).collect();
    let black_lower: Vec<String> = blacklist
        .iter()
        .map(|s| s.trim().to_lowercase())
        .filter(|s| !s.is_empty())
        .collect();
    let white_lower: Vec<String> = whitelist
        .iter()
        .map(|s| s.trim().to_lowercase())
        .filter(|s| !s.is_empty())
        .collect();

    let chosen_spec = pref_lang_specs.iter().find(|spec| {
        (0..track_names.len()).any(|i| track_matches_lang(&names_lower[i], langs_lower.get(i).map(|s| s.as_str()).unwrap_or(""), spec))
    });

    let Some(spec) = chosen_spec else {
        return -1;
    };

    let matching: Vec<usize> = (0..track_names.len())
        .filter(|&i| {
            let name = &names_lower[i];
            let lang = langs_lower.get(i).map(|s| s.as_str()).unwrap_or("");
            !black_lower.iter().any(|b| name.contains(b.as_str()))
                && track_matches_lang(name, lang, spec)
        })
        .collect();

    if matching.is_empty() {
        return -1;
    }

    if let Some(&idx) = matching.iter().find(|&&i| {
        let name = &names_lower[i];
        white_lower.iter().any(|w| name.contains(w.as_str()))
    }) {
        return idx as i32;
    }

    matching[0] as i32
}

/// Output segment of `merge_timeline_chapters`.
#[derive(Clone, Debug, PartialEq)]
pub struct MergedChapter {
    pub index: i32,
    pub start: f32,
    pub chapter_type: i32,
    pub name: String,
}

/// Merges embedded player chapters with external/AniSkip timestamps, adding boundary segments
/// and removing adjacent empty placeholders (matching `ChapterUtils.mergeChapters`).
#[allow(clippy::too_many_arguments)]
pub fn merge_timeline_chapters(
    player_names: &[String],
    player_starts: &[f32],
    player_types: &[i32],
    player_indices: &[i32],
    stamp_names: &[String],
    stamp_starts: &[f64],
    stamp_ends: &[f64],
    stamp_types: &[i32],
    duration_sec: i32,
) -> Vec<MergedChapter> {
    let mut stamps: Vec<(&str, f64, f64, i32)> = (0..stamp_starts.len())
        .filter_map(|i| {
            let start = stamp_starts[i];
            let raw_end = stamp_ends.get(i).copied().unwrap_or(start);
            if !start.is_finite() || !raw_end.is_finite() || start < 0.0 || raw_end <= start {
                return None;
            }
            let end = if duration_sec > 0 {
                raw_end.min(duration_sec as f64)
            } else {
                raw_end
            };
            (end > start).then(|| (
                stamp_names.get(i).map(|s| s.as_str()).unwrap_or(""),
                start,
                end,
                stamp_types.get(i).copied().unwrap_or(0),
            ))
        })
        .collect();
    stamps.sort_by(|a, b| a.1.total_cmp(&b.1));

    let mut ext_chapters: Vec<MergedChapter> = Vec::with_capacity(stamps.len() * 2);
    for (i, &(name, start, end, ctype)) in stamps.iter().enumerate() {
        let start_time = if i == 0 && start < 1.0 { 0.0 } else { start };
        ext_chapters.push(MergedChapter {
            index: -2,
            start: start_time as f32,
            chapter_type: ctype,
            name: name.to_string(),
        });
        let next_start = stamps.get(i + 1).map(|s| s.1);
        let dur_val = if duration_sec >= 0 { duration_sec as f64 } else { -2.0 };
        let is_not_last = (end - dur_val).abs() > 1.0;
        let is_not_adjacent = next_start.map(|ns| (end - ns).abs() > 1.0).unwrap_or(true);
        if is_not_last && is_not_adjacent {
            ext_chapters.push(MergedChapter {
                index: -1,
                start: end as f32,
                chapter_type: 0,
                name: String::new(),
            });
        }
    }

    let mut player_chapters: Vec<MergedChapter> = (0..player_starts.len())
        .filter(|&i| {
            let pstart = player_starts[i];
            pstart.is_finite()
                && pstart >= 0.0
                && (duration_sec <= 0 || pstart <= duration_sec as f32)
                && !ext_chapters
                    .iter()
                    .any(|c| (c.start - pstart).abs() < 1.0 && c.index == -2)
        })
        .map(|i| MergedChapter {
            index: player_indices.get(i).copied().unwrap_or(0),
            start: player_starts[i],
            chapter_type: player_types.get(i).copied().unwrap_or(0),
            name: player_names.get(i).cloned().unwrap_or_default(),
        })
        .collect();
    player_chapters.sort_by(|a, b| a.start.total_cmp(&b.start));
    if let Some(first) = player_chapters.first_mut() {
        if first.start < 1.0 {
            first.start = 0.0;
        }
    }

    let filtered_ext: Vec<MergedChapter> = ext_chapters
        .into_iter()
        .filter(|c| {
            !player_chapters
                .iter()
                .any(|p| (c.start - p.start).abs() < 1.0 && c.index != -2)
        })
        .collect();

    let mut combined: Vec<MergedChapter> = Vec::with_capacity(player_chapters.len() + filtered_ext.len() + 1);
    let has_any = !player_chapters.is_empty() || !filtered_ext.is_empty();
    let has_zero = player_chapters.iter().any(|c| c.start == 0.0)
        || filtered_ext.iter().any(|c| c.start == 0.0);
    if has_any && !has_zero {
        combined.push(MergedChapter {
            index: -1,
            start: 0.0,
            chapter_type: 0,
            name: String::new(),
        });
    }
    combined.extend(player_chapters);
    combined.extend(filtered_ext);
    combined.sort_by(|a, b| a.start.total_cmp(&b.start));

    let mut deduped: Vec<MergedChapter> = Vec::with_capacity(combined.len());
    for seg in combined {
        if let Some(prev) = deduped.last() {
            if seg.name.is_empty() && prev.name.is_empty() {
                continue;
            }
        }
        deduped.push(seg);
    }
    deduped
}

/// Evaluates one playback position update across active chapter detection, Netflix/auto-skip
/// countdown state machine, watched threshold, and download-ahead trigger.
///
/// Returns `[active_idx, skip_ui_mode, next_waiting_time, seek_target_sec, should_mark_watched, should_download_ahead]`:
/// - `skip_ui_mode`: `0` = none/clear, `1` = show skip button, `2` = show don't-skip + toast, `3` = show don't-skip, `4` = auto-skip seek
#[allow(clippy::too_many_arguments)]
pub fn evaluate_playback_tick(
    position_sec: f32,
    duration_sec: f32,
    chapter_starts: &[f32],
    chapter_types: &[i32],
    intro_skip_enabled: bool,
    auto_skip: bool,
    netflix_style: bool,
    waiting_skip_intro: i32,
    default_waiting_time: i32,
    watched_progress_threshold: f32,
) -> [i32; 6] {
    let mut active_idx: i32 = -1;
    let mut best_start = f32::NEG_INFINITY;
    for (idx, &start) in chapter_starts.iter().enumerate() {
        if start <= position_sec && start >= best_start {
            best_start = start;
            active_idx = idx as i32;
        }
    }

    let mut skip_ui_mode = 0;
    let mut next_waiting = waiting_skip_intro;
    let mut seek_target_sec = -1;

    if intro_skip_enabled && active_idx >= 0 {
        let idx = active_idx as usize;
        let ctype = chapter_types.get(idx).copied().unwrap_or(0);
        if ctype == 0 {
            skip_ui_mode = 0;
            next_waiting = default_waiting_time;
        } else {
            let next_pos = chapter_starts.get(idx + 1).copied().unwrap_or(position_sec);
            if netflix_style {
                if waiting_skip_intro > 0 {
                    skip_ui_mode = if waiting_skip_intro == default_waiting_time { 2 } else { 3 };
                } else if waiting_skip_intro == 0 {
                    skip_ui_mode = 4;
                    seek_target_sec = next_pos as i32;
                } else {
                    skip_ui_mode = 1;
                }
                next_waiting = waiting_skip_intro.saturating_sub(1);
            } else if auto_skip {
                skip_ui_mode = 4;
                seek_target_sec = next_pos as i32;
            } else {
                skip_ui_mode = 1;
            }
        }
    }

    let should_mark_watched = if duration_sec > 0.0 && position_sec >= duration_sec * watched_progress_threshold {
        1
    } else {
        0
    };
    let should_download_ahead = if duration_sec > 0.0 && (position_sec / duration_sec) > 0.35 {
        1
    } else {
        0
    };

    [
        active_idx,
        skip_ui_mode,
        next_waiting,
        seek_target_sec,
        should_mark_watched,
        should_download_ahead,
    ]
}

fn track_matches_lang(name_lower: &str, lang_lower: &str, spec: &str) -> bool {
    let mut parts = spec.split('|');
    let iso3 = parts.next().unwrap_or("").trim();
    let iso2 = parts.next().unwrap_or("").trim();
    let english = parts.next().unwrap_or("").trim();
    let local = parts.next().unwrap_or("").trim();

    if !local.is_empty() && name_lower.contains(local) {
        return true;
    }
    if !english.is_empty() && name_lower.contains(english) {
        return true;
    }
    if !lang_lower.is_empty() {
        for tok in lang_lower.split(|c: char| !c.is_alphanumeric()) {
            if (!iso3.is_empty() && tok == iso3) || (!iso2.is_empty() && tok == iso2) {
                return true;
            }
        }
    }
    false
}

fn has_word_or_prefix(s: &str, keyword: &str) -> bool {
    s.split(|c: char| !c.is_ascii_alphanumeric())
        .any(|tok| tok == keyword)
}

fn is_numbered_short_tag(s: &str, tag: &str) -> bool {
    s.split(|c: char| !c.is_ascii_alphanumeric())
        .any(|tok| {
            if tok == tag {
                return true;
            }
            if let Some(rest) = tok.strip_prefix(tag) {
                return !rest.is_empty() && rest.bytes().all(|b| b.is_ascii_digit());
            }
            false
        })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn merge_timeline_chapters_discards_invalid_and_out_of_range_timestamps() {
        let merged = merge_timeline_chapters(
            &["Invalid NaN".into(), "Valid".into(), "Negative".into(), "Beyond duration".into()],
            &[f32::NAN, 12.0, -1.0, 200.0],
            &[0, 0, 0, 0],
            &[0, 1, 2, 3],
            &["Valid stamp".into(), "NaN stamp".into(), "Reverse stamp".into()],
            &[2.0, f64::NAN, 40.0],
            &[10.0, 50.0, 30.0],
            &[1, 1, 1],
            100,
        );

        assert!(merged.iter().all(|chapter| chapter.start.is_finite()));
        assert!(merged.iter().all(|chapter| chapter.start >= 0.0));
        assert!(merged.iter().any(|chapter| chapter.name == "Valid"));
        assert!(merged.iter().any(|chapter| chapter.name == "Valid stamp"));
        assert!(!merged.iter().any(|chapter| chapter.name == "Invalid NaN"));
        assert!(!merged.iter().any(|chapter| chapter.name == "Beyond duration"));
        assert!(!merged.iter().any(|chapter| chapter.name == "NaN stamp"));
        assert!(!merged.iter().any(|chapter| chapter.name == "Reverse stamp"));
    }

    #[test]
    fn classifies_embedded_chapter_titles() {
        assert_eq!(classify_chapter_type("Opening"), 1);
        assert_eq!(classify_chapter_type("OP 1"), 1);
        assert_eq!(classify_chapter_type("Intro"), 1);
        assert_eq!(classify_chapter_type("ED2"), 2);
        assert_eq!(classify_chapter_type("Ending Credits"), 2);
        assert_eq!(classify_chapter_type("Outro"), 2);
        assert_eq!(classify_chapter_type("Episode Recap"), 3);
        assert_eq!(classify_chapter_type("Mixed OP"), 4);
        assert_eq!(classify_chapter_type("Part A: Into the Dungeon"), 0);
        assert_eq!(classify_chapter_type("Episode 1"), 0);
    }

    #[test]
    fn picks_preferred_track_with_whitelist_and_blacklist() {
        let names = vec![
            "English [Signs & Songs]".to_string(),
            "English [Full Subtitles]".to_string(),
            "Japanese".to_string(),
        ];
        let langs = vec!["eng".to_string(), "eng".to_string(), "jpn".to_string()];
        let prefs = vec!["eng|en|english|english".to_string()];
        let white = vec!["full".to_string()];
        let black = vec!["signs".to_string()];

        assert_eq!(
            pick_preferred_track_index(&names, &langs, &prefs, &white, &black),
            1
        );
    }

    #[test]
    fn merges_timeline_chapters_and_evaluates_playback_tick() {
        let merged = merge_timeline_chapters(
            &["Part A".to_string()],
            &[120.0],
            &[0],
            &[0],
            &["Opening".to_string()],
            &[10.0],
            &[100.0],
            &[1],
            1420,
        );
        // Should insert placeholder at 0.0, Opening (-2) at 10.0, gap (-1) at 100.0, Part A at 120.0
        assert_eq!(merged.len(), 4);
        assert_eq!((merged[0].start, merged[0].index), (0.0, -1));
        assert_eq!((merged[1].start, merged[1].chapter_type, merged[1].index), (10.0, 1, -2));
        assert_eq!((merged[2].start, merged[2].index), (100.0, -1));
        assert_eq!(merged[3].name, "Part A");

        let starts = vec![0.0, 10.0, 100.0];
        let types = vec![0, 1, 0];
        // At 15s during Opening with netflix_style countdown starting at 5
        let tick1 = evaluate_playback_tick(15.0, 1420.0, &starts, &types, true, false, true, 5, 5, 0.85);
        assert_eq!(tick1, [1, 2, 4, -1, 0, 0]);

        // Countdown reaches 0 -> auto skip to 100s
        let tick2 = evaluate_playback_tick(20.0, 1420.0, &starts, &types, true, false, true, 0, 5, 0.85);
        assert_eq!(tick2, [1, 4, -1, 100, 0, 0]);

        // The negative sentinel may already be i32::MIN; decrementing it must not overflow.
        let min_wait = evaluate_playback_tick(
            15.0, 1420.0, &starts, &types, true, false, true, i32::MIN, 5, 0.85,
        );
        assert_eq!(min_wait[2], i32::MIN);

        // At 1250s -> watched & download ahead
        let tick3 = evaluate_playback_tick(1250.0, 1420.0, &starts, &types, true, false, true, 5, 5, 0.85);
        assert_eq!(tick3, [2, 0, 5, -1, 1, 1]);
    }
}
