//! Native Rust episode and chapter number recognition matching Mihon/Aniyomi semantics
//! without per-item regex allocations.

/// Parses an episode (`is_anime = true`) or chapter (`is_anime = false`) number from `entry_name`.
pub fn parse_entry_number(
    media_title: &str,
    entry_name: &str,
    existing_number: f64,
    is_anime: bool,
) -> f64 {
    if existing_number == -2.0 || existing_number > -1.0 {
        return existing_number;
    }

    let mut clean = clean_base(media_title, entry_name);
    if is_anime {
        clean = strip_outer_tags(&clean);
    }

    let matches = find_number_tokens(&clean);
    if matches.is_empty() {
        return -1.0;
    }
    if matches.len() == 1 {
        return matches[0].value;
    }

    let stripped_unwanted = strip_unwanted_tokens(&clean, is_anime);
    if let Some(prefixed) = find_prefixed_number(&stripped_unwanted, is_anime) {
        return prefixed.value;
    }

    let remaining = find_number_tokens(&stripped_unwanted);
    if let Some(first) = remaining.first() {
        return first.value;
    }

    matches[0].value
}

/// Batch-parses episode or chapter numbers for an entire entry list in a single JNI pass.
pub fn batch_parse_entry_numbers(
    media_title: &str,
    entry_names: &[String],
    existing_numbers: &[f64],
    is_anime: bool,
) -> Vec<f64> {
    entry_names
        .iter()
        .enumerate()
        .map(|(i, name)| {
            let existing = existing_numbers.get(i).copied().unwrap_or(-1.0);
            parse_entry_number(media_title, name, existing, is_anime)
        })
        .collect()
}


/// Parses a season number from a season title, preserving Mihon/Aniyomi sentinel semantics.
pub fn parse_season_number(anime_title: &str, season_name: &str, existing_number: f64) -> f64 {
    if existing_number == -2.0 || existing_number > -1.0 {
        return existing_number;
    }
    // Remove release-resolution tokens before numeric tokenization. Otherwise
    // "S02.1080p" is parsed as the decimal season number 2.108.
    let clean = strip_unwanted_season_noise(&strip_outer_tags(&clean_base(anime_title, season_name)));
    let matches = find_number_tokens(&clean);
    if matches.is_empty() {
        return existing_number;
    }
    if matches.len() == 1 {
        return matches[0].value;
    }
    if let Some(token) = find_season_prefixed_number(&clean) {
        return token.value;
    }
    find_number_tokens(&clean)
        .first()
        .map(|token| token.value)
        .unwrap_or(matches[0].value)
}


/// Batch-parses season numbers to amortize JNI overhead during source synchronization.
pub fn batch_parse_season_numbers(
    anime_title: &str,
    season_names: &[String],
    existing_numbers: &[f64],
) -> Vec<f64> {
    season_names.iter().enumerate().map(|(i, name)| {
        let existing = existing_numbers.get(i).copied().unwrap_or(-1.0);
        parse_season_number(anime_title, name, existing)
    }).collect()
}

fn strip_unwanted_season_noise(input: &str) -> String {
    let lower = input.to_lowercase();
    let bytes = lower.as_bytes();
    let mut out = String::with_capacity(input.len());
    let mut i = 0;
    while i < bytes.len() {
        if lower[i..].starts_with("hi10") { i += 4; continue; }
        if bytes[i].is_ascii_digit() {
            let start = i;
            while i < bytes.len() && bytes[i].is_ascii_digit() { i += 1; }
            if i < bytes.len() && bytes[i] == b'p' && (i + 1 == bytes.len() || !bytes[i + 1].is_ascii_alphanumeric()) { i += 1; continue; }
            if i < bytes.len() && bytes[i] == b'x' {
                let mut end = i + 1;
                while end < bytes.len() && bytes[end].is_ascii_digit() { end += 1; }
                if end > i + 1 { i = end; continue; }
            }
            out.push_str(&lower[start..i]);
            continue;
        }
        if bytes[i] == b'(' {
            if let Some(close) = lower[i + 1..].find(')') {
                let end = i + 1 + close;
                let inner = &lower[i + 1..end];
                if !inner.is_empty() && inner.bytes().all(|b| b.is_ascii_digit()) { i = end + 1; continue; }
            }
        }
        let Some(ch) = lower.get(i..).and_then(|rest| rest.chars().next()) else { break; };
        out.push(ch);
        i += ch.len_utf8();
    }
    out
}

