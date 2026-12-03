//! Title canonicalization and deterministic 64-bit hashing for tracker/extension matching.

const FNV_OFFSET_BASIS: u64 = 0xcbf29ce484222325;
const FNV_PRIME: u64 = 0x00000100000001b3;

/// Computes a deterministic 64-bit FNV-1a hash followed by MurmurHash3's fmix64 finalizer.
pub fn fast_hash64(input: &str) -> u64 {
    let mut hash = FNV_OFFSET_BASIS;
    for &byte in input.as_bytes() {
        hash ^= byte as u64;
        hash = hash.wrapping_mul(FNV_PRIME);
    }
    hash ^= hash >> 33;
    hash = hash.wrapping_mul(0xff51afd7ed558ccd);
    hash ^= hash >> 33;
    hash = hash.wrapping_mul(0xc4ceb9fe1a85ec53);
    hash ^= hash >> 33;
    hash
}

/// Canonicalizes a media title by stripping `[...]` / `(...)` metadata, removing common release
/// noise (`Season N`, `Nth Season`, `Part N`, `Cour N`), normalizing punctuation, and collapsing
/// whitespace into single ASCII spaces.
pub fn canonical_title(raw: &str) -> String {
    if raw.trim().is_empty() {
        return String::new();
    }

    let stripped = strip_balanced_brackets(raw);
    let mut normalized = String::with_capacity(stripped.len());
    let mut prev_space = true;

    for ch in stripped.chars() {
        if is_apostrophe(ch) {
            continue;
        }
        if ch.is_alphanumeric() {
            for lc in ch.to_lowercase() {
                normalized.push(lc);
            }
            prev_space = false;
        } else if !prev_space {
            normalized.push(' ');
            prev_space = true;
        }
    }

    let trimmed = normalized.trim();
    if trimmed.is_empty() {
        return String::new();
    }

    let tokens: Vec<&str> = trimmed.split(' ').filter(|t| !t.is_empty()).collect();
    let mut out = Vec::with_capacity(tokens.len());
    let mut i = 0;

    while i < tokens.len() {
        let tok = tokens[i];
        let next = tokens.get(i + 1).copied();

        // Match "season <num|roman>", "part <num|roman>", "cour <num|roman>"
        if matches!(tok, "season" | "part" | "cour") && next.is_some_and(is_number_or_roman) {
            i += 2;
            continue;
        }

        // Match "<ordinal> season" such as "2nd season", "3rd season"
        if is_ordinal_token(tok) && next == Some("season") {
            i += 2;
            continue;
        }

        out.push(tok);
        i += 1;
    }

    out.join(" ")
}

fn is_apostrophe(ch: char) -> bool {
    matches!(ch, '\'' | '\u{2019}' | '\u{02BC}' | '`')
}

fn strip_balanced_brackets(input: &str) -> String {
    let chars: Vec<char> = input.chars().collect();
    let mut skip = vec![false; chars.len()];
    let mut stack: Vec<(char, usize)> = Vec::new();

    for (idx, &ch) in chars.iter().enumerate() {
        match ch {
            '[' | '(' => stack.push((ch, idx)),
            ']' => {
                if let Some(pos) = stack.iter().rposition(|&(open, _)| open == '[') {
                    let (_, start) = stack[pos];
                    stack.truncate(pos);
                    for s in &mut skip[start..=idx] {
                        *s = true;
                    }
                }
            }
            ')' => {
                if let Some(pos) = stack.iter().rposition(|&(open, _)| open == '(') {
                    let (_, start) = stack[pos];
                    stack.truncate(pos);
                    for s in &mut skip[start..=idx] {
                        *s = true;
                    }
                }
            }
            _ => {}
        }
    }

    let mut result = String::with_capacity(input.len());
    for (idx, &ch) in chars.iter().enumerate() {
        if !skip[idx] {
            result.push(ch);
        }
    }
    result
}

/// Computes 64-bit FNV-1a canonical title hashes for a batch of titles in one JNI call.
pub fn batch_canonical_hashes(titles: &[String]) -> Vec<i64> {
    titles
        .iter()
        .map(|t| fast_hash64(&canonical_title(t)) as i64)
        .collect()
}

fn is_number_or_roman(token: &str) -> bool {
    if token.chars().all(|c| c.is_ascii_digit()) {
        return !token.is_empty();
    }
    is_roman_numeral(token)
}

fn is_roman_numeral(token: &str) -> bool {
    matches!(
        token,
        "i" | "ii" | "iii" | "iv" | "v" | "vi" | "vii" | "viii" | "ix" | "x"
    )
}

fn is_ordinal_token(token: &str) -> bool {
    if !token.is_ascii() || token.len() < 3 {
        return false;
    }
    let (digits, suffix) = token.split_at(token.len() - 2);
    digits.bytes().all(|b| b.is_ascii_digit()) && matches!(suffix, "st" | "nd" | "rd" | "th")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn canonical_title_strips_brackets_and_noise() {
        assert_eq!(
            canonical_title("[SubsPlease] Frieren: Beyond Journey's End (2023) - Season 1"),
            "frieren beyond journeys end"
        );
        assert_eq!(
            canonical_title("Attack on Titan Season 3 Part 2 (Final)"),
            "attack on titan"
        );
        assert_eq!(
            canonical_title("Jujutsu Kaisen 2nd Season Cour 1"),
            "jujutsu kaisen"
        );
    }

    #[test]
    fn canonical_title_preserves_meaningful_numbers_and_unicode() {
        assert_eq!(canonical_title("Mob Psycho 100"), "mob psycho 100");
        assert_eq!(canonical_title("Steins;Gate 0"), "steins gate 0");
        assert_eq!(canonical_title("Café Terrace!!"), "café terrace");
        assert_eq!(canonical_title("進撃の巨人 (2013)"), "進撃の巨人");
    }

    #[test]
    fn canonical_title_handles_unmatched_brackets_and_roman_parts() {
        assert_eq!(
            canonical_title("Bleach: Thousand-Year Blood War Part II"),
            "bleach thousand year blood war"
        );
        assert_eq!(
            canonical_title("Title with (unclosed bracket"),
            "title with unclosed bracket"
        );
        assert_eq!(canonical_title("   "), "");
    }

    #[test]
    fn fast_hash64_is_deterministic_and_sensitive() {
        let h1 = fast_hash64("Frieren: Beyond Journey's End");
        let h2 = fast_hash64("Frieren: Beyond Journey's End");
        let h3 = fast_hash64("Frieren: Beyond Journey's End ");
        assert_eq!(h1, h2);
        assert_ne!(h1, h3);
        assert_eq!(fast_hash64(""), fast_hash64(""));
        assert_ne!(fast_hash64("a"), fast_hash64("b"));
        assert_eq!(fast_hash64("animetail"), 0x040f_ae6f_1cc5_549au64);
    }

    #[test]
    fn canonical_title_handles_nested_brackets() {
        assert_eq!(
            canonical_title("[[Group]] Solo Leveling (2024) (TV) Season 2"),
            "solo leveling"
        );
    }
}
