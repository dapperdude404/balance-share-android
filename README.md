# Balance Share Android

**Connect. Share. Stay private.**  
Privacy-first, advertisement-free local file sharing for Android. Offline-first. No accounts, no cloud, no analytics.

Built independently under ARYAN SINGH STUDIO based on the Balance Share product blueprint.

## Features (Sprint 1 MVP)
- System file picker for photos, videos, documents, archives, APKs
- Same-LAN TCP transfer between two Android devices
- Explicit receiver approval before any data moves
- Progress reporting
- SHA-256 integrity verification via VerifiedStream
- Manifest validation (size, name sanitization, count limits)
- Cancellation support in primitives
- Minimal permissions (INTERNET + ACCESS_NETWORK_STATE only)
- Cleartext traffic disabled

## Build
- JDK 17
- Android SDK 34+
- Gradle 8.x

```sh
./gradlew assembleDebug
```

## How to use
1. On receiver device: tap **Receive** → starts listening on port 5555
2. On sender device: tap **Send** → select files → enter receiver IP:5555 → **Start send**
3. Receiver shows offer and approves
4. Files stream with checksum verification

## Roadmap
- TLS with public-key pinning + QR pairing
- Full Storage Access Framework destination
- History & multi-file queue
- Wi-Fi Direct / NSD discovery
- Windows companion

## Principles
No advertisements. No forced registration. No hidden background transfers. Files are never used as research data. Explicit user consent for every transfer. Separate from any other apps.

License: MIT (to be formalized). No release until physical-device verification.
