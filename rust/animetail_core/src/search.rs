//! High-speed fuzzy search and relevance ranking with Unicode case folding and negative tokens.

const STACK_CHAR_CAP: usize = 128;

/// Splits Anime library query tokens into positive UTF-16 length and negative terms.
pub fn parse_library_search_tokens(query: &str) -> (i32, Vec<String>) {
    let mut positive_chars = 0i32;
    let mut negative_tokens = Vec::new();
    for raw in query.split(|c| c == ' ' || c == '\t' || c == '\n' || c == ',') {
        if raw.is_empty() || raw == "-" { continue; }
        if raw.starts_with("\\-") {
            positive_chars += raw.encode_utf16().count().saturating_sub(1) as i32;
        } else if let Some(rest) = raw.strip_prefix('-') {
            let excluded = rest.trim();
            if !excluded.is_empty() { negative_tokens.push(excluded.to_string()); }
        } else {
            positive_chars += raw.encode_utf16().count() as i32;
        }
    }
    (positive_chars, negative_tokens)
}

#[derive(Default)]
struct SearchScratch {
    cand_lower: String,
    cand_compact: String,
    cand_words: Vec<(usize, usize)>,
    tok_chars: Vec<char>,
    word_chars: Vec<char>,
    pos_compact_chars: Vec<char>,
    cand_compact_chars: Vec<char>,
}

struct ParsedQuery {
    trimmed_lower: String,
    pos_joined: String,
    pos_compact: String,
    pos_tokens: Vec<String>,
    neg_tokens: Vec<String>,
}

impl ParsedQuery {
    fn parse(query: &str) -> Self {
        let trimmed = query.trim();
        let trimmed_lower = trimmed.to_lowercase();
        let mut pos_tokens = Vec::new();
        let mut neg_tokens = Vec::new();

        for raw_tok in trimmed.split(|c: char| c.is_whitespace() || c == ',') {
            if raw_tok.is_empty() || raw_tok == "-" {
                continue;
            }
            if let Some(rest) = raw_tok.strip_prefix("\\-") {
                if !rest.is_empty() {
                    let mut unescaped = String::with_capacity(rest.len() + 1);
                    unescaped.push('-');
                    unescaped.push_str(&rest.to_lowercase());
                    pos_tokens.push(unescaped);
                } else {
                    pos_tokens.push("-".to_string());
                }
            } else if let Some(rest) = raw_tok.strip_prefix('-') {
                if !rest.is_empty() {
                    neg_tokens.push(rest.to_lowercase());
                }
            } else {
                pos_tokens.push(raw_tok.to_lowercase());
            }
        }

        let pos_joined = pos_tokens.join(" ");
        let mut pos_compact = String::with_capacity(pos_joined.len());
        for tok in &pos_tokens {
            for ch in tok.chars() {
                if ch.is_alphanumeric() {
                    pos_compact.push(ch);
                }
            }
        }

        Self {
            trimmed_lower,
            pos_joined,
            pos_compact,
            pos_tokens,
            neg_tokens,
        }
    }
}

/// Computes fuzzy similarity in `[0.0..1.0]`, combining exact substring match, word-prefix
/// bonus, multi-token coverage (with `-excluded` support unless escaped as `\-`), and
/// Jaro-Winkler similarity.
pub fn fuzzy_score(query: &str, candidate: &str) -> f32 {
    if query.trim().is_empty() || candidate.trim().is_empty() {
        return 0.0;
    }
    let parsed = ParsedQuery::parse(query);
    if parsed.pos_tokens.is_empty() {
        return 0.0;
    }
    let mut scratch = SearchScratch::default();
    score_parsed(&parsed, candidate, &mut scratch)
}

/// Computes fuzzy scores for a batch of candidates while parsing the query only once.
pub fn batch_fuzzy_scores(query: &str, candidates: &[String]) -> Vec<f32> {
    if query.trim().is_empty() || candidates.is_empty() { return vec![0.0; candidates.len()]; }
    let parsed = ParsedQuery::parse(query);
    if parsed.pos_tokens.is_empty() { return vec![0.0; candidates.len()]; }
    let mut scratch = SearchScratch::default();
    candidates.iter().map(|candidate| {
        if candidate.trim().is_empty() { 0.0 } else { score_parsed(&parsed, candidate, &mut scratch) }
    }).collect()
}

