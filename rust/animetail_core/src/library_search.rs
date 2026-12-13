//! Lexer for the advanced library-search query grammar.
//!
//! Tokens are kept independent of Android and the Kotlin AST. The JNI boundary
//! transports each token as four strings: kind, field, comparator, and value.
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum SearchToken {
    LeftParen,
    RightParen,
    And,
    Or,
    Not,
    Comparison { field: String, comparator: String, value: String },
    Field { field: String, value: String },
    General { value: String },
}

impl SearchToken {
    pub fn encode(&self, output: &mut Vec<String>) {
        match self {
            Self::LeftParen => output.extend(["LP".into(), String::new(), String::new(), String::new()]),
            Self::RightParen => output.extend(["RP".into(), String::new(), String::new(), String::new()]),
            Self::And => output.extend(["AND".into(), String::new(), String::new(), String::new()]),
            Self::Or => output.extend(["OR".into(), String::new(), String::new(), String::new()]),
            Self::Not => output.extend(["NOT".into(), String::new(), String::new(), String::new()]),
            Self::Comparison { field, comparator, value } =>
                output.extend(["COMP".into(), field.clone(), comparator.clone(), value.clone()]),
            Self::Field { field, value } =>
                output.extend(["FIELD".into(), field.clone(), String::new(), value.clone()]),
            Self::General { value } =>
                output.extend(["GENERAL".into(), String::new(), String::new(), value.clone()]),
        }
    }
}

fn is_separator(ch: char) -> bool {
    ch.is_whitespace() || ch == ','
}

fn read_value(input: &str, start: usize) -> (String, usize) {
    let bytes = input.as_bytes();
    if start >= bytes.len() { return (String::new(), start); }
    let quote = bytes[start];
    if quote == b'"' || quote == b'\'' {
        let mut end = start + 1;
        while end < bytes.len() && bytes[end] != quote { end += 1; }
        let value = input.get(start + 1..end).unwrap_or_default().to_string();
        return (value, if end < bytes.len() { end + 1 } else { end });
    }
    let mut end = start;
    while end < bytes.len() {
        let ch = input[end..].chars().next().unwrap();
        if is_separator(ch) || ch == '(' || ch == ')' { break; }
        end += ch.len_utf8();
    }
    (input.get(start..end).unwrap_or_default().to_string(), end)
}

/// Tokenizes the library-search grammar, preserving quoted values and operator tokens.
pub fn tokenize_library_search(query: &str) -> Vec<SearchToken> {
    let mut tokens = Vec::new();
    let mut i = 0usize;
    let bytes = query.as_bytes();

    while i < bytes.len() {
        let ch = query[i..].chars().next().unwrap();
        if is_separator(ch) { i += ch.len_utf8(); continue; }
        if query[i..].starts_with("&&") { tokens.push(SearchToken::And); i += 2; continue; }
        if query[i..].starts_with("||") { tokens.push(SearchToken::Or); i += 2; continue; }
        if ch == '(' { tokens.push(SearchToken::LeftParen); i += 1; continue; }
        if ch == ')' { tokens.push(SearchToken::RightParen); i += 1; continue; }
        if ch == '-' {
            let next = query[i + 1..].chars().next();
            if next.is_some() && !next.is_some_and(is_separator) {
                tokens.push(SearchToken::Not);
                i += 1;
                continue;
            }
        }

        let start = i;
        while i < bytes.len() {
            let c = query[i..].chars().next().unwrap();
            if is_separator(c) || c == '(' || c == ')' || query[i..].starts_with("&&") || query[i..].starts_with("||") { break; }
            i += c.len_utf8();
        }
        if i == start { i += ch.len_utf8(); continue; }
        let atom = &query[start..i];

        // Field and comparison expressions must have an unquoted value immediately after the operator.
        let mut split = None;
        for (offset, c) in atom.char_indices() {
            if c == ':' {
                split = Some((offset, 1usize, String::new()));
                break;
            }
            if c == '>' || c == '<' || c == '=' {
                let width = if atom[offset..].starts_with(">=") || atom[offset..].starts_with("<=") { 2 } else { 1 };
                split = Some((offset, width, atom[offset..offset + width].to_string()));
                break;
            }
        }
        if let Some((offset, width, comparator)) = split {
            let field = &atom[..offset];
            let value_start = start + offset + width;
            let (value, next) = if value_start < bytes.len() {
                read_value(query, value_start)
            } else { (String::new(), value_start) };
            if !field.is_empty() && !value.is_empty() {
                if comparator.is_empty() {
                    tokens.push(SearchToken::Field { field: field.to_string(), value });
                } else {
                    tokens.push(SearchToken::Comparison { field: field.to_string(), comparator, value });
                }
                i = i.max(next);
                continue;
            }
        }

        let (value, next) = if atom.starts_with('"') || atom.starts_with('\'') {
            read_value(query, start)
        } else { (atom.to_string(), i) };
        tokens.push(SearchToken::General { value });
        i = i.max(next);
    }
    tokens
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn tokenizes_operators_fields_comparisons_and_groups() {
        assert_eq!(tokenize_library_search(r#"title:"one piece" && unread>=3 || -(author:'oda')"#), vec![
            SearchToken::Field { field: "title".into(), value: "one piece".into() },
            SearchToken::And,
            SearchToken::Comparison { field: "unread".into(), comparator: ">=".into(), value: "3".into() },
            SearchToken::Or,
            SearchToken::Not,
            SearchToken::LeftParen,
            SearchToken::Field { field: "author".into(), value: "oda".into() },
            SearchToken::RightParen,
        ]);
    }

    #[test]
    fn preserves_quoted_general_terms_and_unicode() {
        assert_eq!(tokenize_library_search(r#""進撃 の 巨人" 'one piece'"#), vec![
            SearchToken::General { value: "進撃 の 巨人".into() },
            SearchToken::General { value: "one piece".into() },
        ]);
    }

    #[test]
    fn token_encoding_has_fixed_width() {
        let tokens = tokenize_library_search("title:naruto -filler");
        let mut encoded = Vec::new();
        for token in &tokens { token.encode(&mut encoded); }
        assert_eq!(encoded.len(), tokens.len() * 4);
    }
}
