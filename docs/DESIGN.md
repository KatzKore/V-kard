# V-Kard (`com.katzkore.vkard`) — Architecture & Design Specification

## 1. Understanding Summary

- **What is being built**: An offline-first Android application (`com.katzkore.vkard`, display name **V-Kard**) that lets a user create and richly customize a single digital business card (vCard) and share it via **phone-to-phone NFC tap** using Host Card Emulation (HCE virtual NFC Type 4 Tag), paired with a **QR code fallback** (for iPhones/non-NFC phones) and `.vcf` file export/import.
- **Why it exists**: Android 10+ removed Android Beam, leaving no built-in phone-to-phone vCard tap flow. V-Kard turns the user's phone into an always-available, customizable virtual NFC business card.
- **Who it is for**: Professionals, creators, and everyday Android users who want fast, privacy-first, customizable in-person contact sharing.
- **Key constraints**:
  - Package / application ID starts with `com.katzkore` (`com.katzkore.vkard`).
  - Completely buildable from the CLI in `f:\Personal\V-kard` (without requiring Android Studio), while remaining a standard Android Gradle project that opens and builds cleanly in Android Studio.
  - Rich UI customization studio, generated app logo, and Google Play Store–ready promotional screenshots (`1080×1920`), Feature Graphic (`1024×500`), and Hi-res Icon (`512×512`).
- **Explicit non-goals**:
  - No physical NFC tag/sticker writing or reading (`NfcA`/`Ndef` tag-writer flows).
  - No multi-profile card switching (single active vCard profile only).
  - No cloud accounts, servers, backend sync, or analytics/tracking SDKs.
  - No iOS app build (iPhone receivers are supported via the QR code fallback).

---

## 2. Assumptions & Non-Functional Requirements

1. **Identity & Package**: Application ID `com.katzkore.vkard`, display name `V-Kard`.
2. **Comprehensive vCard 3.0 Fields**: Prefix/First/Middle/Last/Suffix Name, Title/Role, Organization, Department, Multiple Phones (Mobile, Work, Home), Multiple Emails, Website/URLs, Social Links (LinkedIn, GitHub, X/Twitter, Instagram, WhatsApp, custom URL), Physical Address, Birthday, Bio/Note, and optional Avatar/Company Logo.
3. **SDK Versions**: `minSdk = 26` (Android 8.0) and `targetSdk = 34` (matching locally installed `android-34` SDK; Play Store release notes will cover `targetSdk 35` if Play Console enforces API 35 at upload time).
4. **Performance**: Cold start < 1.5s; instant live customization preview; HCE APDU response < 50ms per frame; NFC HCE payload kept compact (avatar thumbnail auto-resized to max `96×96` JPEG, ≤ 10 KB, with toggle).
5. **Privacy & Security**: 100% offline local storage in app-private files/DataStore; `android.permission.INTERNET` omitted completely; `android:requireDeviceUnlock="true"` on the HCE service so contact info is never broadcast while the phone is locked.
6. **Reliability**: Graceful handling when NFC hardware is missing or disabled (clear status banner, 1-tap NFC Settings shortcut, instant QR + `.vcf` fallback).
7. **Code Quality & Formatting**: Explicit multi-line control flow (no compressed single-line `if-else` logic), concise docstrings on public classes/functions, and JVM unit tests covering vCard encoding/parsing, NDEF formatting, and HCE APDU state machine.

---

## 3. Decision Log

| ID | Decision | Alternatives Considered | Rationale |
|----|----------|-------------------------|-----------|
| **D1** | **Native Kotlin + Jetpack Compose + Material 3** (Gradle Kotlin DSL) | Flutter + Kotlin HCE platform channel; Kotlin + XML Views | Direct OS-level `HostApduService` integration without a cross-language bridge, best declarative live UI customization, smallest offline APK (~4–8 MB), and native CLI + Android Studio support. |
| **D2** | **Single-module MVVM** (`domain`, `nfc`, `data`, `ui`) with manual `AppContainer` | Multi-module Gradle setup; Hilt/Koin DI | Keeps build fast and readable with zero DI boilerplate (YAGNI for a single-profile offline app). |
| **D3** | **NFC Forum Type 4 Tag HCE** (`D2760000850101`) + **compact QR fallback** + `.vcf` export | URL-only NDEF; raw unthrottled base64 photo in NDEF/QR | Works 100% offline Android-to-Android (`text/vcard`), caps NFC photo bytes for fast (<0.5s) tap reliability, and keeps QR low-density for iPhones/cameras. |
| **D4** | **Compose Customization Studio + Generated Logo + Emulator/Scripted Play Store Pipeline** | External Figma workflow before coding | Delivers bespoke app icon/adaptive mipmaps and real rendered Play Store screenshots (`1080×1920`, `1024×500`, `512×512`) directly without external account blockers. |

---

## 4. Final Design

