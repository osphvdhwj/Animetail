//! JNI boundary for local-media metadata parsing.

use super::*;

#[no_mangle]
pub extern "system" fn Java_eu_kanade_tachiyomi_rust_RustCoreEngine_nativeParseEpubMetadata<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    package_document_xml: JString<'local>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let Some(xml) = extract_jstring(&mut env, &package_document_xml) else {
            return std::ptr::null_mut();
        };
        let Ok(metadata) = crate::local_media::epub_metadata::parse_epub_metadata(&xml) else {
            return std::ptr::null_mut();
        };
        let json = format!(
            "{{\"title\":{},\"author\":{},\"description\":{},\"publisher\":{},\"creator\":{},\"dateEpochMillis\":{}}}",
            json_string(metadata.title.as_deref()),
            json_string(metadata.author.as_deref()),
            json_string(metadata.description.as_deref()),
            json_string(metadata.publisher.as_deref()),
            json_string(metadata.creator.as_deref()),
            metadata.date_epoch_millis.map_or_else(|| "null".to_owned(), |value| value.to_string()),
        );
        env.new_string(json).map(|value| value.into_raw()).unwrap_or(std::ptr::null_mut())
    }))
    .unwrap_or(std::ptr::null_mut())
}

fn json_string(value: Option<&str>) -> String {
    let Some(value) = value else { return "null".to_owned(); };
    let mut output = String::with_capacity(value.len() + 2);
    output.push('"');
    for character in value.chars() {
        match character {
            '"' => output.push_str("\\\""),
            '\\' => output.push_str("\\\\"),
            '\n' => output.push_str("\\n"),
            '\r' => output.push_str("\\r"),
            '\t' => output.push_str("\\t"),
            character if character <= '\u{001f}' => {
                use std::fmt::Write as _;
                let _ = write!(output, "\\u{:04x}", character as u32);
            }
            character => output.push(character),
        }
    }
    output.push('"');
    output
}
