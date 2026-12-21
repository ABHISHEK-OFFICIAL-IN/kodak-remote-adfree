# Mini TV Remote

Chhota, ad-free Android remote jo phone ke **IR blaster** se seedha TV ko command bhejta hai.
Koi Bluetooth, WiFi, internet ya analytics nahi.

## UI / UX (v1.4)
- Premium dark design: bada circular D-pad (purple OK ring), power/status/settings top row, back/home row, volume pill
- Buttons par **high-contrast borders + 3D raised effect** (gradient fill, bright stroke, elevation shadow; press par glow + sink)
- Glow sirf press state par — halka aur fast
- Feedback lightweight rakha gaya hai: pre-generated click sound (2 KB wav) + 20 ms haptic, koi animation/tone-generator overhead nahi
- Status prime pill me green dot (IR na ho to amber dot)
- **IR logic unchanged** — `NecEncoder` aur command table wahi hai
- Build phone (Termux) par bhi ho sakta hai: `scripts/build-phone.sh` (aapt2 + javac + D8 + apksigner, sab aarch64)

## Logo (CSS se bana)
[`logo/`](logo/) me logo pure HTML/CSS se design kiya gaya hai (`logo.html` + `logo.css`) aur WeasyPrint se render hokar app ka launcher icon bana hai. UI ka CSS preview bhi wahin hai (`ui-preview.html`).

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