/// Returns candidate indices with `score >= min_score` (and `score > 0.0`), sorted descending
/// by relevance score and breaking ties stably by original index.
pub fn rank_indices(query: &str, candidates: &[String], min_score: f32) -> Vec<i32> {
    if query.trim().is_empty() || candidates.is_empty() {
        return Vec::new();
    }
    let parsed = ParsedQuery::parse(query);
    if parsed.pos_tokens.is_empty() {
        return Vec::new();
    }

    let mut scratch = SearchScratch::default();
    let mut scored: Vec<(usize, f32)> = Vec::new();

    for (idx, cand) in candidates.iter().enumerate() {
        if cand.trim().is_empty() {
            continue;
        }
        let score = score_parsed(&parsed, cand, &mut scratch);
        if score > 0.0 && score >= min_score {
            scored.push((idx, score));
        }
    }

    scored.sort_by(|a, b| b.1.total_cmp(&a.1).then_with(|| a.0.cmp(&b.0)));
    scored.into_iter().map(|(idx, _)| idx as i32).collect()
}

fn push_lowercase_into(src: &str, dst: &mut String) {
    dst.clear();
    if src.is_ascii() {
        dst.reserve(src.len());
        for &b in src.as_bytes() {
            dst.push(b.to_ascii_lowercase() as char);
        }
    } else {
        dst.reserve(src.len());
        for ch in src.chars() {
            for lc in ch.to_lowercase() {
                dst.push(lc);
            }
        }
    }
}

fn score_parsed(parsed: &ParsedQuery, candidate: &str, scratch: &mut SearchScratch) -> f32 {
    push_lowercase_into(candidate, &mut scratch.cand_lower);
    let cand_lower = scratch.cand_lower.as_str();

    for neg in &parsed.neg_tokens {
        if cand_lower.contains(neg.as_str()) {
            return 0.0;
        }
    }

    if parsed.neg_tokens.is_empty() && cand_lower.trim() == parsed.trimmed_lower {
        return 1.0;
    }

    // Check contiguous substring match first.
    let contiguous_needle = if parsed.neg_tokens.is_empty() && cand_lower.contains(&parsed.trimmed_lower) {
        Some(parsed.trimmed_lower.as_str())
    } else if !parsed.pos_joined.is_empty() && cand_lower.contains(&parsed.pos_joined) {
        Some(parsed.pos_joined.as_str())
    } else {
        None
    };

    if let Some(needle) = contiguous_needle {
        if let Some(byte_idx) = cand_lower.find(needle) {
            let at_start = byte_idx == 0;
            let at_word_boundary = at_start
                || cand_lower[..byte_idx]
                    .chars()
                    .next_back()
                    .is_some_and(|c| !c.is_alphanumeric());
            let needle_chars = needle.chars().count() as f32;
            let cand_chars = cand_lower.chars().count().max(1) as f32;
            let coverage = (needle_chars / cand_chars).clamp(0.0, 1.0);
            let boundary_bonus = if at_start {
                0.09
            } else if at_word_boundary {
                0.06
            } else {
                0.0
            };
            return (0.85 + boundary_bonus + 0.06 * coverage).min(1.0);
        }
    }

    // Populate alphanumeric words (byte slices into cand_lower) and compact string without inner allocs.
    scratch.cand_words.clear();
    scratch.cand_compact.clear();
    let mut word_start: Option<usize> = None;
    for (byte_idx, ch) in cand_lower.char_indices() {
        if ch.is_alphanumeric() {
            scratch.cand_compact.push(ch);
            if word_start.is_none() {
                word_start = Some(byte_idx);
            }
        } else if let Some(start) = word_start.take() {
            scratch.cand_words.push((start, byte_idx));
        }
    }
    if let Some(start) = word_start {
        scratch.cand_words.push((start, cand_lower.len()));
    }

    let mut total_tok_score = 0.0f32;
    let mut matched_tokens = 0usize;

    for tok in &parsed.pos_tokens {
        scratch.tok_chars.clear();
        scratch.tok_chars.extend(tok.chars());
        let tok_char_len = scratch.tok_chars.len().max(1) as f32;

        let mut best_tok = if cand_lower.contains(tok.as_str()) {
            0.78f32
        } else {
            0.0f32
        };

        for &(w_start, w_end) in &scratch.cand_words {
            let word = &scratch.cand_lower[w_start..w_end];
            if word == tok.as_str() {
                best_tok = 1.0;
                break;
            }
            let word_char_len = word.chars().count().max(1) as f32;
            if word.starts_with(tok.as_str()) {
                let s = 0.86 + 0.10 * (tok_char_len / word_char_len).clamp(0.0, 1.0);
                if s > best_tok {
                    best_tok = s;
                }
                continue;
            }
            if word.contains(tok.as_str()) {
                let s = 0.72 + 0.08 * (tok_char_len / word_char_len).clamp(0.0, 1.0);
                if s > best_tok {
                    best_tok = s;
                }
                continue;
            }

            scratch.word_chars.clear();
            scratch.word_chars.extend(word.chars());
            let jw = jaro_winkler_chars(&scratch.tok_chars, &scratch.word_chars);
            let mapped = map_jaro_winkler(jw);
            if mapped > best_tok {
                best_tok = mapped;
            }
        }

        if best_tok >= 0.60 {
            matched_tokens += 1;
        }
        total_tok_score += best_tok;
    }

    let tok_count = parsed.pos_tokens.len() as f32;
    let avg_tok = total_tok_score / tok_count;
    let coverage = (matched_tokens as f32) / tok_count;
    let multi_tok_score = (avg_tok * (0.35 + 0.65 * coverage) * 0.94).clamp(0.0, 0.94);

    // Compact comparison handles punctuation/space mismatches like "steinsgate" vs "Steins;Gate".
    let compact_score = if !parsed.pos_compact.is_empty() && !scratch.cand_compact.is_empty() {
        if scratch.cand_compact == parsed.pos_compact {
            0.94
        } else if scratch.cand_compact.contains(&parsed.pos_compact) {
            let p_len = parsed.pos_compact.chars().count() as f32;
            let c_len = scratch.cand_compact.chars().count().max(1) as f32;
            0.84 + 0.08 * (p_len / c_len).clamp(0.0, 1.0)
        } else {
            scratch.pos_compact_chars.clear();
            scratch.pos_compact_chars.extend(parsed.pos_compact.chars());
            scratch.cand_compact_chars.clear();
            scratch.cand_compact_chars.extend(scratch.cand_compact.chars());
            let jw = jaro_winkler_chars(&scratch.pos_compact_chars, &scratch.cand_compact_chars);
            map_jaro_winkler(jw)
        }
    } else {
        0.0
    };

    multi_tok_score.max(compact_score).clamp(0.0, 1.0)
}

