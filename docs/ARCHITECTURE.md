# Architecture & platform strategy

## Shared core, separate shells

The product has three deliverables but one domain model:
- Android Mobile APK: touch-first layouts and compact navigation.
- Android TV APK: Leanback launcher entry, D-pad focus order, large typography and remote-friendly controls.
- Desktop distribution: keyboard/mouse navigation and resizable wide layout.

The Android app detects TV capability for its initial shell. For production, split mobile and TV into product flavors or separate application modules so manifests, onboarding, signing and store delivery can differ without duplicating domain behavior.

## Bounded contexts

- Catalog: media identity, title, type, synopsis, artwork and genres.
- Discovery: search, featured lists and categories.
- Library: favorites and watchlist (planned).
- Playback: playback source resolution, session and player state (planned; only authorized sources).
- Identity: account/session (planned only if the provider contract requires it).

## Provider adapters

Each authorized source should implement a dedicated adapter behind MediaRepository or a narrower provider port. Keep provider DTOs out of Domain. Normalize IDs, image URLs, pagination, errors and language in Data. Add contract tests with sanitized fixtures. Never hardcode private keys or extract/republish credentials.

## UI rules

TV: all interactive elements must be focusable, have visible focused state and follow predictable D-pad order. Avoid touch-only gestures. Mobile: support back navigation, accessibility labels and compact layouts. Desktop: support window resizing, keyboard navigation and hover affordances.

## Current limitations

The demo repository is local seed data only. No provider API is connected until the supplied APKs and legal access conditions are reviewed. Playback, account, favorites persistence, search UI, offline cache and release signing remain implementation tasks.
