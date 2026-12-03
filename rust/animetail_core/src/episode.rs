/// Natural episode/chapter number extraction and alphanumeric sorting for media lists.
use std::cmp::Ordering;

/// Extracts the primary episode or chapter number from a release title (e.g. `"Ep 12.5"`,
/// `"S02E03"`, `"Ch. 42"`, `"#108"`), ignoring bracketed tags and resolutions like `1080p`.
/// Returns `-1.0` when no number is found.
pub fn extract_media_number(raw: &str) -> f32 {
    if raw.trim().is_empty() {
        return -1.0;
    }

    let cleaned = strip_brackets_and_resolutions(raw);
    let bytes = cleaned.as_bytes();

    // 1. Prefer explicit SxxExx pattern (return episode part).
    let lower = cleaned.to_ascii_lowercase();
    let lbytes = lower.as_bytes();
    for i in 0..lbytes.len() {
        if lbytes[i] == b's' && i + 1 < lbytes.len() && lbytes[i + 1].is_ascii_digit() {
            let mut j = i + 1;
            while j < lbytes.len() && lbytes[j].is_ascii_digit() {
                j += 1;
            }
            if j < lbytes.len() && lbytes[j] == b'e' {
                if let Some((num, _)) = parse_number_at(&lower, j + 1) {
                    return num;
                }
            }
        }
    }

    // 2. Prefer explicit prefix keywords: "episode", "ep", "chapter", "ch", "#".
    let mut best_prefixed: Option<f32> = None;
    let mut i = 0;
    while i < bytes.len() {
        if bytes[i] == b'#' {
            if let Some((num, end)) = parse_number_at(&cleaned, i + 1) {
                best_prefixed = Some(num);
                i = end;
                continue;
            }
        }
        if lbytes[i].is_ascii_alphabetic() {
            let start = i;
            while i < lbytes.len() && lbytes[i].is_ascii_alphabetic() {
                i += 1;
            }
            let word = &lower[start..i];
            if matches!(word, "ep" | "episode" | "ch" | "chapter" | "part") {
                let mut k = i;
                while k < bytes.len() && (bytes[k] == b' ' || bytes[k] == b'.' || bytes[k] == b':') {
                    k += 1;
                }
                if let Some((num, end)) = parse_number_at(&cleaned, k) {
                    best_prefixed = Some(num);
                    i = end;
                    continue;
                }
            }
            continue;
        }
        i += 1;
    }
    if let Some(n) = best_prefixed {
        return n;
    }

    // 3. Fallback: last standalone number outside words/resolutions.
    let mut last_num: Option<f32> = None;
    let mut idx = 0;
    while idx < bytes.len() {
        if bytes[idx].is_ascii_digit() {
            let prev_ok = idx == 0 || !bytes[idx - 1].is_ascii_alphanumeric();
            if prev_ok {
                if let Some((num, end)) = parse_number_at(&cleaned, idx) {
                    let next_ok = end >= bytes.len() || !bytes[end].is_ascii_alphabetic();
                    if next_ok {
                        last_num = Some(num);
                    }
                    idx = end;
                    continue;
                }
            }
        }
        idx += 1;
    }

    last_num.unwrap_or(-1.0)
}

