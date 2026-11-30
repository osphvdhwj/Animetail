/// Evaluates whether the Android 12+ splash screen should remain visible.
/// Minimum hold: 500 ms; maximum hold: 5000 ms while `ready == false`.
pub fn evaluate_splash_keep_on_screen(elapsed_ms: i64, ready: bool) -> bool {
    elapsed_ms <= 500 || (!ready && elapsed_ms <= 5000)
}

/// Resolves `MainActivity` top-level intent/deep-link routing into an opcode + arguments.
///
/// `shortcut_kind`: `0=none, 1=animelib, 2=discover, 3=library, 4=manga, 5=anime,
/// 6=updates, 7=history, 8=sources, 9=anime_extensions, 10=extensions, 11=downloads, 12=anime_downloads`.
///
/// Returned opcode:
/// - `0`: unhandled (`return false`)
/// - `1`: external video intent
/// - `2`: open AnimeLib tab (optional id flag `has_anime_extra`)
/// - `3`: open Discover tab
/// - `4`: open Library tab (optional id flag `has_manga_extra`)
/// - `5`: open Updates tab
/// - `6`: open History tab
/// - `7`: open Browse tab (`args = [show_ext ("0"|"1"), anime_ext ("0"|"1")]`)
/// - `8`: open More(toDownloads=true)
/// - `9`: global search + deeplink (`args = ["MANGA"|"ANIME", query]`)
/// - `10`: manga extension search (`args = [query, filter]`)
/// - `11`: anime extension search (`args = [query, filter]`)
/// - `12`: restore `.tachibk` backup (`args = [data_uri]`)
/// - `13`: add manga extension store
/// - `14`: add anime extension store
/// - `15`: handled no-op (e.g. `ACTION_VIEW` fallback or shortcut missing extra -> `0` if missing extra)
#[allow(clippy::too_many_arguments)]
pub fn resolve_main_intent(
    action: &str,
    mime_type: &str,
    data_scheme: &str,
    data_host: &str,
    data_uri: &str,
    has_video_ext: bool,
    shortcut_kind: i32,
    has_manga_extra: bool,
    has_anime_extra: bool,
    search_query: &str,
    search_filter: &str,
    search_type: &str,
) -> (i32, Vec<String>) {
    let is_video = mime_type.starts_with("video/")
        || ((data_scheme == "content" || data_scheme == "file") && has_video_ext);
    if is_video {
        return (1, Vec::new());
    }

    match shortcut_kind {
        1 => return (2, vec!["0".into()]),
        2 => return (3, Vec::new()),
        3 => return (4, vec!["0".into()]),
        4 => {
            return if has_manga_extra {
                (4, vec!["1".into()])
            } else {
                (0, Vec::new())
            };
        }
        5 => {
            return if has_anime_extra {
                (2, vec!["1".into()])
            } else {
                (0, Vec::new())
            };
        }
        6 => return (5, Vec::new()),
        7 => return (6, Vec::new()),
        8 => return (7, vec!["0".into(), "0".into()]),
        9 => return (7, vec!["1".into(), "1".into()]),
        10 => return (7, vec!["1".into(), "0".into()]),
        11 | 12 => return (8, Vec::new()),
        _ => {}
    }

    match action {
        "android.intent.action.SEARCH"
        | "android.intent.action.SEND"
        | "com.google.android.gms.actions.SEARCH_ACTION" => {
            if !search_query.is_empty() {
                let stype = if search_type.trim().eq_ignore_ascii_case("MANGA") {
                    "MANGA"
                } else {
                    "ANIME"
                };
                (9, vec![stype.into(), search_query.into()])
            } else {
                (15, Vec::new())
            }
        }
        "eu.kanade.tachiyomi.SEARCH" => {
            if !search_query.is_empty() {
                (10, vec![search_query.into(), search_filter.into()])
            } else {
                (15, Vec::new())
            }
        }
        "eu.kanade.tachiyomi.ANIMESEARCH" => {
            if !search_query.is_empty() {
                (11, vec![search_query.into(), search_filter.into()])
            } else {
                (15, Vec::new())
            }
        }
        "android.intent.action.VIEW" => {
            if data_uri.ends_with(".tachibk") {
                (12, vec![data_uri.into()])
            } else if (data_scheme == "tachiyomi" && data_host == "add-repo")
                || (data_scheme == "mihon" && data_host == "extension-store")
            {
                (13, Vec::new())
            } else if data_scheme == "animetail"
                && (data_host == "add-repo" || data_host == "extension-store")
            {
                (14, Vec::new())
            } else {
                (15, Vec::new())
            }
        }
        _ => (0, Vec::new()),
    }
}

/// Evaluates whether the release changelog dialog should show on startup.
pub fn should_show_changelog(did_migration: bool, is_debug: bool) -> bool {
    did_migration && !is_debug
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn resolves_video_shortcuts_searches_and_deeplinks() {
        assert_eq!(
            resolve_main_intent("", "video/mp4", "", "", "", false, 0, false, false, "", "", "").0,
            1
        );
        assert_eq!(
            resolve_main_intent("", "", "", "", "", false, 9, false, false, "", "", ""),
            (7, vec!["1".into(), "1".into()])
        );
        assert_eq!(
            resolve_main_intent(
                "android.intent.action.SEARCH",
                "", "", "", "", false, 0, false, false, "Frieren", "", "ANIME"
            ),
            (9, vec!["ANIME".into(), "Frieren".into()])
        );
        assert_eq!(
            resolve_main_intent(
                "android.intent.action.VIEW",
                "", "animetail", "extension-store", "animetail://extension-store?url=x", false, 0, false, false, "", "", ""
            ).0,
            14
        );
        assert_eq!(
            resolve_main_intent(
                "android.intent.action.VIEW",
                "", "file", "", "file:///backup.tachibk", false, 0, false, false, "", "", ""
            ),
            (12, vec!["file:///backup.tachibk".into()])
        );
    }

    #[test]
    fn evaluates_splash_and_changelog() {
        assert!(evaluate_splash_keep_on_screen(300, true));
        assert!(evaluate_splash_keep_on_screen(2000, false));
        assert!(!evaluate_splash_keep_on_screen(2000, true));
        assert!(!evaluate_splash_keep_on_screen(5500, false));
        assert!(should_show_changelog(true, false));
        assert!(!should_show_changelog(true, true));
    }
}
