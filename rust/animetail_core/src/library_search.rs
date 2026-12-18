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
        let Some(ch) = input.get(end..).and_then(|rest| rest.chars().next()) else { break; };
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
        let Some(ch) = query.get(i..).and_then(|rest| rest.chars().next()) else { break; };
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
            let Some(c) = query.get(i..).and_then(|rest| rest.chars().next()) else { break; };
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


#[derive(Debug, Clone, PartialEq, Eq)]
enum QueryNode {
    And(Vec<QueryNode>),
    Or(Vec<QueryNode>),
    Not(Box<QueryNode>),
    Empty,
    General(String, bool),
    Field(String, String, bool),
    Comparison(String, String, String, bool),
}

fn field_name(value: &str) -> Option<&'static str> {
    match value.to_ascii_lowercase().as_str() {
        "title" => Some("TITLE"),
        "author" => Some("AUTHOR"),
        "artist" => Some("ARTIST"),
        "description" | "desc" => Some("DESCRIPTION"),
        "genre" | "tag" => Some("GENRE"),
        "source" | "src" => Some("SOURCE"),
        "notes" | "note" => Some("NOTES"),
        "language" | "lang" => Some("LANGUAGE"),
        "source_id" | "sourceid" | "src_id" | "srcid" => Some("SOURCE_ID"),
        _ => None,
    }
}

fn comparison_field_name(value: &str) -> Option<&'static str> {
    match value.to_ascii_lowercase().as_str() {
        "id" => Some("ID"),
        "added" => Some("DATE_ADDED"),
        "fetchinterval" | "fi" => Some("FETCH_INTERVAL"),
        "nextupdate" | "nu" => Some("NEXT_UPDATE"),
        "unread" => Some("UNREAD"),
        "read" => Some("READ"),
        "total" => Some("TOTAL"),
        _ => None,
    }
}

fn valid_comparator(value: &str) -> bool {
    matches!(value, ">=" | "<=" | ">" | "<" | "=")
}

struct Parser {
    tokens: Vec<SearchToken>,
    index: usize,
}

impl Parser {
    fn peek(&self) -> Option<&SearchToken> { self.tokens.get(self.index) }

    fn advance(&mut self) -> Option<SearchToken> {
        let token = self.tokens.get(self.index).cloned();
        if token.is_some() { self.index += 1; }
        token
    }

    fn parse(&mut self) -> QueryNode {
        if self.tokens.is_empty() { return QueryNode::And(Vec::new()); }
        self.parse_or()
    }

    fn parse_or(&mut self) -> QueryNode {
        let mut nodes = vec![self.parse_and()];
        while matches!(self.peek(), Some(SearchToken::Or)) {
            self.advance();
            nodes.push(self.parse_and());
        }
        if nodes.len() == 1 { nodes.remove(0) } else { QueryNode::Or(nodes) }
    }

    fn parse_and(&mut self) -> QueryNode {
        let mut nodes = Vec::new();
        while self.index < self.tokens.len()
            && !matches!(self.peek(), Some(SearchToken::Or | SearchToken::RightParen))
        {
            if matches!(self.peek(), Some(SearchToken::And)) { self.advance(); }
            nodes.push(self.parse_term());
        }
        nodes.retain(|node| !matches!(node, QueryNode::Empty));
        match nodes.len() {
            0 => QueryNode::Empty,
            1 => nodes.remove(0),
            _ => QueryNode::And(nodes),
        }
    }

    fn parse_term(&mut self) -> QueryNode {
        let mut negated = false;
        while matches!(self.peek(), Some(SearchToken::Not)) {
            self.advance();
            negated = !negated;
        }
        if matches!(self.peek(), Some(SearchToken::LeftParen)) {
            self.advance();
            let subtree = self.parse_or();
            if matches!(self.peek(), Some(SearchToken::RightParen)) { self.advance(); }
            return if negated { QueryNode::Not(Box::new(subtree)) } else { subtree };
        }
        match self.advance() {
            Some(SearchToken::General { value }) => QueryNode::General(value, negated),
            Some(SearchToken::Field { field, value }) => match field_name(&field) {
                Some(name) => QueryNode::Field(name.to_string(), value, negated),
                None => QueryNode::General(format!("{field}:{value}"), negated),
            },
            Some(SearchToken::Comparison { field, comparator, value }) => {
                match (comparison_field_name(&field), valid_comparator(&comparator)) {
                    (Some(name), true) => QueryNode::Comparison(name.to_string(), comparator, value, negated),
                    _ => QueryNode::General(format!("{field}{comparator}{value}"), negated),
                }
            }
            _ => QueryNode::Empty,
        }
    }
}

fn encode_node(node: &QueryNode, output: &mut Vec<String>) {
    match node {
        QueryNode::And(children) | QueryNode::Or(children) => {
            for child in children { encode_node(child, output); }
            output.extend([
                if matches!(node, QueryNode::And(_)) { "AND" } else { "OR" }.to_string(),
                String::new(), String::new(), String::new(), String::new(), children.len().to_string(),
            ]);
        }
        QueryNode::Not(child) => {
            encode_node(child, output);
            output.extend(["NOT".into(), String::new(), String::new(), String::new(), String::new(), "1".into()]);
        }
        QueryNode::Empty => output.extend(["EMPTY".into(), String::new(), String::new(), String::new(), String::new(), "0".into()]),
        QueryNode::General(value, negated) => output.extend(["GENERAL".into(), String::new(), String::new(), value.clone(), negated.to_string(), "0".into()]),
        QueryNode::Field(field, value, negated) => output.extend(["FIELD".into(), field.clone(), String::new(), value.clone(), negated.to_string(), "0".into()]),
        QueryNode::Comparison(field, comparator, value, negated) => output.extend(["COMP".into(), field.clone(), comparator.clone(), value.clone(), negated.to_string(), "0".into()]),
    }
}

/// Parses the complete library query grammar and emits postfix, fixed-width AST records.
pub fn parse_library_search_query(query: &str) -> Vec<String> {
    let tokens = tokenize_library_search(query);
    let mut parser = Parser { tokens, index: 0 };
    let ast = parser.parse();
    let mut encoded = Vec::new();
    encode_node(&ast, &mut encoded);
    encoded
}

#[cfg(test)]
mod parser_tests {
    use super::*;

    #[test]
    fn parser_preserves_boolean_precedence_and_grouping() {
        let records = parse_library_search_query("title:one || author:oda && unread>=3");
        let kinds: Vec<&str> = records.chunks(6).map(|record| record[0].as_str()).collect();
        assert_eq!(kinds, vec!["FIELD", "FIELD", "COMP", "AND", "OR"]);
    }

    #[test]
    fn parser_encodes_negation_and_unknown_fields_as_general_terms() {
        let records = parse_library_search_query("-unknown:value");
        assert_eq!(records[0], "GENERAL");
        assert_eq!(records[3], "unknown:value");
        assert_eq!(records[4], "true");
    }

    #[test]
    fn parser_handles_empty_input_and_empty_groups() {
        assert_eq!(parse_library_search_query(""), vec!["AND", "", "", "", "", "0"]);
        assert_eq!(parse_library_search_query("()")[0], "EMPTY");
    }
}
