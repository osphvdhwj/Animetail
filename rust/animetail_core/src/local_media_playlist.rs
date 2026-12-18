//! Canonical validation and normalization for locally saved media playlists.
//! Android URI encoding remains opaque here; Rust owns structure, limits and deduplication.

pub const MAX_PLAYLISTS: usize = 50;
pub const MAX_ITEMS_PER_PLAYLIST: usize = 500;

/// Trims a playlist name, removes control characters and caps it at 64 Unicode scalar values.
pub fn normalize_playlist_name(name: &str) -> String {
    name.chars()
        .filter(|character| !character.is_control())
        .take(64)
        .collect::<String>()
        .trim()
        .to_owned()
}

/// Keeps URI order stable while removing empty and duplicate entries.
pub fn ordered_unique_uris(uris: &[String]) -> Vec<String> {
    let mut result: Vec<String> = Vec::with_capacity(uris.len().min(MAX_ITEMS_PER_PLAYLIST));
    for uri in uris {
        if result.len() >= MAX_ITEMS_PER_PLAYLIST { break; }
        if !uri.is_empty() && !result.iter().any(|existing| existing == uri) {
            result.push(uri.clone());
        }
    }
    result
}

/// Removes a queue item by its current zero-based position.
pub fn remove_queue_item(uris: &[String], index: usize) -> Vec<String> {
    let mut result = ordered_unique_uris(uris);
    if index < result.len() { result.remove(index); }
    result
}

/// Moves a queue item to a target zero-based position, clamped to the queue bounds.
pub fn move_queue_item(uris: &[String], from: usize, to: usize) -> Vec<String> {
    let mut result = ordered_unique_uris(uris);
    if from >= result.len() || result.is_empty() { return result; }
    let item = result.remove(from);
    result.insert(to.min(result.len()), item);
    result
}

/// Normalizes the existing pipe/semicolon/comma wire format without decoding Android URI tokens.
pub fn normalize(encoded: &str) -> String {
    let mut playlists: Vec<(String, Vec<(String, String)>)> = Vec::new();
    for line in encoded.lines() {
        if playlists.len() >= MAX_PLAYLISTS { break; }
        let Some((name, entries)) = line.split_once('|') else { continue; };
        if name.trim().is_empty() { continue; }
        let mut items: Vec<(String, String)> = Vec::new();
        for entry in entries.split(';') {
            if items.len() >= MAX_ITEMS_PER_PLAYLIST { break; }
            let Some((uri, title)) = entry.split_once(',') else { continue; };
            if uri.is_empty() || title.is_empty() || items.iter().any(|(existing, _)| existing == uri) { continue; }
            items.push((uri.to_owned(), title.to_owned()));
        }
        if items.is_empty() { continue; }
        if let Some(existing) = playlists.iter_mut().find(|(existing, _)| existing.eq_ignore_ascii_case(name)) {
            existing.0 = name.to_owned();
            existing.1 = items;
        } else {
            playlists.push((name.to_owned(), items));
        }
    }
    playlists.into_iter().map(|(name, items)| {
        let encoded_items = items.into_iter().map(|(uri, title)| format!("{uri},{title}")).collect::<Vec<_>>().join(";");
        format!("{name}|{encoded_items}")
    }).collect::<Vec<_>>().join("\n")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn playlist_names_are_trimmed_sanitized_and_limited() {
        assert_eq!(normalize_playlist_name("  My Playlist  "), "My Playlist");
        assert_eq!(normalize_playlist_name("A\nB"), "AB");
        assert_eq!(normalize_playlist_name(&"x".repeat(80)).len(), 64);
    }

    #[test]
    fn queue_keeps_first_occurrence_order() {
        let input = vec!["b".to_owned(), "a".to_owned(), "b".to_owned(), String::new()];
        assert_eq!(ordered_unique_uris(&input), vec!["b", "a"]);
    }

    #[test]
    fn queue_operations_remove_and_reorder_without_losing_order() {
        let input = vec!["a".to_owned(), "b".to_owned(), "c".to_owned()];
        assert_eq!(remove_queue_item(&input, 1), vec!["a", "c"]);
        assert_eq!(move_queue_item(&input, 0, 2), vec!["b", "c", "a"]);
        assert_eq!(move_queue_item(&input, 9, 0), input);
    }

    #[test]
    fn queue_is_capped_at_playlist_item_limit() {
        let input = (0..(MAX_ITEMS_PER_PLAYLIST + 10)).map(|i| format!("u{i}")).collect::<Vec<_>>();
        assert_eq!(ordered_unique_uris(&input).len(), MAX_ITEMS_PER_PLAYLIST);
    }

    #[test]
    fn removes_malformed_empty_and_duplicate_entries() {
        let input = "List|uri1,title1;uri1,title2;broken;uri2,title2\nEmpty|\ninvalid\n";
        assert_eq!(normalize(input), "List|uri1,title1;uri2,title2");
    }

    #[test]
    fn caps_playlist_and_item_counts() {
        let items = (0..510).map(|i| format!("u{i},t{i}")).collect::<Vec<_>>().join(";");
        let input = format!("P|{items}");
        assert_eq!(normalize(&input).split(';').count(), MAX_ITEMS_PER_PLAYLIST);
    }

    #[test]
    fn replaces_case_insensitive_duplicate_playlist_names() {
        assert_eq!(normalize("Watch|a,A\nwatch|b,B"), "watch|b,B");
    }
}