fn map_jaro_winkler(jw: f32) -> f32 {
    if jw >= 0.78 {
        (0.62 + (jw - 0.78) * (0.24 / 0.22)).clamp(0.0, 0.86)
    } else {
        (jw * (0.60 / 0.78)).clamp(0.0, 0.60)
    }
}

/// Zero-allocation Jaro-Winkler similarity for strings up to 128 chars (stack bitsets).
pub fn jaro_winkler_chars(a: &[char], b: &[char]) -> f32 {
    let a_len = a.len();
    let b_len = b.len();
    if a_len == 0 || b_len == 0 {
        return 0.0;
    }
    if a == b {
        return 1.0;
    }

    if a_len <= STACK_CHAR_CAP && b_len <= STACK_CHAR_CAP {
        let mut a_matched = [false; STACK_CHAR_CAP];
        let mut b_matched = [false; STACK_CHAR_CAP];
        jaro_winkler_inner(a, b, &mut a_matched[..a_len], &mut b_matched[..b_len])
    } else {
        let mut a_matched = vec![false; a_len];
        let mut b_matched = vec![false; b_len];
        jaro_winkler_inner(a, b, &mut a_matched, &mut b_matched)
    }
}

fn jaro_winkler_inner(
    a: &[char],
    b: &[char],
    a_matched: &mut [bool],
    b_matched: &mut [bool],
) -> f32 {
    let a_len = a.len();
    let b_len = b.len();
    let match_distance = (a_len.max(b_len) / 2).saturating_sub(1);
    let mut matches = 0usize;

    for (i, &ch_a) in a.iter().enumerate() {
        let start = i.saturating_sub(match_distance);
        let end = (i + match_distance + 1).min(b_len);
        for j in start..end {
            if !b_matched[j] && ch_a == b[j] {
                a_matched[i] = true;
                b_matched[j] = true;
                matches += 1;
                break;
            }
        }
    }

    if matches == 0 {
        return 0.0;
    }

    let mut transpositions = 0usize;
    let mut k = 0usize;
    for (i, &matched) in a_matched.iter().enumerate() {
        if !matched {
            continue;
        }
        while !b_matched[k] {
            k += 1;
        }
        if a[i] != b[k] {
            transpositions += 1;
        }
        k += 1;
    }

    let m = matches as f32;
    let jaro = (m / (a_len as f32) + m / (b_len as f32) + (m - (transpositions as f32) * 0.5) / m)
        / 3.0;

    if jaro < 0.7 {
        return jaro.clamp(0.0, 1.0);
    }

    let prefix_limit = a_len.min(b_len).min(4);
    let mut prefix = 0usize;
    while prefix < prefix_limit && a[prefix] == b[prefix] {
        prefix += 1;
    }

    (jaro + (prefix as f32) * 0.1 * (1.0 - jaro)).clamp(0.0, 1.0)
}

