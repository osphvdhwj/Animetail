//! Filesystem filename sanitization, MD5 URL hashing, and download directory resolution.

const MAX_FILE_NAME_BYTES: usize = 240;

const MD5_S: [u32; 64] = [
    7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 5, 9, 14, 20, 5, 9, 14, 20, 5, 9,
    14, 20, 5, 9, 14, 20, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 6, 10, 15, 21,
    6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21,
];

const MD5_K: [u32; 64] = [
    0xd76aa478, 0xe8c7b756, 0x242070db, 0xc1bdceee, 0xf57c0faf, 0x4787c62a, 0xa8304613, 0xfd469501,
    0x698098d8, 0x8b44f7af, 0xffff5bb1, 0x895cd7be, 0x6b901122, 0xfd987193, 0xa679438e, 0x49b40821,
    0xf61e2562, 0xc040b340, 0x265e5a51, 0xe9b6c7aa, 0xd62f105d, 0x02441453, 0xd8a1e681, 0xe7d3fbc8,
    0x21e1cde6, 0xc33707d6, 0xf4d50d87, 0x455a14ed, 0xa9e3e905, 0xfcefa3f8, 0x676f02d9, 0x8d2a4c8a,
    0xfffa3942, 0x8771f681, 0x6d9d6122, 0xfde5380c, 0xa4beea44, 0x4bdecfa9, 0xf6bb4b60, 0xbebfbc70,
    0x289b7ec6, 0xeaa127fa, 0xd4ef3085, 0x04881d05, 0xd9d4d039, 0xe6db99e5, 0x1fa27cf8, 0xc4ac5665,
    0xf4292244, 0x432aff97, 0xab9423a7, 0xfc93a039, 0x655b59c3, 0x8f0ccc92, 0xffeff47d, 0x85845dd1,
    0x6fa87e4f, 0xfe2ce6e0, 0xa3014314, 0x4e0811a1, 0xf7537e82, 0xbd3af235, 0x2ad7d2bb, 0xeb86d391,
];

/// Computes the lowercase RFC 1321 MD5 hex digest for `input`.
pub fn md5_hex(input: &[u8]) -> String {
    let mut a0: u32 = 0x6745_2301;
    let mut b0: u32 = 0xefcd_ab89;
    let mut c0: u32 = 0x98ba_dcfe;
    let mut d0: u32 = 0x1032_5476;

    let bit_len = (input.len() as u64).wrapping_mul(8);
    let mut padded = Vec::with_capacity(input.len() + 72);
    padded.extend_from_slice(input);
    padded.push(0x80);
    while padded.len() % 64 != 56 {
        padded.push(0);
    }
    padded.extend_from_slice(&bit_len.to_le_bytes());

    #[allow(clippy::chunks_exact_to_as_chunks)]
    for chunk in padded.chunks_exact(64) {
        let mut m = [0u32; 16];
        #[allow(clippy::chunks_exact_to_as_chunks)]
        for (idx, word) in chunk.chunks_exact(4).enumerate() {
            m[idx] = u32::from_le_bytes([word[0], word[1], word[2], word[3]]);
        }

        let (mut a, mut b, mut c, mut d) = (a0, b0, c0, d0);
        for i in 0..64 {
            let (f, g) = match i {
                0..=15 => ((b & c) | ((!b) & d), i),
                16..=31 => ((d & b) | ((!d) & c), (5 * i + 1) % 16),
                32..=47 => (b ^ c ^ d, (3 * i + 5) % 16),
                _ => (c ^ (b | (!d)), (7 * i) % 16),
            };
            let temp = d;
            d = c;
            c = b;
            let sum = a
                .wrapping_add(f)
                .wrapping_add(MD5_K[i])
                .wrapping_add(m[g]);
            b = b.wrapping_add(sum.rotate_left(MD5_S[i]));
            a = temp;
        }

        a0 = a0.wrapping_add(a);
        b0 = b0.wrapping_add(b);
        c0 = c0.wrapping_add(c);
        d0 = d0.wrapping_add(d);
    }

    let mut out = String::with_capacity(32);
    for word in [a0, b0, c0, d0] {
        for byte in word.to_le_bytes() {
            out.push(hex_nibble(byte >> 4));
            out.push(hex_nibble(byte & 0x0f));
        }
    }
    out
}

