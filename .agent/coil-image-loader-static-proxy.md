# Coil ImageLoader first-construction audit

## Item 304
Inspected App.newImageLoader, RustCoreEngine.evaluateImageLoaderConfig, DeviceUtil.isLowRamDevice, all cover/background/ChapterCache constructors, TtlDiskCache and source-manager constructors.

Findings:
- ImageLoader is created lazily by Coil on first image request. Its builder registers components/keyers/interceptor and sets memory/decoder/fetcher policies; there is no synchronous image decode, disk-cache warm-up, network request or directory scan in the builder.
- The OkHttp client is captured by callFactoryLazy and is not created until a fetcher needs it.
- Extension managers passed to ExtensionIconFetcher.SourceFactory are wrapped in lazy lambdas.
- Manga/Anime cover and background caches use lazy File directory properties; constructors do not mkdir/list/scan files.
- ChapterCache constructs TtlDiskCache objects and starts cleanup/index warm-up in AppCoroutineScope; TtlDiskCache constructor itself only starts an IO coroutine. Actual directory listing, index reads and deletes happen on Dispatchers.IO.
- Manga/Anime source managers start extension map collection on IO; their constructors do not synchronously scan installed packages.
- RustCoreEngine.evaluateImageLoaderConfig is a small pure native config calculation; DeviceUtil.isLowRamDevice performs one ActivityManager memory query. These are the only synchronous policy calls in the builder and are required to preserve current image sizing/decoding behavior.
- No repeated ImageLoader creation path or synchronous cache scan was found. No code change justified.

Static source proxy: 8/8:
- network client remains lazy;
- extension managers remain lazy;
- cover/background cache paths are lazy;
- ChapterCache warm-up/deletion is dispatched to IO;
- TtlDiskCache constructor does no synchronous file load;
- source-manager extension collection starts on IO;
- Rust image config is pure scalar logic;
- builder performs no synchronous image/network/disk work.

No Coil integration test, first image request trace, StrictMode disk-read check, image decode benchmark or device launch was run.
