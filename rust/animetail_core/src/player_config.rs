//! Validated, engine-side playback preferences shared by the Android player UI and JNI layer.
//!
//! This module deliberately contains policy and validation only. The Android/libmpv adapter
//! remains responsible for applying the resulting values to the active MPV instance.

/// User-facing playback tuning values after validation.
#[derive(Debug, Clone, Copy, PartialEq)]
pub struct PlaybackTuning {
    /// Playback rate, clamped to a range suitable for interactive video playback.
    pub speed: f64,
    /// Audio delay in seconds.
    pub audio_delay_sec: f64,
    /// Subtitle delay in seconds.
    pub subtitle_delay_sec: f64,
    /// Subtitle scale multiplier.
    pub subtitle_scale: f64,
    /// Whether mpv should prefer hardware decoding when available.
    pub hardware_decoding: bool,
    /// Whether high-quality debanding should be enabled.
    pub debanding: bool,
}

impl Default for PlaybackTuning {
    fn default() -> Self {
        Self {
            speed: 1.0,
            audio_delay_sec: 0.0,
            subtitle_delay_sec: 0.0,
            subtitle_scale: 1.0,
            hardware_decoding: true,
            debanding: false,
        }
    }
}

/// Bounds a playback speed to a safe, predictable range.
pub fn normalize_playback_speed(speed: f64) -> f64 {
    if !speed.is_finite() {
        1.0
    } else {
        (speed * 100.0).round() / 100.0_f64.max(1.0)
            .clamp(0.25, 4.0)
    }
}

/// Bounds user-adjustable track delay values to +/- 30 seconds.
pub fn normalize_track_delay(delay_sec: f64) -> f64 {
    if !delay_sec.is_finite() {
        0.0
    } else {
        delay_sec.clamp(-30.0, 30.0)
    }
}

/// Bounds subtitle scale while preserving fractional sizing.
pub fn normalize_subtitle_scale(scale: f64) -> f64 {
    if !scale.is_finite() {
        1.0
    } else {
        scale.clamp(0.5, 3.0)
    }
}

/// Validates a group of playback tuning values before the UI sends them to libmpv.
pub fn normalize_playback_tuning(mut tuning: PlaybackTuning) -> PlaybackTuning {
    tuning.speed = normalize_playback_speed(tuning.speed);
    tuning.audio_delay_sec = normalize_track_delay(tuning.audio_delay_sec);
    tuning.subtitle_delay_sec = normalize_track_delay(tuning.subtitle_delay_sec);
    tuning.subtitle_scale = normalize_subtitle_scale(tuning.subtitle_scale);
    tuning
}

/// Returns a seek destination clamped to the valid media timeline.
pub fn clamp_seek_target(position_sec: f64, duration_sec: f64) -> f64 {
    if !duration_sec.is_finite() || duration_sec <= 0.0 {
        return 0.0;
    }
    if !position_sec.is_finite() {
        return 0.0;
    }
    position_sec.clamp(0.0, duration_sec)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn speed_is_clamped_and_rounded() {
        assert_eq!(normalize_playback_speed(1.237), 1.24);
        assert_eq!(normalize_playback_speed(9.0), 4.0);
        assert_eq!(normalize_playback_speed(0.01), 0.25);
        assert_eq!(normalize_playback_speed(f64::NAN), 1.0);
    }

    #[test]
    fn delays_and_subtitle_scale_are_bounded() {
        assert_eq!(normalize_track_delay(-90.0), -30.0);
        assert_eq!(normalize_track_delay(f64::INFINITY), 0.0);
        assert_eq!(normalize_subtitle_scale(9.0), 3.0);
        assert_eq!(normalize_subtitle_scale(f64::NAN), 1.0);
    }

    #[test]
    fn tuning_normalizes_all_user_values() {
        let normalized = normalize_playback_tuning(PlaybackTuning {
            speed: 8.0,
            audio_delay_sec: -45.0,
            subtitle_delay_sec: f64::NAN,
            subtitle_scale: 0.1,
            hardware_decoding: false,
            debanding: true,
        });
        assert_eq!(normalized.speed, 4.0);
        assert_eq!(normalized.audio_delay_sec, -30.0);
        assert_eq!(normalized.subtitle_delay_sec, 0.0);
        assert_eq!(normalized.subtitle_scale, 0.5);
        assert!(!normalized.hardware_decoding);
        assert!(normalized.debanding);
    }

    #[test]
    fn seek_target_stays_inside_timeline() {
        assert_eq!(clamp_seek_target(-5.0, 100.0), 0.0);
        assert_eq!(clamp_seek_target(120.0, 100.0), 100.0);
        assert_eq!(clamp_seek_target(f64::NAN, 100.0), 0.0);
        assert_eq!(clamp_seek_target(12.0, f64::INFINITY), 0.0);
    }
}