fn find_season_prefixed_number(input: &str) -> Option<NumberToken> {
    let bytes = input.as_bytes();
    for token in find_number_tokens(input) {
        let mut p = token.start;
        while p > 0 && bytes[p - 1].is_ascii_whitespace() { p -= 1; }
        let prefix = &input[..p];
        if prefix.ends_with("season") {
            let start = prefix.len() - "season".len();
            if start == 0 || !bytes[start - 1].is_ascii_alphanumeric() { return Some(token); }
        }
        if prefix.ends_with("s.") {
            let start = prefix.len() - 2;
            if start == 0 || !bytes[start - 1].is_ascii_alphanumeric() { return Some(token); }
        }
        if prefix.ends_with('s') {
            let start = prefix.len() - 1;
            if start == 0 || !bytes[start - 1].is_ascii_alphanumeric() { return Some(token); }
        }
    }
    None
}

#[derive(Clone, Copy)]
struct NumberToken {
    start: usize,
    value: f64,
}

fn clean_base(media_title: &str, entry_name: &str) -> String {
    let title_lower = media_title.to_lowercase();
    let mut s = entry_name.to_lowercase();
    if !title_lower.is_empty() {
        s = s.replace(&title_lower, "");
    }
    let trimmed = s.trim();
    let mut replaced = String::with_capacity(trimmed.len());
    for ch in trimmed.chars() {
        match ch {
            ',' | '-' => replaced.push('.'),
            _ => replaced.push(ch),
        }
    }
    collapse_special_whitespace(&replaced)
}

fn collapse_special_whitespace(s: &str) -> String {
    let bytes = s.as_bytes();
    let mut out = String::with_capacity(s.len());
    let mut i = 0;
    while i < bytes.len() {
        if bytes[i].is_ascii_whitespace() {
            let mut j = i;
            while j < bytes.len() && bytes[j].is_ascii_whitespace() {
                j += 1;
            }
            let rest = &s[j..];
            if rest.starts_with("extra") || rest.starts_with("special") || rest.starts_with("omake") {
                i = j;
                continue;
            }
        }
        let Some(ch) = s[i..].chars().next() else {
            break;
        };
        out.push(ch);
        i += ch.len_utf8();
    }
    out
}

fn strip_outer_tags(input: &str) -> String {
    let mut s = input.to_string();
    loop {
        let before_len = s.len();
        let trimmed_start = s.trim_start();
        if let Some(rest) = strip_leading_tag(trimmed_start, '[', ']')
            .or_else(|| strip_leading_tag(trimmed_start, '(', ')'))
        {
            s = rest.to_string();
        }
        let trimmed_end = s.trim_end();
        if let Some(rest) = strip_trailing_tag(trimmed_end, '[', ']')
            .or_else(|| strip_trailing_tag(trimmed_end, '(', ')'))
        {
            s = rest.to_string();
        }
        if s.len() == before_len {
            break;
        }
    }
    s
}

fn strip_leading_tag(s: &str, open: char, close: char) -> Option<&str> {
    if !s.starts_with(open) {
        return None;
    }
    s.find(close).map(|idx| &s[idx + close.len_utf8()..])
}

fn strip_trailing_tag(s: &str, open: char, close: char) -> Option<&str> {
    if !s.ends_with(close) {
        return None;
    }
    s.rfind(open).map(|idx| &s[..idx])
}

fn strip_unwanted_tokens(s: &str, is_anime: bool) -> String {
    let bytes = s.as_bytes();
    let mut out = String::with_capacity(s.len());
    let mut i = 0;

    while i < bytes.len() {
        let at_boundary = i == 0 || !bytes[i - 1].is_ascii_alphanumeric();
        if at_boundary {
            if let Some(skip_end) = match_unwanted_at(s, i, is_anime) {
                i = skip_end;
                continue;
            }
        }
        let Some(ch) = s[i..].chars().next() else {
            break;
        };
        out.push(ch);
        i += ch.len_utf8();
    }
    out
}

fn match_unwanted_at(s: &str, idx: usize, is_anime: bool) -> Option<usize> {
    let rest = &s[idx..];
    let bytes = rest.as_bytes();

    if is_anime && rest.starts_with("hi10") {
        return Some(idx + 4);
    }

    // \b\d+p\b for anime
    if is_anime && bytes[0].is_ascii_digit() {
        let mut d = 0;
        while d < bytes.len() && bytes[d].is_ascii_digit() {
            d += 1;
        }
        if d < bytes.len() && bytes[d] == b'p' {
            let after = d + 1;
            if after >= bytes.len() || !bytes[after].is_ascii_alphanumeric() {
                return Some(idx + after);
            }
        }
    }

    // \b(?:v|ver|vol|version|volume|season|s)[^a-z]?[0-9]+
    let prefixes: &[&str] = if is_anime {
        &["version", "season", "ver", "v", "s"]
    } else {
        &["version", "volume", "season", "ver", "vol", "v", "s"]
    };

    for &pfx in prefixes {
        if rest.starts_with(pfx) {
            let mut k = pfx.len();
            if k < bytes.len() && !bytes[k].is_ascii_lowercase() && !bytes[k].is_ascii_digit() {
                k += 1;
            }
            if k < bytes.len() && bytes[k].is_ascii_digit() {
                while k < bytes.len() && bytes[k].is_ascii_digit() {
                    k += 1;
                }
                return Some(idx + k);
            }
        }
    }

    None
}

