# APK integration checklist

- [ ] Receive both APK files and record SHA-256 checksums.
- [ ] Identify package IDs, version metadata, SDK levels and declared permissions.
- [ ] Review manifests, exported components and bundled SDK/library metadata.
- [ ] Inspect application behavior and documented network interfaces.
- [ ] Determine whether endpoints are official, documented and authorized for reuse.
- [ ] Do not copy secrets, session cookies, private keys or user credentials.
- [ ] Map source catalog fields into the normalized Media model.
- [ ] Implement isolated provider adapters with rate limits, timeouts and typed errors.
- [ ] Add sanitized contract fixtures and failure-path tests.
- [ ] Validate UI behavior on phone, Android TV and desktop.
- [ ] Verify rights/terms for artwork, metadata and playback.
