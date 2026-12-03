use std::collections::{HashMap, HashSet};
use std::sync::atomic::{AtomicI64, Ordering};
use std::sync::{Mutex, OnceLock};

#[derive(Debug, Clone)]
pub struct PlayerSessionState {
    pub episode_id: i64,
    pub position_sec: f32,
    pub duration_sec: f32,
    pub paused: bool,
    pub ab_point_a: Option<f64>,
    pub ab_point_b: Option<f64>,
    pub sleep_timer_remaining: i32,
    pub double_tap_seek_accum: i32,
    pub is_seeking_forwards: bool,
}

impl Default for PlayerSessionState {
    fn default() -> Self {
        Self {
            episode_id: -1,
            position_sec: 0.0,
            duration_sec: 0.0,
            paused: true,
            ab_point_a: None,
            ab_point_b: None,
            sleep_timer_remaining: 0,
            double_tap_seek_accum: 0,
            is_seeking_forwards: true,
        }
    }
}

static NEXT_SESSION_ID: AtomicI64 = AtomicI64::new(1);

fn session_registry() -> &'static Mutex<HashMap<i64, PlayerSessionState>> {
    static REGISTRY: OnceLock<Mutex<HashMap<i64, PlayerSessionState>>> = OnceLock::new();
    REGISTRY.get_or_init(|| Mutex::new(HashMap::new()))
}

/// Recovers the registry after a poisoned lock. Session operations only mutate plain data and
/// never call application code while holding the lock, so retaining the registry is safe.
fn lock_session_registry() -> std::sync::MutexGuard<'static, HashMap<i64, PlayerSessionState>> {
    session_registry()
        .lock()
        .unwrap_or_else(|poisoned| poisoned.into_inner())
}

/// Creates a session and returns a positive, unique ID, or `-1` if the ID space is exhausted.
pub fn create_session(episode_id: i64) -> i64 {
    let id = match NEXT_SESSION_ID.fetch_update(
        Ordering::Relaxed,
        Ordering::Relaxed,
        |current| current.checked_add(1),
    ) {
        Ok(id) if id > 0 => id,
        _ => return -1,
    };
    let state = PlayerSessionState {
        episode_id,
        ..PlayerSessionState::default()
    };
    lock_session_registry().insert(id, state);
    id
}

pub fn destroy_session(session_id: i64) -> bool {
    lock_session_registry().remove(&session_id).is_some()
}

pub fn session_step_sleep_timer(session_id: i64, set_seconds: i32) -> i32 {
    let mut map = lock_session_registry();
    let Some(s) = map.get_mut(&session_id) else {
        return -1;
    };
    if set_seconds >= 0 {
        s.sleep_timer_remaining = set_seconds;
    } else if s.sleep_timer_remaining > 0 {
        s.sleep_timer_remaining -= 1;
    }
    s.sleep_timer_remaining
}

/// Evaluates an A-B loop toggle given optional A & B points (`< 0.0` or NaN means unset).
/// Returns `[action, next_a, next_b]`:
/// - `action = 0`: no-op (e.g. `pos <= point_a` when attempting to mark B)
/// - `action = 1`: point A marked (`next_a = current_pos`, `next_b = -1.0`)
/// - `action = 2`: point B marked (`next_a = point_a`, `next_b = current_pos`)
/// - `action = 3`: cleared (`next_a = -1.0`, `next_b = -1.0`)
pub fn evaluate_ab_loop_toggle(point_a: f64, point_b: f64, current_pos: f64) -> [f64; 3] {
    if !current_pos.is_finite() || current_pos < 0.0 {
        return [0.0, point_a, point_b];
    }
    let has_a = point_a.is_finite() && point_a >= 0.0;
    let has_b = point_b.is_finite() && point_b >= 0.0;

    if !has_a {
        [1.0, current_pos, -1.0]
    } else if !has_b {
        if current_pos <= point_a {
            [0.0, point_a, -1.0]
        } else {
            [2.0, point_a, current_pos]
        }
    } else {
        [3.0, -1.0, -1.0]
    }
}