fn find_prefixed_number(s: &str, is_anime: bool) -> Option<NumberToken> {
    let bytes = s.as_bytes();
    let tokens = find_number_tokens(s);

    for tok in tokens {
        let mut p = tok.start;
        while p > 0 && bytes[p - 1] == b' ' {
            p -= 1;
        }
        let before = &s[..p];
        if is_anime {
            if ends_with_word(before, "episode")
                || ends_with_word(before, "ep")
                || ends_with_word(before, "e.")
                || ends_with_word(before, "e")
            {
                return Some(tok);
            }
        } else if before.ends_with("ch.") {
            return Some(tok);
        }
    }
    None
}

fn ends_with_word(s: &str, word: &str) -> bool {
    if !s.ends_with(word) {
        return false;
    }
    let start = s.len() - word.len();
    start == 0 || !s.as_bytes()[start - 1].is_ascii_alphanumeric()
}

fn find_number_tokens(s: &str) -> Vec<NumberToken> {
    let bytes = s.as_bytes();
    let mut out = Vec::new();
    let mut i = 0;

    while i < bytes.len() {
        if bytes[i].is_ascii_digit() {
            let start = i;
            let mut int_end = i;
            while int_end < bytes.len() && bytes[int_end].is_ascii_digit() {
                int_end += 1;
            }

            let mut cur = int_end;
            let mut dec_str: Option<&str> = None;
            if cur + 1 < bytes.len() && bytes[cur] == b'.' && bytes[cur + 1].is_ascii_digit() {
                let dec_start = cur;
                cur += 1;
                while cur < bytes.len() && bytes[cur].is_ascii_digit() {
                    cur += 1;
                }
                dec_str = Some(&s[dec_start..cur]);
            }

            let mut alpha_str: Option<&str> = None;
            let is_version_suffix = cur + 1 < bytes.len()
                && bytes[cur] == b'v'
                && bytes[cur + 1].is_ascii_digit();
            if is_version_suffix {
                cur += 1;
                while cur < bytes.len() && bytes[cur].is_ascii_digit() {
                    cur += 1;
                }
            } else if cur < bytes.len() && bytes[cur].is_ascii_lowercase() {
                let a_start = cur;
                while cur < bytes.len() && bytes[cur].is_ascii_lowercase() {
                    cur += 1;
                }
                alpha_str = Some(&s[a_start..cur]);
            } else if cur + 1 < bytes.len() && bytes[cur] == b'.' && bytes[cur + 1].is_ascii_lowercase() {
                let a_start = cur;
                cur += 1;
                while cur < bytes.len() && bytes[cur].is_ascii_lowercase() {
                    cur += 1;
                }
                alpha_str = Some(&s[a_start..cur]);
            }

            let Ok(base) = s[start..int_end].parse::<f64>() else {
                i = cur;
                continue;
            };
            let add = decimal_addition(dec_str, alpha_str);
            let value = base + add;
            if value.is_finite() {
                out.push(NumberToken { start, value });
            }
            i = cur;
        } else {
            i += 1;
        }
    }
    out
}

