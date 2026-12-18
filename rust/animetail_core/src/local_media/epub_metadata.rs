//! Deterministic EPUB package-document metadata parsing.
//!
//! XML text is normalized like Jsoup's Element.text(): descendant text nodes are
//! joined with spaces and runs of Unicode whitespace are collapsed and trimmed.

use roxmltree::{Document, Node};

const DC_NS: &str = "http://purl.org/dc/elements/1.1/";
const OPF_NS: &str = "http://www.idpf.org/2007/opf";

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct EpubMetadata {
    pub title: Option<String>,
    pub author: Option<String>,
    pub description: Option<String>,
    pub publisher: Option<String>,
    pub creator: Option<String>,
    pub date_epoch_millis: Option<i64>,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum EpubMetadataError {
    MalformedXml(String),
}

impl std::fmt::Display for EpubMetadataError {
    fn fmt(&self, formatter: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        match self {
            Self::MalformedXml(message) => write!(formatter, "Malformed EPUB package XML: {message}"),
        }
    }
}

impl std::error::Error for EpubMetadataError {}

fn normalized_text(node: Node<'_, '_>) -> String {
    let mut raw = String::new();
    for descendant in node.descendants().filter(|candidate| candidate.is_text()) {
        if let Some(value) = descendant.text() {
            if !raw.is_empty() {
                raw.push(' ');
            }
            raw.push_str(value);
        }
    }
    raw.split_whitespace().collect::<Vec<_>>().join(" ")
}

fn first_dc_text(document: &Document<'_>, local_name: &str) -> Option<String> {
    document
        .root()
        .descendants()
        .find(|node| {
            node.is_element()
                && node.tag_name().namespace() == Some(DC_NS)
                && node.tag_name().name() == local_name
        })
        .map(normalized_text)
}

fn modified_date(document: &Document<'_>) -> Option<String> {
    document
        .root()
        .descendants()
        .find(|node| {
            node.is_element()
                && node.tag_name().namespace() == Some(OPF_NS)
                && node.tag_name().name() == "meta"
                && node.attribute("property") == Some("dcterms:modified")
        })
        .map(normalized_text)
}

fn parse_date_epoch_millis(value: &str) -> Option<i64> {
    // Accept the EPUB/ISO-8601 timestamp form with an explicit UTC marker or
    // numeric offset. Fractional seconds are supported to millisecond precision.
    let bytes = value.as_bytes();
    if bytes.len() < 20 || bytes.get(4) != Some(&b'-') || bytes.get(7) != Some(&b'-')
        || bytes.get(10) != Some(&b'T') || bytes.get(13) != Some(&b':')
        || bytes.get(16) != Some(&b':')
    {
        return None;
    }
    let year = parse_digits(bytes, 0, 4)?;
    let month = parse_digits(bytes, 5, 2)?;
    let day = parse_digits(bytes, 8, 2)?;
    let hour = parse_digits(bytes, 11, 2)?;
    let minute = parse_digits(bytes, 14, 2)?;
    let second = parse_digits(bytes, 17, 2)?;
    if !(1..=12).contains(&month) || hour > 23 || minute > 59 || second > 59 {
        return None;
    }
    let days_in_month = match month {
        1 | 3 | 5 | 7 | 8 | 10 | 12 => 31,
        4 | 6 | 9 | 11 => 30,
        2 if is_leap_year(year) => 29,
        2 => 28,
        _ => return None,
    };
    if day == 0 || day > days_in_month {
        return None;
    }

    let mut index = 19;
    let mut millis = 0i64;
    if bytes.get(index) == Some(&b'.') {
        index += 1;
        let start = index;
        while bytes.get(index).is_some_and(u8::is_ascii_digit) {
            index += 1;
        }
        if start == index {
            return None;
        }
        let fraction = &value[start..index];
        let first_three = fraction.chars().take(3).collect::<String>();
        let padded = format!("{first_three:0<3}");
        millis = padded.parse::<i64>().ok()?;
    }

    let offset_seconds: i64 = match bytes.get(index) {
        Some(b'Z') if index + 1 == bytes.len() => 0,
        Some(sign @ (b'+' | b'-')) if index + 6 == bytes.len()
            && bytes.get(index + 3) == Some(&b':') =>
        {
            let offset_hour = parse_digits(bytes, index + 1, 2)?;
            let offset_minute = parse_digits(bytes, index + 4, 2)?;
            if offset_hour > 23 || offset_minute > 59 {
                return None;
            }
            let direction = if *sign == b'+' { 1i64 } else { -1i64 };
            direction * (offset_hour as i64 * 3600 + offset_minute as i64 * 60)
        }
        _ => return None,
    };

    let days = days_from_civil(year as i64, month as i64, day as i64);
    let local_seconds = days.checked_mul(86_400)?
        .checked_add(hour as i64 * 3_600 + minute as i64 * 60 + second as i64)?;
    local_seconds.checked_sub(offset_seconds)?.checked_mul(1_000)?.checked_add(millis)
}

fn parse_digits(bytes: &[u8], start: usize, length: usize) -> Option<u32> {
    let slice = bytes.get(start..start + length)?;
    if !slice.iter().all(u8::is_ascii_digit) {
        return None;
    }
    std::str::from_utf8(slice).ok()?.parse().ok()
}

fn is_leap_year(year: u32) -> bool {
    year.is_multiple_of(4) && (!year.is_multiple_of(100) || year.is_multiple_of(400))
}

// Howard Hinnant's proleptic Gregorian civil-date conversion; result is days
// relative to 1970-01-01.
fn days_from_civil(year: i64, month: i64, day: i64) -> i64 {
    let adjusted_year = year - if month <= 2 { 1 } else { 0 };
    let era = adjusted_year.div_euclid(400);
    let year_of_era = adjusted_year - era * 400;
    let adjusted_month = month + if month > 2 { -3 } else { 9 };
    let day_of_year = (153 * adjusted_month + 2) / 5 + day - 1;
    let day_of_era = year_of_era * 365 + year_of_era / 4 - year_of_era / 100 + day_of_year;
    era * 146_097 + day_of_era - 719_468
}

pub fn parse_epub_metadata(package_document_xml: &str) -> Result<EpubMetadata, EpubMetadataError> {
    let document = Document::parse(package_document_xml)
        .map_err(|error| EpubMetadataError::MalformedXml(error.to_string()))?;
    let title = first_dc_text(&document, "title");
    let creator = first_dc_text(&document, "creator");
    let description = first_dc_text(&document, "description");
    let publisher = first_dc_text(&document, "publisher");
    let date_candidate = first_dc_text(&document, "date").or_else(|| modified_date(&document));

    Ok(EpubMetadata {
        title,
        author: creator.clone(),
        description,
        publisher,
        creator,
        date_epoch_millis: date_candidate.as_deref().and_then(parse_date_epoch_millis),
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    const DC: &str = "http://purl.org/dc/elements/1.1/";
    const OPF: &str = "http://www.idpf.org/2007/opf";

    #[test]
    fn parses_epub2_dc_date() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata><dc:title>Book</dc:title><dc:creator>Ada</dc:creator><dc:date>2023-01-02T03:04:05Z</dc:date></metadata></package>"#);
        let metadata = parse_epub_metadata(&xml).expect("valid fixture");
        assert_eq!(metadata.title.as_deref(), Some("Book"));
        assert_eq!(metadata.author.as_deref(), Some("Ada"));
        assert_eq!(metadata.date_epoch_millis, Some(1_672_628_645_000));
    }

    #[test]
    fn parses_epub3_modified_fallback() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata><dc:title>Book</dc:title><meta property="dcterms:modified">2023-01-02T03:04:05Z</meta></metadata></package>"#);
        assert_eq!(parse_epub_metadata(&xml).expect("valid fixture").date_epoch_millis, Some(1_672_628_645_000));
    }

    #[test]
    fn missing_optional_elements_are_none() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata/></package>"#);
        let metadata = parse_epub_metadata(&xml).expect("valid fixture");
        assert_eq!(metadata.title, None);
        assert_eq!(metadata.creator, None);
        assert_eq!(metadata.publisher, None);
        assert_eq!(metadata.description, None);
    }

    #[test]
    fn publisher_is_available_before_creator_for_scanlator_precedence() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata><dc:creator>Writer</dc:creator><dc:publisher>Publisher</dc:publisher></metadata></package>"#);
        let metadata = parse_epub_metadata(&xml).expect("valid fixture");
        assert_eq!(metadata.publisher.as_deref(), Some("Publisher"));
        assert_eq!(metadata.creator.as_deref(), Some("Writer"));
    }

    #[test]
    fn creator_is_available_when_publisher_is_absent() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata><dc:creator>Writer</dc:creator></metadata></package>"#);
        let metadata = parse_epub_metadata(&xml).expect("valid fixture");
        assert_eq!(metadata.publisher, None);
        assert_eq!(metadata.creator.as_deref(), Some("Writer"));
    }

    #[test]
    fn parses_z_date() {
        assert_eq!(parse_date_epoch_millis("2023-01-02T03:04:05Z"), Some(1_672_628_645_000));
    }

    #[test]
    fn parses_positive_and_negative_offsets() {
        assert_eq!(parse_date_epoch_millis("2023-01-02T03:04:05+05:30"), Some(1_672_608_845_000));
        assert_eq!(parse_date_epoch_millis("2023-01-02T03:04:05-07:00"), Some(1_672_653_845_000));
    }

    #[test]
    fn malformed_xml_is_an_error() {
        assert!(parse_epub_metadata("<package><metadata>").is_err());
    }

    #[test]
    fn supports_default_dc_namespace() {
        let xml = format!(r#"<package xmlns="{OPF}"><metadata xmlns="{DC}"><title>Default namespace</title></metadata></package>"#);
        assert_eq!(parse_epub_metadata(&xml).expect("valid fixture").title.as_deref(), Some("Default namespace"));
    }

    #[test]
    fn decodes_entities_and_preserves_non_ascii_text() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata><dc:title>Caf&#xE9; &amp; 茶</dc:title><dc:description>作者 &amp; illustrateur</dc:description></metadata></package>"#);
        let metadata = parse_epub_metadata(&xml).expect("valid fixture");
        assert_eq!(metadata.title.as_deref(), Some("Café & 茶"));
        assert_eq!(metadata.description.as_deref(), Some("作者 & illustrateur"));
    }

    #[test]
    fn parses_fractional_seconds() {
        assert_eq!(parse_date_epoch_millis("2023-01-02T03:04:05.123Z"), Some(1_672_628_645_123));
    }

    #[test]
    fn preserves_empty_metadata_text_like_jsoup_text() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata><dc:title>   </dc:title></metadata></package>"#);
        assert_eq!(parse_epub_metadata(&xml).expect("valid fixture").title.as_deref(), Some(""));
    }

    #[test]
    fn dc_date_takes_precedence_over_modified_fallback_even_when_invalid() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata><dc:date>invalid</dc:date><meta property="dcterms:modified">2023-01-02T03:04:05Z</meta></metadata></package>"#);
        assert_eq!(parse_epub_metadata(&xml).expect("valid fixture").date_epoch_millis, None);
    }

    #[test]
    fn malformed_or_missing_date_does_not_fail_metadata() {
        let xml = format!(r#"<package xmlns="{OPF}" xmlns:dc="{DC}"><metadata><dc:title>Book</dc:title><dc:date>not a date</dc:date></metadata></package>"#);
        let metadata = parse_epub_metadata(&xml).expect("valid XML");
        assert_eq!(metadata.title.as_deref(), Some("Book"));
        assert_eq!(metadata.date_epoch_millis, None);
    }
}
