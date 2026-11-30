//! Smart source search query normalization and deep-search query generation.

use std::collections::HashSet;

fn is_opening_bracket(c: char, read_forward: bool) -> bool {
    if read_forward {
        matches!(c, '(' | '[' | '<' | '{')
    } else {
        matches!(c, ')' | ']' | '>' | '}')
    }
}

fn is_closing_bracket(c: char, read_forward: bool) -> bool {
    if read_forward {
        matches!(c, ')' | ']' | '>' | '}')
    } else {
        matches!(c, '(' | '[' | '<' | '{')
    }
}

/// Strips text inside brackets matching `BaseSmartSearchEngine.removeTextInBrackets`.
pub fn remove_text_in_brackets(text: &str, read_forward: bool) -> String {
    let mut depth = 0usize;
    if read_forward {
        let mut out = String::with_capacity(text.len());
        for c in text.chars() {
            if is_opening_bracket(c, true) {
                depth += 1;
            } else if is_closing_bracket(c, true) {
                depth = depth.saturating_sub(1);
            } else if depth == 0 {
                out.push(c);
            }
        }
        out
    } else {
        let mut out_rev = Vec::with_capacity(text.chars().count());
        for c in text.chars().rev() {
            if is_opening_bracket(c, false) {
                depth += 1;
            } else if is_closing_bracket(c, false) {
                depth = depth.saturating_sub(1);
            } else if depth == 0 {
                out_rev.push(c);
            }
        }
        out_rev.into_iter().rev().collect()
    }
}

fn strip_cyrillic_part_refs(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    let mut rest = input;
    while !rest.is_empty() {
        let matched_prefix = if rest.starts_with("- parte ") {
            Some("- parte ".len())
        } else if rest.starts_with("- глава ") {
            Some("- глава ".len())
        } else {
            None
        };
        if let Some(plen) = matched_prefix {
            let after_prefix = &rest[plen..];
            let digit_bytes = after_prefix
                .bytes()
                .take_while(|b| b.is_ascii_digit())
                .count();
            rest = &after_prefix[digit_bytes..];
        } else if let Some(ch) = rest.chars().next() {
            out.push(ch);
            rest = &rest[ch.len_utf8()..];
        }
    }
    out
}

fn collapse_spaces(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    let mut prev_space = true;
    for ch in input.chars() {
        if ch == ' ' {
            if !prev_space {
                out.push(' ');
                prev_space = true;
            }
        } else {
            out.push(ch);
            prev_space = false;
        }
    }
    if out.ends_with(' ') {
        out.pop();
    }
    out
}

/// Cleans a title for smart migration search matching `BaseSmartSearchEngine.cleanDeepSearchTitle`.
pub fn clean_deep_search_title(title: &str) -> String {
    let pre_title = title.to_lowercase();
    let mut cleaned = remove_text_in_brackets(&pre_title, true);
    if cleaned.chars().count() <= 5 {
        cleaned = remove_text_in_brackets(&pre_title, false);
    }

    let no_cyr = strip_cyrillic_part_refs(&cleaned).trim().to_string();

    let ascii_cleaned: String = no_cyr
        .chars()
        .map(|c| {
            if c.is_ascii_alphanumeric() || c == '-' || c == ' ' {
                c
            } else {
                ' '
            }
        })
        .collect();

    let stage2 = if ascii_cleaned.chars().count() <= 5 {
        no_cyr
            .chars()
            .map(|c| {
                if c.is_alphabetic() || c.is_ascii_digit() || c == '-' || c == ' ' {
                    c
                } else {
                    ' '
                }
            })
            .collect::<String>()
    } else {
        ascii_cleaned
    };

    let stage3 = stage2.trim().replace(" - ", " ");
    collapse_spaces(stage3.trim())
}

/// Generates ordered distinct fallback queries for `BaseSmartSearchEngine.getDeepSearchQueries`.
pub fn build_deep_search_queries(cleaned_title: &str) -> Vec<String> {
    if cleaned_title.is_empty() {
        return vec![String::new()];
    }
    let words: Vec<&str> = cleaned_title.split(' ').collect();
    if words.is_empty() {
        return Vec::new();
    }

    let mut by_largest: Vec<(usize, &str)> = words.iter().enumerate().map(|(i, &w)| (i, w)).collect();
    // Preserve stable relative order for equal lengths matching Kotlin's sortedByDescending
    by_largest.sort_by(|a, b| b.1.chars().count().cmp(&a.1.chars().count()).then(a.0.cmp(&b.0)));

    let largest_two = by_largest
        .iter()
        .take(2)
        .map(|(_, w)| *w)
        .collect::<Vec<_>>()
        .join(" ");
    let largest_one = by_largest
        .first()
        .map(|(_, w)| *w)
        .unwrap_or_default()
        .to_string();
    let first_two = words.iter().take(2).copied().collect::<Vec<_>>().join(" ");
    let first_one = words.first().copied().unwrap_or_default().to_string();

    let candidates = [
        cleaned_title.trim().to_string(),
        largest_two.trim().to_string(),
        largest_one.trim().to_string(),
        first_two.trim().to_string(),
        first_one.trim().to_string(),
    ];

    let mut seen = HashSet::with_capacity(candidates.len());
    let mut out = Vec::with_capacity(candidates.len());
    for q in candidates {
        if seen.insert(q.clone()) {
            out.push(q);
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn clean_title_strips_brackets_separators_and_part_refs() {
        assert_eq!(
            clean_deep_search_title("[Subs] One Piece (TV) - Episode 1 - глава 3"),
            "one piece episode 1"
        );
        // Unbalanced bracket fallback preserves meaningful text
        assert_eq!(clean_deep_search_title(")[Foo] Title"), "title");
        // Short ASCII keeps non-ASCII Unicode letters
        assert_eq!(clean_deep_search_title("進撃の巨人 (TV)"), "進撃の巨人");
    }

    #[test]
    fn deep_search_queries_orders_and_deduplicates_variants() {
        let cleaned = clean_deep_search_title("Solo Leveling Arise From Shadow");
        assert_eq!(cleaned, "solo leveling arise from shadow");
        let queries = build_deep_search_queries(&cleaned);
        assert_eq!(
            queries,
            vec![
                "solo leveling arise from shadow",
                "leveling shadow",
                "leveling",
                "solo leveling",
                "solo",
            ]
        );
    }
}