fn decimal_addition(decimal: Option<&str>, alpha: Option<&str>) -> f64 {
    if let Some(d) = decimal {
        return d.parse::<f64>().ok().filter(|value| value.is_finite()).unwrap_or(0.0);
    }
    if let Some(a) = alpha {
        if a.contains("extra") {
            return 0.99;
        }
        if a.contains("omake") {
            return 0.98;
        }
        if a.contains("special") {
            return 0.97;
        }
        let trimmed = a.trim_start_matches('.');
        if trimmed.len() == 1 {
            return match trimmed.as_bytes()[0] {
                b'a'..=b'i' => f64::from(trimmed.as_bytes()[0] - b'a' + 1) / 10.0,
                // Match the Kotlin domain parser: only a-i are valid alpha
                // sub-number suffixes; j-z contribute no fractional value.
                _ => 0.0,
            };
        }
    }
    0.0
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn recognizes_anime_episodes_and_strips_release_noise() {
        assert_eq!(
            parse_entry_number(
                "Kaguya-sama wa Kokurasetai",
                "[flugel] Kaguya-sama wa Kokurasetai - s01e01v2 (BD 1080p HEVC) [80ac7b2e]",
                -1.0,
                true,
            ),
            1.0
        );
        assert_eq!(
            parse_entry_number("One Piece", "One Piece 12.5", -1.0, true),
            12.5
        );
        assert_eq!(
            parse_entry_number("One Piece", "One Piece 12 special", -1.0, true),
            12.97
        );
        assert_eq!(
            parse_entry_number("Bleach", "Episode 108", 42.0, true),
            42.0
        );
    }

    #[test]
    fn recognizes_manga_chapters_and_suffixes() {
        assert_eq!(
            parse_entry_number(
                "Mokushiroku Alice",
                "Mokushiroku Alice Vol.1 Ch. 4: Misrepresentation",
                -1.0,
                false,
            ),
            4.0
        );
        assert_eq!(
            parse_entry_number("Prison School", "Prison School 12 v.1 vol004", -1.0, false),
            12.0
        );
        assert_eq!(
            parse_entry_number("Manga", "Ch. 10a", -1.0, false),
            10.1
        );
        assert_eq!(
            parse_entry_number("Manga", "Ch. 10 extra", -1.0, false),
            10.99
        );
        // Kotlin's ChapterRecognition maps only a-i to fractional suffixes.
        assert_eq!(parse_entry_number("Manga", "Ch. 10i", -1.0, false), 10.9);
        assert_eq!(parse_entry_number("Manga", "Ch. 10j", -1.0, false), 10.0);
        assert_eq!(parse_entry_number("Manga", "Ch. 10z", -1.0, false), 10.0);
    }

    #[test]
    fn episode_prefix_requires_a_word_boundary() {
        assert_eq!(
            parse_entry_number("Show", "NotEpisode 9 Episode 12", -1.0, true),
            12.0
        );
    }

    #[test]
    fn recognition_preserves_kotlin_existing_number_semantics_and_handles_overflow() {
        // Kotlin's existing-number guard is number == -2.0 || number > -1.0.
        // Positive infinity is therefore already known; NaN and negative
        // infinity fall through to parsing.
        assert_eq!(
            parse_entry_number("Show", "Episode 12", f64::INFINITY, true),
            f64::INFINITY
        );
        assert_eq!(
            parse_entry_number("Show", "Episode 13", f64::NAN, true),
            13.0
        );
        assert_eq!(
            parse_entry_number("Show", "Episode 12", f64::NEG_INFINITY, true),
            12.0
        );
        let huge = format!("Episode {}", "9".repeat(400));
        assert_eq!(parse_entry_number("Show", &huge, -1.0, true), -1.0);
        assert_eq!(parse_entry_number("Show", "Episode 12", 99.0, true), 99.0);
        assert_eq!(parse_entry_number("Show", "Episode 12", -2.0, true), -2.0);
    }

    #[test]
    fn batch_recognition_processes_all_entries() {
        let names = vec![
            "Ep. 1".to_string(),
            "Ep. 2.5".to_string(),
            "Ep. 3".to_string(),
        ];
        let existing = vec![-1.0, -1.0, 99.0];
        assert_eq!(
            batch_parse_entry_numbers("Show", &names, &existing, true),
            vec![1.0, 2.5, 99.0]
        );
    }

    #[test]
    fn recognizes_season_numbers_and_release_noise() {
        assert_eq!(
            parse_season_number(
                "Boku no Hero Academia",
                "Boku.no.Hero.Academia.S02.1080p-ITH",
                -1.0,
            ),
            2.0
        );
        assert_eq!(parse_season_number("One Piece", "One Piece 12.5", -1.0), 12.5);
        assert_eq!(parse_season_number("One Piece", "One Piece 12 special", -1.0), 12.97);
        assert_eq!(parse_season_number("Show", "Show (2017) Season 3", -1.0), 3.0);
        assert_eq!(parse_season_number("Show", "Season 2", 7.0), 7.0);
        assert_eq!(parse_season_number("Show", "Season 2", f64::INFINITY), f64::INFINITY);
        assert_eq!(parse_season_number("Show", "Season 2", f64::NAN), 2.0);
        assert_eq!(parse_season_number("Show", "Season 2", -2.0), -2.0);
        assert_eq!(parse_season_number("Show", "No number here", -1.0), -1.0);
    }

    #[test]
    fn batch_season_recognition_preserves_order_and_existing_numbers() {
        let names = vec![
            "Show Season 1".to_string(),
            "Show Season 2".to_string(),
            "Show Season 3".to_string(),
        ];
        let existing = vec![-1.0, 8.0, -2.0];
        assert_eq!(
            batch_parse_season_numbers("Show", &names, &existing),
            vec![1.0, 8.0, -2.0]
        );
    }

}
