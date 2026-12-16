# Static APK analysis — CART3R references

Analysis date: 2026-12-16  
Method: static inspection of ZIP/APK structure, binary AndroidManifest.xml, DEX string tables, asset names and native library names. The APKs were not installed or executed. No request was sent to any app backend.

## File fingerprints

| Uploaded file | Size (approx.) | SHA-256 |
|---|---:|---|
| `filmbr_sh_1000-4.0.0.apk` | 58 MB | `eeeafc7304afe095970abe8aad7ea246d6d64a052bf80bd4c4365c8c9af2d802` |
| `Unitv_v4.14.1_1123_15_07_official.apk` | 41 MB | `2c608daef6d6835fea74f99d9395845a581ba41a643377d1b751726d44ddebae` |
| `unitvbox.apk` | 39 MB | `494793752d7002f56c0dcc78dce4dc1f5b355d242f6866a9c1adfc24540607bd` |

## Findings

### 1) `unitvbox.apk` — strongest Android TV reference

- Package: `com.global.unitviptv`
- Version: `4.23.1` (versionCode 42301)
- minSdk: 21; targetSdk: 33; compileSdk: 34
- Declares `android.software.leanback` as optional and touchscreen as optional.
- Main app components include welcome, home, VOD details/category/search, topic, actor details, live, user/account, settings, download and web modules.
- Includes native IJK player libraries: `libijkplayer.so`, `libijkffmpeg.so`, `libijksdl.so` for arm64-v8a and armeabi-v7a.
- Manifest application entry is a SecNeo wrapper (`com.secneo.apkwrapper.AW`), which means the APK is not a clean source project.
- Endpoint templates use runtime placeholders. Static strings alone do not expose a stable, documented base URL or a usable catalog API contract.

Assessment: this is the clearest reference for TV-specific navigation and product areas. It is not a source-code project that can simply be merged into CART3R. The broad interaction model can be independently reimplemented; do not copy its protected code or native binaries.

### 2) `Unitv_v4.14.1_1123_15_07_official.apk` — filename/package mismatch

- Package in manifest: `com.naughty.cinegato`
- Manifest version: `2.1.4` (versionCode 161), not 4.14.1
- minSdk: 23; targetSdk: 36; compileSdk: 36
- Application entry is a SecShell wrapper (`com.SecShell.SecShell.AW`).
- Main activity classes use the `com.gxgx.daqiandy` namespace.
- Contains Media3/ExoPlayer-related classes and local animation/config assets such as `home_brazil.json` and `supplierconfig.json`.
- The manifest package is not `com.global.unitviptv`; the APK itself therefore does not confirm that it is the same UniTV product as `unitvbox.apk`.

Assessment: treat this as an unidentified/rebranded or separate app until its origin is confirmed. It is not being used as a trusted UniTV implementation source. Its manifest does not establish a public catalog or playback API contract.

### 3) `filmbr_sh_1000-4.0.0.apk` — video/short-drama app, not proven film catalog API

- Package: `com.starshort.minishort`
- Version: `4.0.0` (versionCode 40000)
- minSdk: 24; targetSdk: 33; compileSdk: 34
- Declares activities including `ShortTkActivity`, video detail, video search, history, downloads and channel/category screens.
- Contains ExoPlayer-related classes.
- Static strings contain the host `filmbr.i2s1n.com` and an error-image host `filmbr.j9w4.com`. That does not reveal a supported API schema, authentication contract, terms of access or playback authorization.
- Includes a Jiagu/protection native library (`libjiagu_sdk_pp_hlsProtected.so`) and protected HLS-related library names, which limit ordinary static inspection.
- Manifest declares broad permissions including phone state, camera, microphone, overlays, package installation, log access, APN settings and external storage. These are not copied into CART3R.

Assessment: the package/classes point toward short-form video or mini-drama functionality. It may supply useful product requirements, but it is not yet established as a licensed source for a general movies-and-series catalog.

## Security decisions for CART3R

- CART3R keeps minSdk 26 as requested.
- Do not copy the source APK permission lists.
- CART3R defaults to HTTPS-only traffic (`usesCleartextTraffic=false`).
- Do not copy any wrapped code, signing material, tokens, cookies, user IDs or native player binaries.
- Do not bypass DRM, account checks, provider restrictions or paid-access controls.
- Use only documented APIs and playback URLs for which the project owner has permission.

## What static inspection cannot prove

This review does not show the running UI, live network requests, server responses, account flows, entitlements, content rights or playback behavior. The APK resources are compiled, and the protected application wrappers prevent treating the package as an original source tree. A screenshot/video of the UniTV screens and an official provider API contract are still needed for a faithful, working implementation.