pub fn session_toggle_ab_loop(session_id: i64, current_pos: f64) -> [f64; 3] {
    let mut map = lock_session_registry();
    let Some(s) = map.get_mut(&session_id) else {
        return [0.0, -1.0, -1.0];
    };
    let a = s.ab_point_a.unwrap_or(-1.0);
    let b = s.ab_point_b.unwrap_or(-1.0);
    let res = evaluate_ab_loop_toggle(a, b, current_pos);
    match res[0] as i32 {
        1 => {
            s.ab_point_a = Some(res[1]);
            s.ab_point_b = None;
        }
        2 => {
            s.ab_point_a = Some(res[1]);
            s.ab_point_b = Some(res[2]);
        }
        3 => {
            s.ab_point_a = None;
            s.ab_point_b = None;
        }
        _ => {}
    }
    res
}

pub fn session_clear_ab_loop(session_id: i64) {
    if let Some(s) = lock_session_registry().get_mut(&session_id) {
        s.ab_point_a = None;
        s.ab_point_b = None;
    }
}

/// Parses `mpv.conf` text and extracts top-level option names normalized without leading `--` or `no-`.
/// Ignores comments, blank lines, and options scoped inside non-default `[profile]` blocks.
pub fn parse_mpv_conf_option_names(conf: &str) -> Vec<String> {
    let mut seen = HashSet::new();
    let mut out = Vec::new();
    let mut in_default_section = true;

    for raw_line in conf.lines() {
        let line = raw_line.trim();
        if line.is_empty() || line.starts_with('#') {
            continue;
        }
        if line.starts_with('[') && line.ends_with(']') && line.len() >= 2 {
            let section = line[1..line.len() - 1].trim();
            in_default_section = section.eq_ignore_ascii_case("default");
            continue;
        }
        if !in_default_section {
            continue;
        }
        let rest = line.strip_prefix("--").unwrap_or(line);
        let bytes = rest.as_bytes();
        let mut len = 0usize;
        while len < bytes.len() {
            let b = bytes[len];
            if b.is_ascii_alphanumeric() || b == b'_' || b == b'-' {
                len += 1;
            } else {
                break;
            }
        }
        if len == 0 {
            continue;
        }
        let valid_boundary =
            len == bytes.len() || bytes[len] == b'=' || bytes[len].is_ascii_whitespace();
        if !valid_boundary {
            continue;
        }
        let token = &rest[..len];
        let normalized = token.strip_prefix("no-").unwrap_or(token).to_string();
        if seen.insert(normalized.clone()) {
            out.push(normalized);
        }
    }
    out
}

/// Computes effective video aspect ratio accounting for rotation (`rotate_deg`).
pub fn compute_video_out_aspect(aspect: f64, rotate_deg: i32) -> f64 {
    if !aspect.is_finite() || aspect < 0.001 {
        0.0
    } else if rotate_deg.rem_euclid(180) == 90 {
        1.0 / aspect
    } else {
        aspect
    }
}

/// Computes `(video_aspect_override, panscan)` for `aspect_mode`:
/// - `0`: Fit -> `(-1.0, 0.0)`
/// - `1`: Crop -> `(-1.0, 1.0)`
/// - `2`: Stretch -> `(width / height, 0.0)`
pub fn compute_video_aspect_override(
    aspect_mode: i32,
    width_px: i32,
    height_px: i32,
) -> [f64; 2] {
    match aspect_mode {
        0 => [-1.0, 0.0],
        1 => [-1.0, 1.0],
        2 => {
            let ratio = if width_px > 0 && height_px > 0 {
                width_px as f64 / height_px as f64
            } else {
                -1.0
            };
            [ratio, 0.0]
        }
        _ => [-1.0, 0.0],
    }
}

