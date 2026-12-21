# Mini TV Remote

Chhota, ad-free Android remote jo phone ke **IR blaster** se seedha TV ko command bhejta hai.
Koi Bluetooth, WiFi, internet ya analytics nahi.

## UI / UX (v1.6)
- Premium Dark refined: bada circular D-pad (purple OK ring), 3D raised buttons high-contrast borders ke saath
- **TYPE & SEND page:** bada text box + 🎤 voice likhai (hi-IN) + quick chips; "POINT AT TV → SEND" dabane par
  IR se bhejta hai — digits/PIN sequence me, letters sirf tab jab brand ke letter codes hon
  (Thomson par letters ke verified code nahi hain, isliye saaf toast aata hai, galat code nahi jata)
- **10 fixes:** number pad page (0–9 + SEND), press-and-hold repeat (Vol/CH/d-pad),
  asli App Settings (sound/vibration/bada-text/repeat 1–4; gear ab yahi kholta hai, TV Settings code "TV SETUP" button par),
  brand select (Thomson/Kodak, Samsung, LG) + Test Power, IR Guide page,
  CH pill right side, alag feedback sounds (tick/mute/power) + Power 600 ms hold protection,
  fully responsive layout (bina scroll), TalkBack labels + 48dp targets,
  background IR thread queue cap 2 (tez taps par no lag)
- Note: Thomson/Kodak ke number/CH code public verified nahi mile — us brand par woh buttons
  saaf toast dikhayenge; LG/Samsung verified tables se un par number/CH chalega (Samsung par pehle Test karein)
- NEC codes aur `NecEncoder` frame format wahi hai; Samsung ke liye short-leader variant add kiya gaya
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