#[cfg(test)]
mod tests {
    #[test]
    fn parses_library_positive_and_negative_tokens() {
        let query = ["one -two ", "\\", "-three,四"].concat();
        let (count, excluded) = super::parse_library_search_tokens(&query);
        assert_eq!(count, 10);
        assert_eq!(excluded, vec!["two"]);
        assert_eq!(super::parse_library_search_tokens("- -  ").0, 0);
    }

    use super::*;

    #[test]
    fn batch_scores_match_scalar_scores_and_preserve_order() {
        let candidates = vec!["Naruto".to_string(), "Naruto Shippuden".to_string(), "".to_string(), "Bleach".to_string()];
        let batch = batch_fuzzy_scores("naruto", &candidates);
        let scalar: Vec<f32> = candidates.iter().map(|candidate| fuzzy_score("naruto", candidate)).collect();
        assert_eq!(batch, scalar);
        assert_eq!(batch.len(), candidates.len());
    }

    #[test]
    fn exact_and_prefix_ranking_order() {
        let candidates = vec![
            "Boruto: Naruto Next Generations".to_string(),
            "Naruto Shippuden".to_string(),
            "Naruto".to_string(),
            "Bleach".to_string(),
        ];
        let ranked = rank_indices("naruto", &candidates, 0.62);
        assert_eq!(ranked, vec![2, 1, 0]);
    }

    #[test]
    fn multi_token_and_typo_matches() {
        assert!(fuzzy_score("attack titan", "Attack on Titan") >= 0.85);
        assert!(fuzzy_score("fireren", "Sousou no Frieren") >= 0.70);
        assert!(fuzzy_score("steinsgate", "Steins;Gate") >= 0.90);
        assert!(fuzzy_score("bleach", "One Piece") < 0.55);
    }

    #[test]
    fn negative_and_escaped_tokens() {
        assert_eq!(
            fuzzy_score("naruto -boruto", "Boruto: Naruto Next Generations"),
            0.0
        );
        assert!(fuzzy_score("naruto -boruto", "Naruto Shippuden") >= 0.85);
        assert!(fuzzy_score("\\-zero", "Re:-Zero") >= 0.85);
        assert_eq!(fuzzy_score("-filler", "Naruto"), 0.0);
    }

    #[test]
    fn unicode_case_folding_works() {
        assert!(fuzzy_score("CAFÉ", "café terrace") >= 0.85);
        assert!(fuzzy_score("進撃", "進撃の巨人") >= 0.85);
    }

    #[test]
    fn stable_tie_breaking_by_original_index() {
        let candidates = vec![
            "One Piece".to_string(),
            "One Piece".to_string(),
            "One Piece".to_string(),
        ];
        assert_eq!(rank_indices("one piece", &candidates, 0.5), vec![0, 1, 2]);
    }

    #[test]
    fn empty_queries_and_long_titles() {
        assert_eq!(fuzzy_score("", "Naruto"), 0.0);
        assert_eq!(fuzzy_score("   ", "Naruto"), 0.0);
        assert_eq!(fuzzy_score("naruto", "   "), 0.0);
        assert!(rank_indices("", &["Naruto".to_string()], 0.0).is_empty());

        let long_a: Vec<char> = "a".repeat(160).chars().collect();
        let long_b: Vec<char> = format!("{}b", "a".repeat(159)).chars().collect();
        assert!(jaro_winkler_chars(&long_a, &long_b) > 0.95);
    }
}