/// Returns the first 6 lowercase hex characters of `md5(input)`.
pub fn md5_hex_prefix6(input: &str) -> String {
    let hex = md5_hex(input.as_bytes());
    hex[..6].to_string()
}

fn hex_nibble(n: u8) -> char {
    match n {
        0..=9 => (b'0' + n) as char,
        _ => (b'a' + (n - 10)) as char,
    }
}

fn is_valid_fat_filename_char(c: char) -> bool {
    let code = c as u32;
    if code <= 0x1f || code == 0x7f {
        return false;
    }
    !matches!(c, '"' | '*' | '/' | ':' | '<' | '>' | '?' | '\\' | '|')
}

fn truncate_to_utf8_bytes(s: &str, max_bytes: usize) -> &str {
    if s.len() <= max_bytes {
        return s;
    }
    let mut end = max_bytes;
    while end > 0 && !s.is_char_boundary(end) {
        end -= 1;
    }
    &s[..end]
}

/// Mirrors `DiskUtil.buildValidFilename(origName, maxBytes, disallowNonAscii)`.
pub fn build_valid_filename(orig_name: &str, max_bytes: usize, disallow_non_ascii: bool) -> String {
    let trimmed = orig_name.trim_matches(['.', ' ']);
    if trimmed.is_empty() {
        return "(invalid)".to_string();
    }
    let mut out = String::with_capacity(trimmed.len());
    let mut utf8_buf = [0u8; 4];
    for c in trimmed.chars() {
        if disallow_non_ascii && (c as u32) >= 0x80 {
            let bytes = c.encode_utf8(&mut utf8_buf).as_bytes();
            for &b in bytes {
                out.push(hex_nibble(b >> 4));
                out.push(hex_nibble(b & 0x0f));
            }
        } else if is_valid_fat_filename_char(c) {
            out.push(c);
        } else {
            out.push('_');
        }
    }
    truncate_to_utf8_bytes(&out, max_bytes).to_string()
}

fn build_media_item_dir_name(
    item_name: &str,
    scanlator: Option<&str>,
    item_url: &str,
    empty_fallback: &str,
    include_hash: bool,
    disallow_non_ascii: bool,
) -> String {
    let sanitized = if item_name.trim().is_empty() {
        empty_fallback
    } else {
        item_name
    };
    let combined = match scanlator {
        Some(s) if !s.trim().is_empty() => format!("{s}_{sanitized}"),
        _ => sanitized.to_string(),
    };
    let mut dir_name = build_valid_filename(&combined, MAX_FILE_NAME_BYTES - 11, disallow_non_ascii);
    if include_hash {
        dir_name.push('_');
        dir_name.push_str(&md5_hex_prefix6(item_url));
    }
    dir_name
}

/// Computes `AnimeDownloadProvider.getEpisodeDirName`.
pub fn get_episode_dir_name(
    episode_name: &str,
    scanlator: Option<&str>,
    episode_url: &str,
    include_hash: bool,
    disallow_non_ascii: bool,
) -> String {
    build_media_item_dir_name(
        episode_name,
        scanlator,
        episode_url,
        "Episode",
        include_hash,
        disallow_non_ascii,
    )
}

/// Computes `AnimeDownloadProvider.getValidEpisodeDirNames`.
pub fn get_valid_episode_dir_names(
    episode_name: &str,
    scanlator: Option<&str>,
    episode_url: &str,
    include_hash: bool,
    disallow_non_ascii: bool,
) -> Vec<String> {
    let sanitized = if episode_name.trim().is_empty() {
        "Episode"
    } else {
        episode_name
    };
    let v1_input = match scanlator {
        Some(s) if !s.trim().is_empty() => format!("{s}_{sanitized}"),
        _ => sanitized.to_string(),
    };
    let episode_name_v1 = build_valid_filename(&v1_input, MAX_FILE_NAME_BYTES, false);

    let old_input = match scanlator {
        Some(s) => format!("{s}_{episode_name}"),
        None => episode_name.to_string(),
    };
    let old_episode_name = build_valid_filename(&old_input, MAX_FILE_NAME_BYTES, false);

    vec![
        get_episode_dir_name(episode_name, scanlator, episode_url, include_hash, disallow_non_ascii),
        episode_name_v1,
        old_episode_name,
        get_episode_dir_name(episode_name, scanlator, episode_url, include_hash, !disallow_non_ascii),
        get_episode_dir_name(episode_name, scanlator, episode_url, !include_hash, disallow_non_ascii),
        get_episode_dir_name(episode_name, scanlator, episode_url, !include_hash, !disallow_non_ascii),
    ]
}

