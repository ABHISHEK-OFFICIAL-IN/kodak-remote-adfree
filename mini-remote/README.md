# Mini TV Remote

Chhota, ad-free Android remote jo phone ke **IR blaster** se seedha TV ko command bhejta hai.
Koi Bluetooth, WiFi, internet ya analytics nahi.

## UI / UX (v1.1)
- Neon cyan glass theme: dark gradient background, glass card, cyan glow
- Power red glow, app shortcuts violet glow, navigation/volume cyan
- Press feedback: button scale + glow halo + 30 ms haptic + short generated click tone
- Status pill with pulsing dot and signal-wave animation
- **IR logic unchanged** — `NecEncoder` aur command table wahi hai

## Button codes

Sab NEC, carrier **38 kHz**, address `0x01`, 2 repeat frames (asli Thomson/Kodak remote se copy kiye gaye):

| Button | Code | Button | Code |
|---|---|---|---|
| Power | `8A` | OK | `B0` |
| Mute | `B2` | Back | `CA` |
| Apps | `38` | Home | `92` |
| Settings | `D8` | Vol+ | `BD` |
| Source | `3A` | Vol− | `DD` |
| Left | `A4` | Prime | `8F` |
| Up | `64` | YouTube | `4F` |
| Right | `E4` | SonyLiv | `CF` |
| Down | `14` | | |

Frame: `9000, 4500` → address + `~address` → command + `~command` (LSB-first) → `562` → gap `110000` → repeat ×2.

## Build

Root repo me `.github/workflows/build-mini.yml` har push par ye build karta hai:
Gradle → unsigned APK → zipalign → apksigner → GitHub Release (`mini-v1.X`).

Local (Android SDK + Gradle 8.9 required):

```sh
gradle -p mini-remote assembleRelease
```

Package: `com.abhishek.miniremote` — purane ad-free remote ke saath side-by-side install ho sakta hai.
