//! Pure local-media format classification.
//!
//! The Android layer probes the entry and passes only its directory flag,
//! extension, and up-to-eight-byte signature prefix. No filesystem or archive
//! access belongs in this module.

/// Stable discriminator returned across JNI:
/// - 0 = Directory
/// - 1 = ZIP / CBZ
/// - 2 = RAR / CBR
/// - 3 = EPUB
/// - 4 = Unknown
/// - 5 = Other archive extension retained for existing source-local support
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
#[repr(i32)]
pub enum LocalFormatKind {
    Directory = 0,
    Zip = 1,
    Rar = 2,
    Epub = 3,
    Unknown = 4,
    /// Existing .7z/.cb7/.tar/.cbt support maps to Format.Archive in Kotlin.
    OtherArchive = 5,
}

pub struct FormatProbe {
    pub is_directory: bool,
    pub extension: Option<String>,
    pub magic_prefix: Option<Vec<u8>>,
}

/// Classifies a probed local entry using one deterministic decision table.
///
/// A recognized extension is authoritative. Otherwise, ZIP and RAR magic
/// signatures are checked. EPUB is intentionally extension-only because
/// validating its mimetype requires opening the ZIP archive, which stays in Kotlin.
pub fn classify_local_format(probe: &FormatProbe) -> LocalFormatKind {
    if probe.is_directory {
        return LocalFormatKind::Directory;
    }

    if let Some(extension) = probe.extension.as_deref() {
        let extension = extension.trim_start_matches('.');
        if extension.eq_ignore_ascii_case("zip") || extension.eq_ignore_ascii_case("cbz") {
            return LocalFormatKind::Zip;
        }
        if extension.eq_ignore_ascii_case("rar") || extension.eq_ignore_ascii_case("cbr") {
            return LocalFormatKind::Rar;
        }
        if extension.eq_ignore_ascii_case("epub") {
            return LocalFormatKind::Epub;
        }
        if ["7z", "cb7", "tar", "cbt"]
            .iter()
            .any(|supported| extension.eq_ignore_ascii_case(supported))
        {
            return LocalFormatKind::OtherArchive;
        }
    }

    let Some(prefix) = probe.magic_prefix.as_deref() else {
        return LocalFormatKind::Unknown;
    };

    const ZIP_SIGNATURES: [&[u8]; 3] = [b"PK\x03\x04", b"PK\x05\x06", b"PK\x07\x08"];
    if ZIP_SIGNATURES.iter().any(|signature| prefix.starts_with(signature)) {
        return LocalFormatKind::Zip;
    }

    if prefix.starts_with(b"Rar!\x1A\x07\x00") || prefix.starts_with(b"Rar!\x1A\x07\x01\x00") {
        return LocalFormatKind::Rar;
    }

    LocalFormatKind::Unknown
}

#[cfg(test)]
mod tests {
    use super::{classify_local_format, FormatProbe, LocalFormatKind};

    fn probe(extension: Option<&str>, magic_prefix: Option<&[u8]>) -> FormatProbe {
        FormatProbe {
            is_directory: false,
            extension: extension.map(str::to_owned),
            magic_prefix: magic_prefix.map(|bytes| bytes.to_vec()),
        }
    }

    #[test]
    fn directory_wins_over_epub_extension() {
        let probe = FormatProbe {
            is_directory: true,
            extension: Some("epub".to_owned()),
            magic_prefix: Some(b"PK\x03\x04".to_vec()),
        };
        assert_eq!(classify_local_format(&probe), LocalFormatKind::Directory);
    }

    #[test]
    fn uppercase_zip_extension_is_case_insensitive() {
        assert_eq!(classify_local_format(&probe(Some("ZIP"), None)), LocalFormatKind::Zip);
    }

    #[test]
    fn cbz_extension_is_zip() {
        assert_eq!(classify_local_format(&probe(Some("cbz"), None)), LocalFormatKind::Zip);
    }

    #[test]
    fn cbr_extension_is_rar() {
        assert_eq!(classify_local_format(&probe(Some("cbr"), None)), LocalFormatKind::Rar);
    }

    #[test]
    fn epub_extension_is_epub() {
        assert_eq!(classify_local_format(&probe(Some("epub"), None)), LocalFormatKind::Epub);
    }

    #[test]
    fn unknown_extension_falls_back_to_zip_magic() {
        assert_eq!(
            classify_local_format(&probe(Some("bin"), Some(b"PK\x03\x04rest"))),
            LocalFormatKind::Zip
        );
    }

    #[test]
    fn unknown_extension_falls_back_to_rar_v4_magic() {
        assert_eq!(
            classify_local_format(&probe(Some("bin"), Some(b"Rar!\x1A\x07\x00"))),
            LocalFormatKind::Rar
        );
    }

    #[test]
    fn unknown_extension_falls_back_to_rar_v5_magic() {
        assert_eq!(
            classify_local_format(&probe(Some("bin"), Some(b"Rar!\x1A\x07\x01\x00"))),
            LocalFormatKind::Rar
        );
    }

    #[test]
    fn empty_probe_is_unknown() {
        assert_eq!(classify_local_format(&probe(None, None)), LocalFormatKind::Unknown);
    }

    #[test]
    fn unknown_extension_and_non_matching_magic_are_unknown() {
        assert_eq!(
            classify_local_format(&probe(Some("bin"), Some(b"not-archive"))),
            LocalFormatKind::Unknown
        );
    }

    #[test]
    fn legacy_archive_extensions_remain_supported() {
        for extension in ["7z", "cb7", "tar", "cbt"] {
            assert_eq!(
                classify_local_format(&probe(Some(extension), None)),
                LocalFormatKind::OtherArchive
            );
        }
    }
}