/// Evaluates horizontal drag seek calculation.
/// Returns `[should_apply (0|1), clamped_target_sec, delta_from_start_sec]`.
pub fn evaluate_horizontal_seek_drag(
    start_pos_sec: i32,
    current_pos_sec: f32,
    duration_sec: f32,
    start_x: f32,
    cur_x: f32,
    drag_amount: f32,
    sens_percent: i32,
) -> [i32; 3] {
    if !current_pos_sec.is_finite()
        || !duration_sec.is_finite()
        || !start_x.is_finite()
        || !cur_x.is_finite()
        || !drag_amount.is_finite()
        || duration_sec <= 0.0
    {
        return [0, start_pos_sec.max(0), 0];
    }
    if (current_pos_sec <= 0.0 && drag_amount < 0.0)
        || (current_pos_sec >= duration_sec && drag_amount > 0.0)
    {
        return [0, start_pos_sec.max(0), 0];
    }

    let sens = 0.15_f32 * (sens_percent as f32 / 100.0);
    let drag_delta = (cur_x - start_x) * sens;
    if !drag_delta.is_finite() {
        return [0, start_pos_sec.max(0), 0];
    }

    // Keep the original i32 drag-offset semantics, but do the subsequent
    // arithmetic in i64 so extreme start positions cannot overflow.
    let start = i64::from(start_pos_sec);
    let raw_target = start + i64::from(drag_delta as i32);
    let max_sec = duration_sec as i32;
    let clamped_target = raw_target.clamp(0, i64::from(max_sec.max(0))) as i32;
    let delta_min = -start;
    let delta_max = i64::from((duration_sec - start_pos_sec as f32) as i32);
    let delta = raw_target
        .saturating_sub(start)
        .clamp(delta_min.min(delta_max), delta_max.max(delta_min))
        .clamp(i64::from(i32::MIN), i64::from(i32::MAX)) as i32;
    [1, clamped_target, delta]
}

/// Computes discrete speed index during long-press horizontal slide.
pub fn evaluate_hold_speed_drag(
    start_speed_idx: i32,
    start_x: f32,
    cur_x: f32,
    speeds_len: i32,
) -> i32 {
    if speeds_len <= 0 {
        return 0;
    }
    if !start_x.is_finite() || !cur_x.is_finite() {
        return start_speed_idx.clamp(0, speeds_len - 1);
    }
    let shift = ((cur_x - start_x) / 100.0) as i32;
    start_speed_idx
        .saturating_add(shift)
        .clamp(0, speeds_len - 1)
}

/// Evaluates vertical gesture drag for brightness, system volume, or MPV boost volume.
/// Returns `[mode, value, init_start_y (0|1), init_mpv_start_y (0|1)]`:
/// - `mode = 0`: brightness float in `[-0.75, 1.0]`
/// - `mode = 1`: system volume integer (as f32) in `[0, max_vol]`
/// - `mode = 2`: MPV volume integer (as f32) in `[100, 100 + boost_cap]`
#[allow(clippy::too_many_arguments)]
pub fn evaluate_vertical_drag(
    is_brightness: bool,
    orig_brightness: f32,
    orig_vol: i32,
    orig_mpv_vol: i32,
    cur_vol: i32,
    cur_mpv_vol: i32,
    max_vol: i32,
    boost_cap: i32,
    start_y: f32,
    mpv_start_y: f32,
    cur_y: f32,
    delta_y: f32,
    sens_percent: i32,
) -> [f32; 4] {
    if !start_y.is_finite()
        || !mpv_start_y.is_finite()
        || !cur_y.is_finite()
        || !delta_y.is_finite()
    {
        if is_brightness {
            let current = if orig_brightness.is_finite() {
                orig_brightness.clamp(-0.75, 1.0)
            } else {
                0.0
            };
            return [0.0, current, 0.0, 0.0];
        }
        return [1.0, orig_vol.clamp(0, max_vol.max(0)) as f32, 0.0, 0.0];
    }

    let vert_sens = sens_percent as f64 / 100.0;
    if is_brightness {
        let base = if orig_brightness.is_finite() {
            orig_brightness as f64
        } else {
            0.0
        };
        let effective_start_y = if start_y == 0.0 { cur_y } else { start_y };
        let change = (effective_start_y as f64 - cur_y as f64) * 0.001 * vert_sens;
        let next_b = (base + change).clamp(-0.75, 1.0) as f32;
        let init_flag = if start_y == 0.0 { 1.0 } else { 0.0 };
        return [0.0, next_b, init_flag, 0.0];
    }

    let mpv_offset = i64::from(cur_mpv_vol) - 100;
    let is_inc_boost = boost_cap > 0
        && cur_vol == max_vol
        && mpv_offset < i64::from(boost_cap)
        && delta_y < 0.0;
    let is_dec_boost = boost_cap > 0
        && cur_vol == max_vol
        && (1..=i64::from(boost_cap)).contains(&mpv_offset)
        && delta_y > 0.0;

    if is_inc_boost || is_dec_boost {
        let effective_mpv_y = if mpv_start_y == 0.0 { cur_y } else { mpv_start_y };
        let change = ((effective_mpv_y as f64 - cur_y as f64)
            * 0.001
            * f64::from(boost_cap)
            * vert_sens) as i32;
        let raw = orig_mpv_vol.saturating_add(change);
        let max_mpv = 100_i32.saturating_add(boost_cap);
        let next_mpv = raw.clamp(100, max_mpv) as f32;
        let init_flag = if mpv_start_y == 0.0 { 1.0 } else { 0.0 };
        [2.0, next_mpv, 0.0, init_flag]
    } else {
        let effective_start_y = if start_y == 0.0 { cur_y } else { start_y };
        let change = ((effective_start_y as f64 - cur_y as f64)
            * 0.001
            * f64::from(max_vol.max(1))
            * vert_sens) as i32;
        let raw = orig_vol.saturating_add(change);
        let next_vol = raw.clamp(0, max_vol.max(0)) as f32;
        let init_flag = if start_y == 0.0 { 1.0 } else { 0.0 };
        [1.0, next_vol, init_flag, 0.0]
    }
}

