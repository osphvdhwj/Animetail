//! Focused JSON parsing for AniSkip v2 and AniList GraphQL responses.
//!
//! This module intentionally avoids a general JSON dependency in the Android native
//! library. The cursor helpers below still honor JSON strings, escapes, nested values,
//! and whitespace so fields are not accidentally discovered inside descriptions.

const MAX_JSON_DEPTH: usize = 64;

/// Extracts valid AniSkip timestamps as packed triples:
/// [skip_type_code ("0"=op, "1"=ed, "2"=recap, "3"=mixed-op), start, end].
/// Malformed JSON or responses without found=true produce an empty vector.
pub fn parse_aniskip_response(json_body: &str) -> Vec<String> {
    let root = skip_whitespace(json_body, 0);
    let Some(root_end) = skip_json_value(json_body, root, 0) else {
        return Vec::new();
    };
    if json_body.as_bytes().get(root) != Some(&b'{')
        || skip_whitespace(json_body, root_end) != json_body.len()
    {
        return Vec::new();
    }

    let Some((found_start, found_end)) = find_object_member(json_body, root, "found") else {
        return Vec::new();
    };
    if &json_body[found_start..found_end] != "true" {
        return Vec::new();
    }

    let Some((results_start, results_end)) = find_object_member(json_body, root, "results") else {
        return Vec::new();
    };
    let bytes = json_body.as_bytes();
    if bytes.get(results_start) != Some(&b'[') {
        return Vec::new();
    }

    let mut cursor = skip_whitespace(json_body, results_start + 1);
    let mut out = Vec::new();

    while cursor < results_end {
        match bytes[cursor] {
            b']' => break,
            b',' => {
                cursor = skip_whitespace(json_body, cursor + 1);
            }
            _ => {
                let Some(value_end) = skip_json_value(json_body, cursor, 0) else {
                    return Vec::new();
                };
                if bytes[cursor] == b'{' {
                    append_skip_stamp(json_body, cursor, &mut out);
                }
                cursor = skip_whitespace(json_body, value_end);
            }
        }
    }

    out
}

fn append_skip_stamp(json: &str, object_start: usize, out: &mut Vec<String>) {
    let Some((interval_start, _)) = find_object_member(json, object_start, "interval") else {
        return;
    };
    if json.as_bytes().get(interval_start) != Some(&b'{') {
        return;
    }

    let (Some(start), Some(end), Some(skip_type)) = (
        find_object_member(json, interval_start, "startTime")
            .and_then(|(s, e)| parse_json_number(json, s, e)),
        find_object_member(json, interval_start, "endTime")
            .and_then(|(s, e)| parse_json_number(json, s, e)),
        find_object_member(json, object_start, "skipType")
            .and_then(|(s, e)| parse_json_string(json, s, e)),
    ) else {
        return;
    };

    let code = match skip_type {
        "op" => "0",
        "ed" => "1",
        "recap" => "2",
        "mixed-op" => "3",
        _ => return,
    };

    // AniSkip times are elapsed seconds. Reject unusable intervals before they
    // reach chapter merging or playback seeking.
    let (Ok(start_value), Ok(end_value)) = (start.parse::<f64>(), end.parse::<f64>()) else {
        return;
    };
    if !start_value.is_finite()
        || !end_value.is_finite()
        || start_value < 0.0
        || end_value <= start_value
    {
        return;
    }

    out.push(code.to_string());
    out.push(start.to_string());
    out.push(end.to_string());
}

