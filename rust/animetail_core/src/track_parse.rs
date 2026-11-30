/// Lightweight, allocation-minimal parser for AniSkip v2 JSON responses.
///
/// Extracts `"found":true` entries and produces packed flat string triples per stamp:
/// `[skip_type_code ("0"=op, "1"=ed, "2"=recap, "3"=mixed-op), start_time_str, end_time_str]`.
/// Returns an empty vector when `"found"` is not `true` or no valid stamps exist.
pub fn parse_aniskip_response(json_body: &str) -> Vec<String> {
    let found_true = json_body.contains("\"found\":true") || json_body.contains("\"found\": true");
    if !found_true {
        return Vec::new();
    }

    let Some(results_key) = json_body.find("\"results\"") else {
        return Vec::new();
    };
    let rest = &json_body[results_key..];
    let Some(arr_start) = rest.find('[') else {
        return Vec::new();
    };
    let mut scan = &rest[arr_start + 1..];

    let mut out = Vec::new();
    while let Some(obj_start) = scan.find('{') {
        if let Some(arr_end) = scan.find(']') {
            if arr_end < obj_start {
                break;
            }
        }
        let Some(obj_end) = find_balanced_object_end(scan, obj_start) else {
            break;
        };
        let obj = &scan[obj_start..obj_end];
        if let (Some(start), Some(end), Some(stype)) = (
            extract_json_number(obj, "\"startTime\""),
            extract_json_number(obj, "\"endTime\""),
            extract_json_string(obj, "\"skipType\""),
        ) {
            let code = match stype {
                "op" => Some("0"),
                "ed" => Some("1"),
                "recap" => Some("2"),
                "mixed-op" => Some("3"),
                _ => None,
            };
            if let Some(c) = code {
                out.push(c.to_string());
                out.push(start.to_string());
                out.push(end.to_string());
            }
        }
        scan = &scan[obj_end..];
    }
    out
}

/// Extracts `"idMal":<integer>` from an AniList GraphQL JSON response (`0` if absent).
pub fn extract_anilist_mal_id(json_body: &str) -> i64 {
    let Some(idx) = json_body.find("\"idMal\"") else {
        return 0;
    };
    let rest = &json_body[idx + "\"idMal\"".len()..];
    let Some(colon) = rest.find(':') else {
        return 0;
    };
    let after_colon = rest[colon + 1..].trim_start();
    let digits: String = after_colon
        .chars()
        .take_while(|c| c.is_ascii_digit())
        .collect();
    digits.parse::<i64>().unwrap_or(0)
}

fn find_balanced_object_end(s: &str, open_idx: usize) -> Option<usize> {
    let bytes = s.as_bytes();
    let mut depth = 0i32;
    let mut in_str = false;
    let mut escaped = false;
    for (i, &b) in bytes.iter().enumerate().skip(open_idx) {
        if escaped {
            escaped = false;
            continue;
        }
        if in_str {
            if b == b'\\' {
                escaped = true;
            } else if b == b'"' {
                in_str = false;
            }
            continue;
        }
        if b == b'"' {
            in_str = true;
        } else if b == b'{' {
            depth += 1;
        } else if b == b'}' {
            depth -= 1;
            if depth == 0 {
                return Some(i + 1);
            }
        }
    }
    None
}

fn extract_json_number<'a>(haystack: &'a str, key: &str) -> Option<&'a str> {
    let idx = haystack.find(key)?;
    let rest = &haystack[idx + key.len()..];
    let colon = rest.find(':')?;
    let val = rest[colon + 1..].trim_start();
    let len = val
        .bytes()
        .take_while(|b| b.is_ascii_digit() || *b == b'.' || *b == b'-' || *b == b'+')
        .count();
    if len > 0 {
        let candidate = &val[..len];
        if candidate.parse::<f64>().is_ok() {
            return Some(candidate);
        }
    }
    None
}

fn extract_json_string<'a>(haystack: &'a str, key: &str) -> Option<&'a str> {
    let idx = haystack.find(key)?;
    let rest = &haystack[idx + key.len()..];
    let colon = rest.find(':')?;
    let val = rest[colon + 1..].trim_start();
    let quoted = val.strip_prefix('"')?;
    let end_quote = quoted.find('"')?;
    Some(&quoted[..end_quote])
}

#[cfg(test)]
mod tests {
    use super::*;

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
    }
}
