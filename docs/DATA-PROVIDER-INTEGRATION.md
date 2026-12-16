# Data provider integration plan

## Current status

No external catalog or playback provider is connected. The current local repository is demo data for validating layouts. The static APK review did not yield a stable, documented API contract that CART3R can safely consume.

## Required inputs before implementation

For each provider, supply one of:
- official API documentation and a test account/API key issued for this application;
- source code that you own and are allowed to reuse;
- a written integration contract from the service operator.

Required technical details:
- base URL and API version;
- authentication flow and token renewal;
- search, featured, detail, categories, seasons and episode endpoints;
- pagination, locale and image URL behavior;
- playback URL resolution and supported MIME types;
- rate limits, cache rules and error semantics;
- written confirmation that the account/app may consume and display the catalog and playback streams.

Do not send passwords, personal cookies or session tokens in chat. Keep secrets in local properties or an approved secret store.

## Adapter design

Each provider should implement an isolated adapter in Data. Domain models must not expose provider-specific DTOs. Map provider fields into the normalized `Media`, `Season` and `Episode` entities. Use typed errors for unauthorized, expired session, rate limit, unavailable item and network failures.

A provider adapter must include:
- unit tests for DTO mapping;
- contract tests using sanitized fixtures;
- timeout, cancellation and retry policy;
- pagination and duplicate-ID tests;
- cache policy and invalidation tests;
- explicit authorization/error handling.

## Playback boundary

Keep the player implementation separate from provider APIs. A provider resolves a playable session only after the service authorizes the current account and item. Use a supported Android media library for CART3R's own implementation; do not copy proprietary native libraries out of the reference APK. Never bypass DRM or entitlement checks.

## Platform behavior

- Android Mobile: touch controls, portrait/landscape and picture-in-picture only if the selected player and policy support it.
- Android TV: D-pad focus, large controls, remote-friendly player overlays and safe playback lifecycle.
- Desktop: keyboard shortcuts, resizable player and mouse controls.

The three clients share the same catalog/domain model but have platform-specific presentation and player integration.