/// Finds an object member without searching inside nested values or string contents.
fn find_object_member(json: &str, object_start: usize, wanted: &str) -> Option<(usize, usize)> {
    let bytes = json.as_bytes();
    if bytes.get(object_start) != Some(&b'{') {
        return None;
    }

    let mut cursor = skip_whitespace(json, object_start + 1);
    loop {
        match bytes.get(cursor).copied()? {
            b'}' => return None,
            b'"' => {}
            _ => return None,
        }

        let key_end = scan_json_string_end(json, cursor)?;
        let key = &json[cursor + 1..key_end - 1];
        cursor = skip_whitespace(json, key_end);
        if bytes.get(cursor) != Some(&b':') {
            return None;
        }

        let value_start = skip_whitespace(json, cursor + 1);
        let value_end = skip_json_value(json, value_start, 0)?;
        if key == wanted {
            return Some((value_start, value_end));
        }

        cursor = skip_whitespace(json, value_end);
        match bytes.get(cursor).copied()? {
            b',' => cursor = skip_whitespace(json, cursor + 1),
            b'}' => return None,
            _ => return None,
        }
    }
}

fn parse_json_string(json: &str, start: usize, end: usize) -> Option<&str> {
    if json.as_bytes().get(start) != Some(&b'"') || end <= start + 1 {
        return None;
    }
    let raw = &json[start + 1..end - 1];
    // The only accepted skipType values are plain ASCII literals; an escaped spelling
    // cannot create a valid type and is deliberately rejected.
    if raw.contains('\\') {
        return None;
    }
    Some(raw)
}

fn parse_json_number(json: &str, start: usize, end: usize) -> Option<&str> {
    let raw = &json[start..end];
    raw.parse::<f64>().ok()?.is_finite().then_some(raw)
}

/// Extracts idMal from the canonical AniList GraphQL response path:
/// data.Media.idMal. Unrelated objects cannot spoof the media identifier.
pub fn extract_anilist_mal_id(json_body: &str) -> i64 {
    // Validate the complete JSON document before inspecting the expected response path.
    let root = skip_whitespace(json_body, 0);
    let Some(root_end) = skip_json_value(json_body, root, 0) else {
        return 0;
    };
    if json_body.as_bytes().get(root) != Some(&b'{')
        || skip_whitespace(json_body, root_end) != json_body.len()
    {
        return 0;
    }

    let Some((data_start, _)) = find_object_member(json_body, root, "data") else {
        return 0;
    };
    let Some((media_start, _)) = find_object_member(json_body, data_start, "Media") else {
        return 0;
    };
    let Some((id_start, id_end)) = find_object_member(json_body, media_start, "idMal") else {
        return 0;
    };

    parse_json_integer(json_body, id_start, id_end)
        .filter(|id| *id > 0)
        .unwrap_or(0)
}

fn parse_json_integer(json: &str, start: usize, end: usize) -> Option<i64> {
    json.get(start..end)?.parse::<i64>().ok()
}

fn skip_whitespace(json: &str, mut cursor: usize) -> usize {
    let bytes = json.as_bytes();
    // RFC 8259 permits exactly space, horizontal tab, line feed, and carriage return.
    // Rust's is_ascii_whitespace() also accepts vertical tab and form feed.
    while cursor < bytes.len() && matches!(bytes[cursor], b' ' | b'\t' | b'\n' | b'\r') {
        cursor += 1;
    }
    cursor
}

/// Finds the end of a JSON string while rejecting invalid escapes and unescaped control bytes.
fn scan_json_string_end(json: &str, start: usize) -> Option<usize> {
    let bytes = json.as_bytes();
    if bytes.get(start) != Some(&b'"') {
        return None;
    }

    let mut cursor = start + 1;
    while cursor < bytes.len() {
        match bytes[cursor] {
            b'"' => return Some(cursor + 1),
            b'\\' => {
                cursor += 1;
                match bytes.get(cursor).copied()? {
                    b'"' | b'\\' | b'/' | b'b' | b'f' | b'n' | b'r' | b't' => {
                        cursor += 1;
                    }
                    b'u' => {
                        let hex_start = cursor.checked_add(1)?;
                        let hex_end = hex_start.checked_add(4)?;
                        let digits = bytes.get(hex_start..hex_end)?;
                        if !digits.iter().all(|byte| byte.is_ascii_hexdigit()) {
                            return None;
                        }
                        cursor = hex_end;
                    }
                    _ => return None,
                }
            }
            0x00..=0x1f => return None,
            _ => cursor += 1,
        }
    }
    None
}