/// Compares two strings using case-insensitive natural numeric order (`"Ep 2"` < `"Ep 10"`).
pub fn natural_compare(a: &str, b: &str) -> Ordering {
    let ab = a.as_bytes();
    let bb = b.as_bytes();
    let (mut ia, mut ib) = (0usize, 0usize);

    while ia < ab.len() && ib < bb.len() {
        if ab[ia].is_ascii_digit() && bb[ib].is_ascii_digit() {
            let mut ea = ia;
            while ea < ab.len() && ab[ea].is_ascii_digit() {
                ea += 1;
            }
            let mut eb = ib;
            while eb < bb.len() && bb[eb].is_ascii_digit() {
                eb += 1;
            }

            let sa = trim_leading_zeros(&ab[ia..ea]);
            let sb = trim_leading_zeros(&bb[ib..eb]);
            match sa.len().cmp(&sb.len()) {
                Ordering::Equal => match sa.cmp(sb) {
                    Ordering::Equal => {
                        // Prefer fewer leading zeros deterministically if numerically equal.
                        let len_cmp = (ea - ia).cmp(&(eb - ib));
                        if len_cmp != Ordering::Equal {
                            return len_cmp;
                        }
                    }
                    non_eq => return non_eq,
                },
                non_eq => return non_eq,
            }
            ia = ea;
            ib = eb;
        } else {
            let ca = ab[ia].to_ascii_lowercase();
            let cb = bb[ib].to_ascii_lowercase();
            match ca.cmp(&cb) {
                Ordering::Equal => {
                    ia += 1;
                    ib += 1;
                }
                non_eq => return non_eq,
            }
        }
    }

    ab.len().cmp(&bb.len())
}

/// Returns indices of `items` sorted in natural alphanumeric order, breaking ties stably.
pub fn natural_sort_indices(items: &[String]) -> Vec<i32> {
    let mut indices: Vec<usize> = (0..items.len()).collect();
    indices.sort_by(|&a, &b| natural_compare(&items[a], &items[b]).then_with(|| a.cmp(&b)));
    indices.into_iter().map(|i| i as i32).collect()
}

fn trim_leading_zeros(digits: &[u8]) -> &[u8] {
    let mut i = 0;
    while i < digits.len() && digits[i] == b'0' {
        i += 1;
    }
    &digits[i..]
}

fn parse_number_at(s: &str, start: usize) -> Option<(f32, usize)> {
    let bytes = s.as_bytes();
    if start >= bytes.len() || !bytes[start].is_ascii_digit() {
        return None;
    }
    let mut end = start;
    while end < bytes.len() && bytes[end].is_ascii_digit() {
        end += 1;
    }
    if end + 1 < bytes.len() && bytes[end] == b'.' && bytes[end + 1].is_ascii_digit() {
        end += 1;
        while end < bytes.len() && bytes[end].is_ascii_digit() {
            end += 1;
        }
    }
    let number = s[start..end].parse::<f32>().ok()?;
    number.is_finite().then_some((number, end))
}

fn strip_brackets_and_resolutions(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    let mut depth_sq = 0usize;
    let mut depth_par = 0usize;

    for ch in input.chars() {
        match ch {
            '[' => depth_sq += 1,
            ']' => depth_sq = depth_sq.saturating_sub(1),
            '(' => depth_par += 1,
            ')' => depth_par = depth_par.saturating_sub(1),
            _ if depth_sq == 0 && depth_par == 0 => out.push(ch),
            _ => {}
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn extracts_episode_and_chapter_numbers() {
        assert_eq!(extract_media_number("[SubsPlease] Frieren - 12.5 (1080p)"), 12.5);
        assert_eq!(extract_media_number("Attack on Titan S03E17 1080p"), 17.0);
        assert_eq!(extract_media_number("Ch. 42: Awakening"), 42.0);
        assert_eq!(extract_media_number("Episode 108 - Finale"), 108.0);
        assert_eq!(extract_media_number("Special OVA"), -1.0);
    }

    #[test]
    fn rejects_episode_numbers_that_overflow_f32() {
        assert_eq!(
            extract_media_number("Episode 999999999999999999999999999999999999999"),
            -1.0
        );
        assert_eq!(extract_media_number("S01E999999999999999999999999999999999999999999999999999999"), -1.0);
    }

    #[test]
    fn natural_sort_orders_numbers_properly() {
        let items = vec![
            "Ep 10".to_string(),
            "ep 2".to_string(),
            "Ep 1".to_string(),
            "Ep 100".to_string(),
        ];
        assert_eq!(natural_sort_indices(&items), vec![2, 1, 0, 3]);
    }
}
