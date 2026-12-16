# Static APK analysis — CART3R references

Analysis date: 2026-12-16  
Method: static inspection of APK ZIP structure, binary AndroidManifest.xml, DEX/resource string tables, asset names and native library names. The APKs were not installed or executed. No request was sent to any app backend.

## File fingerprints

| Uploaded file | Size (approx.) | SHA-256 |
|---|---:|---|
| `filmbr_sh_1000-4.0.0.apk` | 58 MB | `eeeafc7304afe095970abe8aad7ea246d6d64a052bf80bd4c4365c8c9af2d802` |
| `Unitv_v4.14.1_1123_15_07_official.apk` | 41 MB | `2c608daef6d6835fea74f99d9395845a581ba41a643377d1b751726d44ddebae` |
| `unitvbox.apk` | 39 MB | `494793752d7002f56c0dcc78dce4dc1f5b355d242f6866a9c1adfc24540607bd` |

## Findings

### 1) `unitvbox.apk` — confirmed UniTV reference and strongest TV candidate

- Package: `com.global.unitviptv`
- Version: `4.23.1` (versionCode 42301)
- minSdk: 21; targetSdk: 33; compileSdk: 34
- Declares `android.software.leanback` as optional and touchscreen as optional.
- Manifest components include welcome, home, VOD details/category/search, topics, actor details, live, user/account, settings, downloads and web modules.
- Resource strings explicitly identify the product as UniTV and include Movies, Series, search by movie/series/director/actor, watchlist, continue watching, downloads, playback options and Live/channel wording.
- Includes native IJK player libraries: `libijkplayer.so`, `libijkffmpeg.so`, `libijksdl.so` for arm64-v8a and armeabi-v7a.
- Manifest application entry is a SecNeo wrapper (`com.secneo.apkwrapper.AW`), so this is not a clean source project.
- DEX string tables expose internal operation names for home/recommendations, content/name search, genre filters, columns/program details, people and favorites. Playback/auth-related names also appear, alongside server-discovery operations. Some URL templates contain runtime placeholders, and the app references server-load-balancing configuration. Static strings do not expose a stable, documented third-party base URL or a usable public catalog API contract.

Assessment: this is the clearest reference for the UniTV product structure and TV-oriented interaction model. CART3R can independently implement the broad experience (dark streaming layout, content rails, navigation, VOD/search/watchlist/download areas and TV focus behavior). The names of internal API operations are useful for understanding product capabilities, but they are not a public API specification and do not provide the dynamic host, account session, request signing, response schemas or authorization required to consume the service. CART3R does not replay private app sessions or bypass its protections.

### 2) `Unitv_v4.14.1_1123_15_07_official.apk` — filename/package mismatch

- Package in manifest: `com.naughty.cinegato`
- Resource strings identify the product as Cinegato.
- Manifest version: `2.1.4` (versionCode 161), not 4.14.1
- minSdk: 23; targetSdk: 36; compileSdk: 36
- Application entry is a SecShell wrapper (`com.SecShell.SecShell.AW`).
- Main activity classes use the `com.gxgx.daqiandy` namespace.
- Contains Media3/ExoPlayer-related classes and local animation/config assets such as `home_brazil.json` and `supplierconfig.json`.
- The manifest package is not `com.global.unitviptv`; this APK is a separate Cinegato app unless its distributor can prove a rebrand/package relationship.

Assessment: do not use this APK as the UniTV styling or data reference. It can be studied separately, but it is not the same package identity as `unitvbox.apk`.

### 3) `filmbr_sh_1000-4.0.0.apk` — mixed movie/series/video app

- Package: `com.starshort.minishort`
- Version: `4.0.0` (versionCode 40000)
- minSdk: 24; targetSdk: 33; compileSdk: 34
- Declares activities including `ShortTkActivity`, video detail, video search, history, downloads and channel/category screens.
- Resource strings include Movie, TV Series, episodes, movie search, downloads and TV casting. The APK therefore appears to combine short-form/video features with movie/series wording; static metadata alone cannot establish its exact catalog scope.
- Contains ExoPlayer-related classes.
- Static strings contain `https://filmbr.i2s1n.com/` and an error-image host `https://filmbr.j9w4.com/error.png`. No documented catalog route or stable JSON schema was identifiable in the inspected strings. The package also includes protected HLS-related native components. The host by itself does not reveal a supported API schema, authentication contract, access authorization or playback entitlement.
- Includes a Jiagu/protection native library (`libjiagu_sdk_pp_hlsProtected.so`) and protected HLS-related library names, limiting ordinary static inspection.
- Manifest declares broad permissions including phone state, camera, microphone, overlays, package installation, log access, APN settings and external storage. These are not copied into CART3R.

Assessment: FilmBR may be a relevant catalog source, but its actual API and authorization model cannot be established from the static APK. No provider adapter should be written against guessed endpoints.

## UI direction inferred from UniTV

The resource names and strings support these product areas: Home, Movies, Series, Live, search, watchlist, continue watching and downloads. The bundled assets include dark/navy surfaces and blue-accent selectors. CART3R's first UI shell uses an original dark-blue visual system, not copied layouts, logos or proprietary assets. Pixel-level matching still needs reference screenshots or a screen recording.

## Security decisions for CART3R

- CART3R keeps minSdk 26 as requested.
- Do not copy the source APK permission lists.
- CART3R defaults to HTTPS-only traffic (`usesCleartextTraffic=false`).
- Do not copy wrapped code, signing material, tokens, cookies, user IDs or native player binaries.
- Do not bypass DRM, account checks, provider restrictions or paid-access controls.
- Use only documented APIs and playback URLs for which the project owner has permission.

## What static inspection cannot prove

This review does not show the running UI, live network requests, server responses, account flows, entitlements, content rights or playback behavior. The APK resources are compiled and the protected application wrappers prevent treating the packages as original source trees. A provider API contract and permission to integrate it are still needed before connecting real catalog and playback data.


## Practical source conclusion

- **Catalog metadata connected in CART3R:** Cinemeta, using its public catalog and metadata resources. See `docs/DATA-PROVIDER-INTEGRATION.md`.
- **UniTV internal service:** operation names are visible, but the actual service is dynamically resolved and session-dependent. There is no public third-party API contract to implement from these APK bytes alone.
- **FilmBR service:** a host is visible, but a host is not an API schema. No documented public catalog API was found.
- **Playback:** no authorized stream source was identified in either sample. CART3R deliberately does not synthesize stream URLs, reuse extracted sessions, or defeat DRM.