fn skip_json_value(json: &str, start: usize, depth: usize) -> Option<usize> {
    if depth > MAX_JSON_DEPTH {
        return None;
    }

    let bytes = json.as_bytes();
    let start = skip_whitespace(json, start);
    match bytes.get(start).copied()? {
        b'"' => scan_json_string_end(json, start),
        b'{' => {
            let mut cursor = skip_whitespace(json, start + 1);
            if bytes.get(cursor) == Some(&b'}') {
                return Some(cursor + 1);
            }
            loop {
                let key_end = scan_json_string_end(json, cursor)?;
                cursor = skip_whitespace(json, key_end);
                if bytes.get(cursor) != Some(&b':') {
                    return None;
                }
                let value_start = skip_whitespace(json, cursor + 1);
                let value_end = skip_json_value(json, value_start, depth + 1)?;
                cursor = skip_whitespace(json, value_end);
                match bytes.get(cursor).copied()? {
                    b',' => cursor = skip_whitespace(json, cursor + 1),
                    b'}' => return Some(cursor + 1),
                    _ => return None,
                }
            }
        }
        b'[' => {
            let mut cursor = skip_whitespace(json, start + 1);
            if bytes.get(cursor) == Some(&b']') {
                return Some(cursor + 1);
            }
            loop {
                let value_end = skip_json_value(json, cursor, depth + 1)?;
                cursor = skip_whitespace(json, value_end);
                match bytes.get(cursor).copied()? {
                    b',' => cursor = skip_whitespace(json, cursor + 1),
                    b']' => return Some(cursor + 1),
                    _ => return None,
                }
            }
        }
        b't' if json[start..].starts_with("true") => Some(start + 4),
        b'f' if json[start..].starts_with("false") => Some(start + 5),
        b'n' if json[start..].starts_with("null") => Some(start + 4),
        b'-' | b'0'..=b'9' => scan_json_number_end(bytes, start),
        _ => None,
    }
}