/// Computes `MangaDownloadProvider.getChapterDirName`.
pub fn get_chapter_dir_name(
    chapter_name: &str,
    scanlator: Option<&str>,
    chapter_url: &str,
    include_hash: bool,
    disallow_non_ascii: bool,
) -> String {
    build_media_item_dir_name(
        chapter_name,
        scanlator,
        chapter_url,
        "Chapter",
        include_hash,
        disallow_non_ascii,
    )
}

/// Computes `MangaDownloadProvider.getValidChapterDirNames`.
pub fn get_valid_chapter_dir_names(
    chapter_name: &str,
    scanlator: Option<&str>,
    chapter_url: &str,
    include_hash: bool,
    disallow_non_ascii: bool,
) -> Vec<String> {
    let primary = get_chapter_dir_name(
        chapter_name,
        scanlator,
        chapter_url,
        include_hash,
        disallow_non_ascii,
    );
    let sanitized = if chapter_name.trim().is_empty() {
        "Chapter"
    } else {
        chapter_name
    };
    let v1_input = match scanlator {
        Some(s) if !s.trim().is_empty() => format!("{s}_{sanitized}"),
        _ => sanitized.to_string(),
    };
    let legacy = vec![
        build_valid_filename(&v1_input, MAX_FILE_NAME_BYTES, false),
        get_chapter_dir_name(chapter_name, scanlator, chapter_url, include_hash, !disallow_non_ascii),
        get_chapter_dir_name(chapter_name, scanlator, chapter_url, !include_hash, disallow_non_ascii),
        get_chapter_dir_name(chapter_name, scanlator, chapter_url, !include_hash, !disallow_non_ascii),
    ];

    let mut out = Vec::with_capacity(2 + legacy.len() * 2);
    out.push(primary.to_string());
    out.push(format!("{primary}.cbz"));
    for name in legacy {
        out.push(name.to_string());
        out.push(format!("{name}.cbz"));
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn md5_matches_rfc1321_vectors() {
        assert_eq!(md5_hex(b""), "d41d8cd98f00b204e9800998ecf8427e");
        assert_eq!(md5_hex(b"abc"), "900150983cd24fb0d6963f7d28e17f72");
        assert_eq!(md5_hex_prefix6("abc"), "900150");
    }

    #[test]
    fn build_valid_filename_sanitizes_and_truncates_utf8_safely() {
        assert_eq!(build_valid_filename("  ...  ", 240, false), "(invalid)");
        assert_eq!(
            build_valid_filename("Re:Zero / Ep*1?", 240, false),
            "Re_Zero _ Ep_1_"
        );
        assert_eq!(build_valid_filename("進撃", 240, true), "e980b2e69283");
        // Truncate right on UTF-8 boundary without panicking or splitting multi-byte char
        assert_eq!(build_valid_filename("進撃", 4, false), "進");
    }

    #[test]
    fn episode_and_chapter_dir_names_match_provider_formats() {
        let ep = get_episode_dir_name("Episode 12", Some("SubsPlease"), "https://ep/12", true, false);
        assert!(ep.starts_with("SubsPlease_Episode 12_"));
        assert_eq!(ep.len(), "SubsPlease_Episode 12_".len() + 6);

        let ep_candidates =
            get_valid_episode_dir_names("   ", None, "https://ep/1", true, false);
        assert_eq!(ep_candidates.len(), 6);
        assert!(ep_candidates[0].starts_with("Episode_"));
        assert_eq!(ep_candidates[1], "Episode");
        assert_eq!(ep_candidates[2], "(invalid)");

        let ch_candidates =
            get_valid_chapter_dir_names("Ch. 5", Some("Scan"), "https://ch/5", true, false);
        assert_eq!(ch_candidates.len(), 10);
        assert!(ch_candidates[0].starts_with("Scan_Ch. 5_"));
        assert_eq!(ch_candidates[1], format!("{}.cbz", ch_candidates[0]));
        assert_eq!(ch_candidates[2], "Scan_Ch. 5");
        assert_eq!(ch_candidates[3], "Scan_Ch. 5.cbz");
    }
}
