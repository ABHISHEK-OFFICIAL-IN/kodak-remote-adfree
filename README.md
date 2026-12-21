# Kodak / Thomson TV Remote — Ad-free build

यह repository उसी TV remote app का **ad-free mod** है जिसे scan किया गया था।

इसके अलावा [`mini-remote/`](mini-remote/) में एक छोटा, साफ़ IR remote app भी है — सिर्फ़ 17 बटन, बिना किसी विज्ञापन/इंटरनेट अनुमति के।

## क्या बदला है

| Original | Is build |
|---|---|
| हर 10 बटन दबाने के बाद `"Pending Taps (Watch Ad to boost)"` interstitial आता है | `IsActionAllowed()` हमेशा `true`, `RegisterAction()` no-op — कोई ad gate नहीं |
| AdMob banner + interstitial load होते हैं | `InitAds()`, `Init()`, `ShowAd()`, `Show()` no-op — कोई ad network call नहीं |
| "Watch Ad" बटन दिखता है | बटन और banner container layout से छिपाए गए (`visibility="gone"`) |
| `CLICKS` counter SharedPreferences में लिखा जाता है | `setClicksPending()` no-op — कोई counting नहीं |

IR / Wi-Fi remote का असली काम (बटन, IR कोड,_connect, text/key भेजना) **bilkul वैसा ही रखा गया है**।

> IR propagate होने में ~0.1–1s का अंदरूनी cooldown रखा गया है — यह 30 सेकंड वाली restriction नहीं, बल्कि IR signal की reliability के लिए ज़रूरी है।

## Build कैसे होगा

`input/original.apk` repo में है। har push पर `.github/workflows/build.yml` GitHub Actions में चलता है:

1. apktool se APK decode
2. `scripts/patch_ads.py` se smali + layout patch
3. apktool se dobara build
4. zipalign + apksigner se sign
5. APK artifact aur GitHub Release me upload

APK download karne ke liye repo ke **Actions** tab (artifact) ya **Releases** page dekhein.

## Install note

- नया signing key इस्तेमाल होगा → पुराना app **uninstall** करना पड़ेगा (`adb install` से update नहीं होगा)।
- Play Protect / "unknown source" चेतावनी आ सकती है; sideload करते समय allow करना होगा।
- APK मूल app का ही संशोधित रूप है — इसे privately इस्तेमाल करें।

## Local reproduce (optional)

```sh
apktool d -f input/original.apk -o build/decoded
python3 scripts/patch_ads.py build/decoded
apktool b build/decoded -o build/unsigned.apk
```