fn scan_json_number_end(bytes: &[u8], start: usize) -> Option<usize> {
    let mut cursor = start;
    if bytes.get(cursor) == Some(&b'-') {
        cursor += 1;
    }

    match bytes.get(cursor).copied()? {
        b'0' => cursor += 1,
        b'1'..=b'9' => {
            cursor += 1;
            while bytes.get(cursor).is_some_and(u8::is_ascii_digit) {
                cursor += 1;
            }
        }
        _ => return None,
    }

    if bytes.get(cursor) == Some(&b'.') {
        cursor += 1;
        let fraction_start = cursor;
        while bytes.get(cursor).is_some_and(u8::is_ascii_digit) {
            cursor += 1;
        }
        if cursor == fraction_start {
            return None;
        }
    }

    if matches!(bytes.get(cursor).copied(), Some(b'e' | b'E')) {
        cursor += 1;
        if matches!(bytes.get(cursor).copied(), Some(b'+' | b'-')) {
            cursor += 1;
        }
        let exponent_start = cursor;
        while bytes.get(cursor).is_some_and(u8::is_ascii_digit) {
            cursor += 1;
        }
        if cursor == exponent_start {
            return None;
        }
    }

    Some(cursor)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rejects_invalid_json_string_escapes_and_raw_control_bytes() {
        let invalid_escape = r#"{"found":true,"results":[],"note":"invalid \q escape"}"#;
        assert!(parse_aniskip_response(invalid_escape).is_empty());

        let raw_control = format!(
            r#"{{"found":true,"results":[],"note":"invalid{}control"}}"#,
            '\u{1}',
        );
        assert!(parse_aniskip_response(&raw_control).is_empty());
        assert_eq!(extract_anilist_mal_id(r#"{"note":"invalid \q escape","idMal":42}"#), 0);
    }

    #[test]
    fn parses_aniskip_response_and_anilist_mal_id() {
        let body = r#"{"found":true,"results":[{"interval":{"startTime":85.5,"endTime":175.0},"skipType":"op"},{"interval":{"startTime":1320.0,"endTime":1410.25},"skipType":"ed"}]}"#;
        let parsed = parse_aniskip_response(body);
        assert_eq!(
            parsed,
            vec!["0", "85.5", "175.0", "1", "1320.0", "1410.25"]
        );

        let al = r#"{"data":{"Media":{"idMal":52991}}}"#;
        assert_eq!(extract_anilist_mal_id(al), 52991);
        assert_eq!(extract_anilist_mal_id(r#"{"data":{"Media":{"idMal":null}}}"#), 0);
        assert_eq!(extract_anilist_mal_id(r#"{"data":{"Media":{"idMal":0}}}"#), 0);
        assert_eq!(extract_anilist_mal_id(r#"{"data":{"Media":{"idMal":-42}}}"#), 0);
    }

    #[test]
    fn handles_whitespace_exponents_and_braces_inside_strings() {
        let body = r#"{
            "found"   : true,
            "message": "ignore { brackets } ] and escaped quote: \"",
            "results" : [
                {"interval":{"startTime":85.5e0,"endTime":175.0},"skipType":"op","note":"} ] {"},
                null,
                {"skipType":"mixed-op","interval":{"startTime":100,"endTime":120.25}}
            ]
        }"#;

        assert_eq!(
            parse_aniskip_response(body),
            vec!["0", "85.5e0", "175.0", "3", "100", "120.25"]
        );
    }

    #[test]
    fn rejects_non_json_ascii_whitespace() {
        for invalid_whitespace in ['\u{000B}', '\u{000C}'] {
            let aniskip = format!(
                r#"{{"found":true,{}"results":[]}}"#,
                invalid_whitespace,
            );
            assert!(parse_aniskip_response(&aniskip).is_empty());

            let anilist = format!(
                r#"{{{}"data":{{"Media":{{"idMal":42}}}}}}"#,
                invalid_whitespace,
            );
            assert_eq!(extract_anilist_mal_id(&anilist), 0);
        }
    }

    #[test]
    fn rejects_false_or_malformed_found_values() {
        assert!(parse_aniskip_response(r#"{"found":false,"results":[]}"#).is_empty());
        assert!(parse_aniskip_response(r#"{"found" : "true","results":[]}"#).is_empty());
        assert!(parse_aniskip_response(r#"{"found":true,"results":[{"skipType":"op"}"#).is_empty());
        assert!(parse_aniskip_response(
            r#"{"found":true,"results":[{"interval":{"startTime":-1,"endTime":10},"skipType":"op"}]}"#
        )
        .is_empty());
        assert!(parse_aniskip_response(
            r#"{"found":true,"results":[{"interval":{"startTime":12,"endTime":10},"skipType":"op"}]}"#
        )
        .is_empty());
    }

    #[test]
    fn finds_id_mal_as_a_key_not_inside_a_string() {
        let body = r#"{"note":"text containing \"idMal\":123","data":{"Media":{"idMal" : 52991}}}"#;
        assert_eq!(extract_anilist_mal_id(body), 52991);
        assert_eq!(extract_anilist_mal_id(r#"{"note":"\"idMal\":12"}"#), 0);
        assert_eq!(extract_anilist_mal_id(r#"{"Media":{"idMal":12.5}}"#), 0);
        assert_eq!(extract_anilist_mal_id(r#"{"Media":{"idMal":42}} trailing"#), 0);
        assert_eq!(extract_anilist_mal_id(r#"[{"idMal":42}]"#), 0);
        assert_eq!(extract_anilist_mal_id(r#"{"Media":{"idMal":42},}"#), 0);
        // Only the canonical GraphQL data.Media field is trusted.
        assert_eq!(extract_anilist_mal_id(r#"{"idMal":42,"data":{"Media":{"idMal":52991}}}"#), 52991);
        assert_eq!(extract_anilist_mal_id(r#"{"data":{"Other":{"idMal":42}}}"#), 0);
        assert_eq!(extract_anilist_mal_id(r#"{"data":{"Media":{"idMal":42}},"debug":{"idMal":99}}"#), 42);
    }
}