/// Computes clamped log2 zoom factor for MPV `video-zoom` pinch-to-zoom gestures.
pub fn compute_pinch_zoom_log2(current_zoom_log2: f64, zoom_factor: f32) -> f64 {
    if !current_zoom_log2.is_finite() || !zoom_factor.is_finite() || zoom_factor <= 0.0 {
        return 0.0;
    }
    let current_scale = 2.0_f64.powf(current_zoom_log2);
    let next_scale = (current_scale * zoom_factor as f64).clamp(0.25, 4.0);
    next_scale.log2()
}

/// Evaluates double-tap or Lua seek accumulation.
/// Returns `[next_accum, is_forward (0|1), effective_seek_value]`.
pub fn evaluate_seek_accumulation(
    pos_sec: f32,
    duration_sec: f32,
    current_accum: i32,
    value: i32,
    is_absolute: bool,
) -> [i32; 3] {
    let safe_position = if pos_sec.is_finite() { pos_sec } else { 0.0 };
    let safe_duration = if duration_sec.is_finite() {
        duration_sec.max(0.0)
    } else {
        0.0
    };

    if is_absolute {
        let target = value.clamp(0, safe_duration as i32);
        let is_forward = if target > 0 { 1 } else { 0 };
        let next_accum = target.saturating_sub(safe_position as i32);
        [next_accum, is_forward, target]
    } else {
        let is_forward = if value > 0 { 1 } else { 0 };
        let next_position = safe_position + value as f32;
        let next_accum = if (value < 0 && current_accum < 0) || (next_position > safe_duration) {
            0
        } else {
            current_accum.saturating_add(value)
        };
        [next_accum, is_forward, value]
    }
}

/// Binary searches sorted `times_ms` and returns the last tile index whose `time_ms <= target_ms`.
pub fn find_thumbnail_tile_index(sorted_times_ms: &[i64], target_ms: i64) -> i32 {
    if sorted_times_ms.is_empty() {
        return -1;
    }
    let idx = sorted_times_ms.partition_point(|&t| t <= target_ms);
    if idx == 0 {
        -1
    } else {
        (idx - 1) as i32
    }
}

/// Selects the best hoster/video pair from candidate videos across ready hosters.
/// `states`: `0=QUEUE, 1=LOAD_VIDEO, 2=READY, 3=ERROR`.
/// Returns `[best_hoster_idx, best_video_idx]` or `[-1, -1]`.
pub fn select_best_hoster_video(
    hoster_indices: &[i32],
    video_indices: &[i32],
    preferred: &[i32],
    has_url: &[i32],
    states: &[i32],
) -> [i32; 2] {
    let n = hoster_indices
        .len()
        .min(video_indices.len())
        .min(preferred.len())
        .min(has_url.len())
        .min(states.len());

    // First pass: first preferred video that is READY (2) or QUEUE (0)
    for i in 0..n {
        if preferred[i] != 0 && (states[i] == 0 || states[i] == 2) {
            return [hoster_indices[i], video_indices[i]];
        }
    }
    // Second pass: first video with non-empty URL that is READY (2) or QUEUE (0)
    for i in 0..n {
        if has_url[i] != 0 && (states[i] == 0 || states[i] == 2) {
            return [hoster_indices[i], video_indices[i]];
        }
    }
    [-1, -1]
}