### 4.1 Architecture & Package Layout (`com.katzkore.vkard`)
- `domain/`: Pure Kotlin, Android-free business logic (100% JVM unit-testable):
  - `model/VCardProfile.kt`, `model/CardThemeConfig.kt`
  - `vcard/VCardSerializer.kt`, `vcard/VCardParser.kt` (RFC-compliant vCard 3.0 encoding/escaping & size estimator)
  - `nfc/NdefType4Formatter.kt` (NDEF `text/vcard` MIME record + Capability Container `CC` + Type 4 Tag NDEF file bytes)
  - `nfc/Type4TagApduProcessor.kt` (stateless/testable ISO 7816-4 APDU state machine)
- `nfc/`: Android platform bindings:
  - `VCardHostApduService.kt` (`HostApduService` delegating APDUs to `Type4TagApduProcessor` and notifying `NfcSessionBus` on tap events)
  - `NfcStateMonitor.kt` (hardware availability, enabled state, `CardEmulation.setPreferredService` foreground priority)
- `data/`: Offline local persistence:
  - `ProfileRepository.kt` (Jetpack DataStore JSON/Preferences + app-private avatar/logo image storage + `.vcf` SAF import/export helper)
- `ui/`: Jetpack Compose Material 3 screens:
  - **Share Card**: Live interactive flip card (Front = customized card; Back = scannable QR fallback), NFC readiness pulse, tap feedback, and `.vcf` share action.
  - **Edit Info**: Structured sections for all vCard fields + per-field share visibility toggles + `.vcf` import/export.
  - **Customize UI**: Live preview + presets (`Obsidian`, `Aurora`, `Indigo`, `Emerald`, `Sunset`, `Paper`, `Material You`), custom gradient colors/angle, patterns (`None`, `Dots`, `Grid`, `Waves`), font styles (`Sans`, `Serif`, `Mono`, `Rounded`), card layouts (`Classic`, `Minimal`, `Split Banner`, `Executive`, `GlassCard`), corner radius, border glow, avatar shape, logo badge, and app theme (Light/Dark/System).

### 4.2 NFC HCE Protocol (`VCardHostApduService`)
- `apdu_service.xml` declares AID `D2760000850101` (NFC Forum NDEF Tag Application), `android:requireDeviceUnlock="true"`.
- Supported APDU commands:
  - `SELECT` AID `D2760000850101` (`00 A4 04 00 07 D2760000850101 [00]`) → `9000`
  - `SELECT` File `E103` (15-byte Capability Container: T4T v2.0, `MLe=00FF`, `MLc=00FF`, max NDEF size `7FFF`, read-only `00`) → `9000`
  - `SELECT` File `E104` (NDEF file) → `9000`
  - `READ BINARY` (`00 B0 P1 P2 Le`) → returns sliced bytes from CC or `[2-byte big-endian length][NDEF message]` + `9000`, supporting multi-chunk reads (`Le=0x00` treated as `256`, clamped safely to remaining file length).
  - Error status words: `6A82` (file/AID not found), `6B00` (offset out of bounds), `6A86` (bad P1/P2), `6E00` (unsupported CLA), `6D00` (unsupported INS), `6985` (conditions not satisfied / no file selected).

### 4.3 Logo & Google Play Store Asset Pipeline (`store_assets/`)
- Custom **V-Kard** logo generated and converted into Android adaptive launcher icons (`mipmap-anydpi-v26` + `mdpi`–`xxxhdpi` PNGs) + `store_assets/play_icon_512.png`.
- Real screens captured via `adb exec-out screencap -p` from the Android emulator (`android-34`), then composited into:
  - `store_assets/screenshots/` (5–6 Play Store `1080×1920` framed screenshots with feature captions)
  - `store_assets/feature_graphic_1024x500.png`

---

## 5. Key Risks & Mitigations

1. **Physical NFC Tap Cannot Be Simulated on Emulator**: Android Emulator does not emulate RF NFC-to-NFC tap hardware. *Mitigation*: Thoroughly unit-test `Type4TagApduProcessor` against full multi-chunk APDU sequences on JVM, verify UI/QR/export/service registration on the emulator, and validate physical tap using the built APK on a real NFC Android phone.
2. **Gradle Network Sync in Sandboxed Shell**: Initial Gradle dependency download requires network access. *Mitigation*: Run dependency resolution / Gradle sync cleanly and cache dependencies locally (`--offline` works afterwards).
3. **OEM NFC Priority Conflicts (Google Wallet / Payment Apps)**: *Mitigation*: Call `CardEmulation.setPreferredService` while the Share screen is resumed so V-Kard handles foreground NFC taps cleanly.
4. **Google Play `targetSdk` Policy**: Local SDK is `android-34`; if Google Play requires API 35 at submission time, update `compileSdk`/`targetSdk` to `35` (and install `platforms;android-35` via `sdkmanager`) before uploading the final `.aab`.
