#![deny(unsafe_code)]

#[deny(unsafe_code)]
pub mod classify;
#[deny(unsafe_code)]
pub mod chapter;
#[deny(unsafe_code)]
pub mod downloader;
#[deny(unsafe_code)]
pub mod entries;
#[deny(unsafe_code)]
pub mod episode;
// JNI entry points must export stable unmangled symbols. Keep the unsafe-attribute
// allowance scoped to the FFI boundary; the rest of the Rust core remains denied.
#[allow(unsafe_code)]
pub mod jni_bridge;
#[deny(unsafe_code)]
pub mod local_media;
#[deny(unsafe_code)]
pub mod library;
#[deny(unsafe_code)]
pub mod library_search;
#[deny(unsafe_code)]
pub mod main_nav;
#[deny(unsafe_code)]
pub mod migration;
#[deny(unsafe_code)]
pub mod player;
#[deny(unsafe_code)]
pub mod player_engine;
#[deny(unsafe_code)]
pub mod player_engine_hardening;
#[deny(unsafe_code)]
pub mod player_config;
#[deny(unsafe_code)]
pub mod local_media_playlist;
#[deny(unsafe_code)]
pub mod reader;
#[deny(unsafe_code)]
pub mod recognition;
#[deny(unsafe_code)]
pub mod recommend;
#[deny(unsafe_code)]
pub mod search;
#[deny(unsafe_code)]
pub mod startup;
#[deny(unsafe_code)]
pub mod stats;
#[deny(unsafe_code)]
pub mod storage_path;
#[deny(unsafe_code)]
pub mod sync;
#[deny(unsafe_code)]
pub mod title;
#[deny(unsafe_code)]
pub mod track_parse;
#[deny(unsafe_code)]
pub mod track_status;

pub const ENGINE_VERSION: &str = "animetail-rust/0.3.0";