/// Filters episode playlist using 4 normalized tri-state filters:
/// `mode = 0` (all), `mode = 1` (must have bit set), `mode = 2` (must NOT have bit set).
/// `flags_bitmask`: bit0=seen, bit1=downloaded, bit2=bookmarked, bit3=fillermarked.
/// Always keeps `selected_episode_id` even if excluded by filters.
pub fn filter_playlist_indices(
    episode_ids: &[i64],
    flags_bitmask: &[i32],
    selected_episode_id: i64,
    unseen_mode: i32,
    downloaded_mode: i32,
    bookmarked_mode: i32,
    fillermarked_mode: i32,
) -> Vec<i32> {
    let n = episode_ids.len().min(flags_bitmask.len());
    let mut kept = Vec::with_capacity(n);
    let mut has_selected = false;
    let mut selected_idx = None;

    let check_mode = |bit_set: bool, mode: i32| -> bool {
        match mode {
            1 => bit_set,
            2 => !bit_set,
            _ => true,
        }
    };

    for i in 0..n {
        if episode_ids[i] == selected_episode_id {
            selected_idx = Some(i as i32);
        }
        let f = flags_bitmask[i];
        let keep = check_mode((f & 1) != 0, unseen_mode)
            && check_mode((f & 2) != 0, downloaded_mode)
            && check_mode((f & 4) != 0, bookmarked_mode)
            && check_mode((f & 8) != 0, fillermarked_mode);

        if keep {
            if episode_ids[i] == selected_episode_id {
                has_selected = true;
            }
            kept.push(i as i32);
        }
    }

    if !has_selected {
        if let Some(idx) = selected_idx {
            kept.push(idx);
        }
    }
    kept
}

/// Computes episode completion side-effect decisions.
/// Returns `[should_update_track (0|1), delete_target_idx (-1 if none), should_mark_duplicates (0|1), can_download_ahead (0|1)]`.
#[allow(clippy::too_many_arguments)]
pub fn evaluate_post_complete_decisions(
    current_ep_idx: i32,
    playlist_len: i32,
    remove_after_seen_slots: i32,
    download_ahead_amount: i32,
    incognito: bool,
    has_trackers: bool,
    auto_update_track: bool,
    mark_dup_enabled: bool,
    is_network_stream: bool,
) -> [i32; 4] {
    if is_network_stream || current_ep_idx < 0 || current_ep_idx >= playlist_len {
        return [0, -1, 0, 0];
    }
    let should_track = (!incognito && has_trackers && auto_update_track) as i32;
    let delete_target = if remove_after_seen_slots != -1 && remove_after_seen_slots >= 0 {
        let idx = current_ep_idx - remove_after_seen_slots;
        if idx >= 0 && idx < playlist_len {
            idx
        } else {
            -1
        }
    } else {
        -1
    };
    let should_dup = mark_dup_enabled as i32;
    let can_dl_ahead = (download_ahead_amount > 0 && current_ep_idx + 1 < playlist_len) as i32;
    [should_track, delete_target, should_dup, can_dl_ahead]
}

/// Resolves effective intro skip length for an anime.
pub fn compute_skip_intro_length(default_len: i32, anime_len: i32, disable_skip: bool) -> i32 {
    if disable_skip {
        0
    } else if anime_len <= 0 {
        default_len.max(0)
    } else {
        anime_len
    }
}

