/// Evaluates cold-start initialization decisions for `App.onCreate()`.
///
/// Returns `[use_webview_suffix (0|1), install_conscrypt (0|1), log_priority (0=VERBOSE, 1=DEBUG, 2=INFO), should_sync_on_start (0|1)]`.
pub fn evaluate_startup_plan(
    sdk_int: i32,
    package_name: &str,
    process_name: &str,
    is_debug_build: bool,
    verbose_logging: bool,
    sync_enabled: bool,
    sync_on_app_start: bool,
) -> [i32; 4] {
    let use_webview_suffix =
        (sdk_int >= 28 && !process_name.is_empty() && package_name != process_name) as i32;
    let install_conscrypt = (sdk_int < 29) as i32;
    let log_priority = if verbose_logging {
        0 // LogPriority.VERBOSE
    } else if is_debug_build {
        1 // LogPriority.DEBUG
    } else {
        2 // LogPriority.INFO
    };
    let should_sync_on_start = (sync_enabled && sync_on_app_start) as i32;

    [
        use_webview_suffix,
        install_conscrypt,
        log_priority,
        should_sync_on_start,
    ]
}

/// Computes Coil `ImageLoader` startup configuration parameters.
///
/// Returns `[crossfade_ms, allow_rgb565 (0|1), enable_debug_logger (0|1), fetcher_parallelism, decoder_parallelism]`.
pub fn evaluate_image_loader_config(
    animator_duration_scale: f32,
    is_low_ram: bool,
    verbose_logging: bool,
) -> [i32; 5] {
    let scale = if animator_duration_scale.is_finite() {
        animator_duration_scale.max(0.0)
    } else {
        1.0
    };
    let crossfade_ms = (300.0_f32 * scale) as i32;
    [
        crossfade_ms,
        is_low_ram as i32,
        verbose_logging as i32,
        8,
        3,
    ]
}

/// Inspects stack trace frames to detect Chromium `BuildInfo` WebView package-name queries.
pub fn should_spoof_chromium_package_name(
    class_names: &[String],
    method_names: &[String],
) -> bool {
    let n = class_names.len().min(method_names.len());
    for i in 0..n {
        if class_names[i].eq_ignore_ascii_case("org.chromium.base.BuildInfo") {
            let m = method_names[i].as_str();
            if m.eq_ignore_ascii_case("getAll")
                || m.eq_ignore_ascii_case("getPackageName")
                || m.eq_ignore_ascii_case("<init>")
            {
                return true;
            }
        }
    }
    false
}

/// Evaluates whether process foreground/background transitions should trigger `SyncDataJob`.
pub fn evaluate_lifecycle_sync_trigger(
    is_start: bool,
    sync_enabled: bool,
    sync_on_app_resume: bool,
    sync_on_app_start: bool,
) -> bool {
    if !sync_enabled {
        return false;
    }
    if is_start {
        sync_on_app_resume
    } else {
        sync_on_app_start
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn evaluates_cold_startup_plan_flags() {
        assert_eq!(
            evaluate_startup_plan(28, "app.pkg", "app.pkg:webview", false, false, true, true),
            [1, 1, 2, 1]
        );
        assert_eq!(
            evaluate_startup_plan(34, "app.pkg", "app.pkg", true, false, true, false),
            [0, 0, 1, 0]
        );
        assert_eq!(
            evaluate_startup_plan(34, "app.pkg", "app.pkg", false, true, false, true),
            [0, 0, 0, 0]
        );
    }

    #[test]
    fn evaluates_image_loader_and_chromium_and_lifecycle() {
        assert_eq!(
            evaluate_image_loader_config(0.5, true, true),
            [150, 1, 1, 8, 3]
        );
        assert_eq!(
            evaluate_image_loader_config(f32::NAN, false, false),
            [300, 0, 0, 8, 3]
        );

        assert!(should_spoof_chromium_package_name(
            &["java.lang.Thread".into(), "org.chromium.base.BuildInfo".into()],
            &["getStackTrace".into(), "getPackageName".into()],
        ));
        assert!(!should_spoof_chromium_package_name(
            &["eu.kanade.tachiyomi.App".into()],
            &["onCreate".into()],
        ));

        assert!(evaluate_lifecycle_sync_trigger(true, true, true, false));
        assert!(!evaluate_lifecycle_sync_trigger(true, false, true, true));
        assert!(evaluate_lifecycle_sync_trigger(false, true, false, true));
    }
}
