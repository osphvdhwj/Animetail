//! Hardened playback math and state primitives.
//!
//! This module centralizes input validation for player gestures. It deliberately
//! contains no Android/libmpv calls so the same rules can be tested on every host.

use std::sync::atomic::{AtomicI64, Ordering};

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct PlaybackPosition {
    pub position_sec: f64,
    pub duration_sec: f64,
}

impl PlaybackPosition {
    pub fn new(position_sec: f64, duration_sec: f64) -> Self {
        let duration = if duration_sec.is_finite() {
            duration_sec.max(0.0)
        } else {
            0.0
        };
        let position = if position_sec.is_finite() {
            position_sec.clamp(0.0, duration)
        } else {
            0.0
        };
        Self { position_sec: position, duration_sec: duration }
    }

    pub fn seek_to(self, target_sec: f64) -> f64 {
        if !target_sec.is_finite() || self.duration_sec <= 0.0 {
            return self.position_sec;
        }
        target_sec.clamp(0.0, self.duration_sec)
    }

    pub fn seek_by(self, delta_sec: f64) -> f64 {
        if !delta_sec.is_finite() {
            return self.position_sec;
        }
        self.seek_to(self.position_sec + delta_sec)
    }
}

/// Returns a normalized sensitivity multiplier. Invalid or negative values
/// become zero; excessive values are capped to prevent gesture jumps.
pub fn normalized_sensitivity(percent: i32) -> f64 {
    (f64::from(percent.clamp(0, 500))) / 100.0
}

/// Calculates a horizontal drag target without lossy float-to-int casts.
/// The legacy sensitivity scale (0.15 seconds per pixel at 100%) is preserved.
pub fn horizontal_seek_target(
    start_position_sec: f64,
    duration_sec: f64,
    start_x: f64,
    current_x: f64,
    sensitivity_percent: i32,
) -> f64 {
    let position = PlaybackPosition::new(start_position_sec, duration_sec);
    if !start_x.is_finite() || !current_x.is_finite() || position.duration_sec <= 0.0 {
        return position.position_sec;
    }
    let delta = (current_x - start_x)
        * 0.15
        * normalized_sensitivity(sensitivity_percent);
    position.seek_by(delta)
}

/// Maps a horizontal long-press drag to a valid speed-list index.
/// Non-finite coordinates leave the selected speed unchanged.
pub fn hold_speed_index(
    start_index: usize,
    start_x: f64,
    current_x: f64,
    speed_count: usize,
) -> Option<usize> {
    if speed_count == 0 {
        return None;
    }
    if !start_x.is_finite() || !current_x.is_finite() {
        return Some(start_index.min(speed_count - 1));
    }
    let steps = ((current_x - start_x) / 100.0).trunc();
    let base = start_index.min(speed_count - 1) as i128;
    let shift = if steps >= i128::MAX as f64 {
        i128::MAX
    } else if steps <= i128::MIN as f64 {
        i128::MIN
    } else {
        steps as i128
    };
    Some(base.saturating_add(shift).clamp(0, (speed_count - 1) as i128) as usize)
}

/// Clamps a player speed to a supported finite range.
pub fn normalize_speed(speed: f64) -> f64 {
    if !speed.is_finite() {
        1.0
    } else {
        (speed * 100.0).round().div_euclid(100.0).clamp(0.25, 4.0)
    }
}

/// Computes a safe zoom value in mpv's log2(video-zoom) representation.
pub fn pinch_zoom_log2(current_zoom_log2: f64, zoom_factor: f64) -> f64 {
    if !current_zoom_log2.is_finite() || !zoom_factor.is_finite() || zoom_factor <= 0.0 {
        return 0.0;
    }
    let current_scale = 2.0_f64.powf(current_zoom_log2);
    let next_scale = (current_scale * zoom_factor).clamp(0.25, 4.0);
    next_scale.log2()
}

/// Produces a bounded next volume value. A zero maximum is a valid muted device.
pub fn volume_after_drag(original: i32, delta: i64, max_volume: i32) -> i32 {
    let max = max_volume.max(0);
    (i64::from(original).saturating_add(delta)).clamp(0, i64::from(max)) as i32
}

/// Monotonic session identifiers that never wrap into a previously issued ID.
/// Returns None only after exhausting the positive i64 identifier space.
static NEXT_PLAYER_SESSION_ID: AtomicI64 = AtomicI64::new(1);

pub fn next_player_session_id() -> Option<i64> {
    NEXT_PLAYER_SESSION_ID
        .fetch_update(Ordering::Relaxed, Ordering::Relaxed, |current| {
            if current > 0 && current < i64::MAX {
                Some(current + 1)
            } else {
                None
            }
        })
        .ok()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn position_rejects_nan_and_clamps_invalid_duration() {
        assert_eq!(PlaybackPosition::new(f64::NAN, 120.0), PlaybackPosition {
            position_sec: 0.0, duration_sec: 120.0
        });
        assert_eq!(PlaybackPosition::new(20.0, f64::INFINITY).duration_sec, 0.0);
        assert_eq!(PlaybackPosition::new(20.0, f64::INFINITY).position_sec, 0.0);
        assert_eq!(PlaybackPosition::new(999.0, 100.0).seek_to(999.0), 100.0);
        assert_eq!(PlaybackPosition::new(10.0, 100.0).seek_by(f64::NAN), 10.0);
    }

    #[test]
    fn horizontal_seek_handles_fractional_and_extreme_drag_values() {
        assert!((horizontal_seek_target(10.0, 100.0, 0.0, 10.0, 100) - 11.5).abs() < 1e-9);
        assert_eq!(horizontal_seek_target(0.0, 100.0, f64::NAN, 10.0, 100), 0.0);
        assert_eq!(horizontal_seek_target(99.0, 100.0, 0.0, f64::MAX, 100), 100.0);
        assert_eq!(normalized_sensitivity(-100), 0.0);
        assert_eq!(normalized_sensitivity(10_000), 5.0);
    }

    #[test]
    fn hold_speed_drag_never_panics_or_returns_out_of_range() {
        assert_eq!(hold_speed_index(2, 0.0, 250.0, 5), Some(4));
        assert_eq!(hold_speed_index(2, 0.0, -500.0, 5), Some(0));
        assert_eq!(hold_speed_index(8, f64::NAN, 10.0, 5), Some(4));
        assert_eq!(hold_speed_index(0, 0.0, 10.0, 0), None);
    }

    #[test]
    fn speed_zoom_and_volume_are_bounded() {
        assert_eq!(normalize_speed(f64::NAN), 1.0);
        assert_eq!(normalize_speed(9.0), 4.0);
        assert_eq!(normalize_speed(0.1), 0.25);
        assert_eq!(normalize_speed(1.236), 1.24);
        assert_eq!(pinch_zoom_log2(0.0, 100.0), 2.0);
        assert_eq!(pinch_zoom_log2(0.0, f64::NAN), 0.0);
        assert_eq!(volume_after_drag(15, i64::MAX, 15), 15);
        assert_eq!(volume_after_drag(0, i64::MIN, 15), 0);
        assert_eq!(volume_after_drag(5, 5, 0), 0);
    }

    #[test]
    fn session_ids_are_positive_and_monotonic() {
        let first = next_player_session_id().unwrap();
        let second = next_player_session_id().unwrap();
        assert!(first > 0);
        assert_eq!(second, first + 1);
    }
}