/// Lua `user-data/aniyomi/*` command opcodes:
/// - `0`: No-op / unrecognized
/// - `1`: show_text (arg0 = text)
/// - `2`: toggle_ui (arg0 = "show" | "toggle" | "hide")
/// - `3`: show_panel (arg0 = panel key)
/// - `4`: set_button_title (arg0 = title)
/// - `5`: reset_button_title
/// - `6`: switch_episode (arg0 = "n" | "p")
/// - `7`: launch_int_picker (args = title, name_format, start, stop, step, property)
/// - `8`: pause (arg0 = "pause" | "unpause" | "pauseunpause")
/// - `9`: seek_to_with_text (arg0 = int str, arg1 = text)
/// - `10`: seek_by_with_text (arg0 = int str, arg1 = text)
/// - `11`: seek_by (arg0 = int str)
/// - `12`: seek_to (arg0 = int str)
/// - `13`: toggle_button (arg0 = "show" | "hide" | "toggle")
/// - `14`: software_keyboard (arg0 = "show" | "hide" | "toggle")
pub fn parse_lua_invocation(property: &str, value: &str) -> (i32, Vec<String>) {
    let without_leading_quote = value.strip_prefix('"').unwrap_or(value);
    let trimmed = without_leading_quote
        .strip_suffix('"')
        .unwrap_or(without_leading_quote);
    if trimmed.is_empty() {
        return (0, Vec::new());
    }
    let key = property.rsplit('/').next().unwrap_or(property);
    match key {
        "show_text" => (1, vec![trimmed.to_string()]),
        "toggle_ui" => (2, vec![trimmed.to_string()]),
        "show_panel" => (3, vec![trimmed.to_string()]),
        "set_button_title" => (4, vec![trimmed.to_string()]),
        "reset_button_title" => (5, Vec::new()),
        "switch_episode" => (6, vec![trimmed.to_string()]),
        "launch_int_picker" => {
            let parts: Vec<String> = trimmed.split('|').map(|s| s.to_string()).collect();
            if parts.len() == 6
                && parts[2].parse::<i32>().is_ok()
                && parts[3].parse::<i32>().is_ok()
                && parts[4].parse::<i32>().is_ok()
            {
                (7, parts)
            } else {
                (0, Vec::new())
            }
        }
        "pause" => (8, vec![trimmed.to_string()]),
        "seek_to_with_text" => {
            if let Some((num, text)) = trimmed.split_once('|') {
                if num.trim().parse::<i32>().is_ok() {
                    return (9, vec![num.trim().to_string(), text.to_string()]);
                }
            }
            (0, Vec::new())
        }
        "seek_by_with_text" => {
            if let Some((num, text)) = trimmed.split_once('|') {
                if num.trim().parse::<i32>().is_ok() {
                    return (10, vec![num.trim().to_string(), text.to_string()]);
                }
            }
            (0, Vec::new())
        }
        "seek_by" => {
            if trimmed.trim().parse::<i32>().is_ok() {
                (11, vec![trimmed.trim().to_string()])
            } else {
                (0, Vec::new())
            }
        }
        "seek_to" => {
            if trimmed.trim().parse::<i32>().is_ok() {
                (12, vec![trimmed.trim().to_string()])
            } else {
                (0, Vec::new())
            }
        }
        "toggle_button" => (13, vec![trimmed.to_string()]),
        "software_keyboard" => (14, vec![trimmed.to_string()]),
        "show_seek_text" => (15, vec![trimmed.to_string()]),
        _ => (0, Vec::new()),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_ab_loop_cycle_and_guard() {
        assert_eq!(evaluate_ab_loop_toggle(-1.0, -1.0, 12.5), [1.0, 12.5, -1.0]);
        assert_eq!(evaluate_ab_loop_toggle(12.5, -1.0, 10.0), [0.0, 12.5, -1.0]);
        assert_eq!(evaluate_ab_loop_toggle(12.5, -1.0, 25.0), [2.0, 12.5, 25.0]);
        assert_eq!(evaluate_ab_loop_toggle(12.5, 25.0, 18.0), [3.0, -1.0, -1.0]);
    }

    #[test]
    fn gesture_math_handles_extreme_and_non_finite_inputs() {
        let seek = evaluate_horizontal_seek_drag(
            i32::MIN,
            1.0,
            10.0,
            0.0,
            f32::MAX,
            1.0,
            100,
        );
        assert_eq!(seek[0], 1);
        assert_eq!(seek[1], 0);
        assert!(evaluate_horizontal_seek_drag(
            10,
            1.0,
            10.0,
            f32::NAN,
            1.0,
            1.0,
            100,
        )[0] == 0);

        assert_eq!(
            evaluate_hold_speed_drag(i32::MAX, -f32::MAX, f32::MAX, 5),
            4
        );
        assert_eq!(
            evaluate_vertical_drag(
                true, 0.5, 15, 100, 15, 100, 15, 50,
                f32::NAN, 0.0, 400.0, -10.0, 100,
            ),
            [0.0, 0.5, 0.0, 0.0]
        );
        let saturated_boost = evaluate_vertical_drag(
            false, 0.5, 15, i32::MAX, 15, 100, 15, i32::MAX,
            0.0, 0.0, 400.0, -10.0, 100,
        );
        assert_eq!(saturated_boost[0], 2.0);
        assert_eq!(saturated_boost[1], i32::MAX as f32);

        assert_eq!(
            evaluate_seek_accumulation(10.0, 100.0, i32::MAX, 1, false)[0],
            i32::MAX
        );
        assert_eq!(
            evaluate_seek_accumulation(f32::NAN, 100.0, 0, 20, true),
            [20, 1, 20]
        );
    }

    #[test]
    fn non_finite_speed_drag_preserves_the_current_speed() {
        assert_eq!(evaluate_hold_speed_drag(3, f32::NAN, 100.0, 5), 3);
        assert_eq!(evaluate_hold_speed_drag(3, 100.0, f32::INFINITY, 5), 3);
        assert_eq!(evaluate_hold_speed_drag(-3, f32::NAN, 0.0, 5), 0);
        assert_eq!(evaluate_hold_speed_drag(3, 0.0, 100.0, 0), 0);
    }

    #[test]
    fn poisoned_session_registry_is_recovered() {
        let _ = std::thread::spawn(|| {
            let _guard = session_registry().lock().expect("registry should start unpoisoned");
            panic!("intentionally poison the session registry for recovery coverage");
        })
        .join();

        let session_id = create_session(99);
        assert!(session_id > 0);
        assert_eq!(session_step_sleep_timer(session_id, 5), 5);
        assert!(destroy_session(session_id));
    }

    #[test]
    fn test_parse_mpv_conf_options() {
        let conf = "# comment\n--no-hwdec\nprofile=gpu-hq\nsub-pos=95\n--sub-pos=80\n";
        let opts = parse_mpv_conf_option_names(conf);
        assert_eq!(opts, vec!["hwdec", "profile", "sub-pos"]);
    }

    #[test]
    fn test_aspect_and_rotation() {
        let a = compute_video_out_aspect(16.0 / 9.0, 90);
        assert!((a - 9.0 / 16.0).abs() < 1e-6);
        assert_eq!(compute_video_out_aspect(0.0, 0), 0.0);
        assert_eq!(compute_video_aspect_override(2, 1920, 1080), [1920.0 / 1080.0, 0.0]);
    }

    #[test]
    fn test_gestures_and_thumbnails() {
        let seek = evaluate_horizontal_seek_drag(100, 100.0, 300.0, 50.0, 150.0, 5.0, 100);
        assert_eq!(seek, [1, 115, 15]);
        let seek_blocked = evaluate_horizontal_seek_drag(0, 0.0, 300.0, 50.0, 10.0, -5.0, 100);
        assert_eq!(seek_blocked[0], 0);

        let boost = evaluate_vertical_drag(
            false, 0.5, 15, 100, 15, 100, 15, 50, 0.0, 0.0, 400.0, -10.0, 100,
        );
        assert_eq!(boost[0], 2.0);
        assert_eq!(boost[3], 1.0);

        let idx = find_thumbnail_tile_index(&[0, 5000, 10000, 20000], 12500);
        assert_eq!(idx, 2);
        assert_eq!(find_thumbnail_tile_index(&[5000, 10000], 1000), -1);
    }

    #[test]
    fn test_hoster_playlist_lua_and_session() {
        let best = select_best_hoster_video(
            &[0, 0, 1],
            &[0, 1, 0],
            &[0, 1, 0],
            &[1, 1, 1],
            &[0, 3, 2],
        );
        // Video (0,1) is preferred but in ERROR (3); falls back to first valid URL -> (0,0)
        assert_eq!(best, [0, 0]);

        let kept = filter_playlist_indices(&[10, 20, 30], &[1, 0, 1], 20, 1, 0, 0, 0);
        // unseen_mode=1 requires bit0=1 (seen): keeps idx 0 and idx 2, plus selected idx 1
        assert_eq!(kept, vec![0, 2, 1]);

        let (op, args) = parse_lua_invocation("user-data/aniyomi/seek_by_with_text", "\"15|Skip +15s\"");
        assert_eq!(op, 10);
        assert_eq!(args, vec!["15", "Skip +15s"]);
        assert_eq!(parse_lua_invocation("show_text", "\"title\""), (1, vec!["title".into()]));
        assert_eq!(parse_lua_invocation("show_text", "\"title"), (1, vec!["title".into()]));

        let sid = create_session(42);
        assert!(sid > 0);
        assert_eq!(session_step_sleep_timer(sid, 10), 10);
        assert_eq!(session_step_sleep_timer(sid, -1), 9);
        assert_eq!(session_toggle_ab_loop(sid, 5.0)[0], 1.0);
        assert!(destroy_session(sid));
    }
}
