#!/usr/bin/env python3
"""
Remove ads and the "Pending Taps (Watch Ad to boost)" click-gate from a
decoded Kodak / Thomson TV Remote APK (apktool output directory).

Usage:
    python3 scripts/patch_ads.py <decoded-apk-dir>

The patch is intentionally narrow: it only rewrites the monetization bridge
and hides the ad UI. IR / Wi-Fi remote behaviour is left untouched.
"""

import pathlib
import sys


def replace_method(path: pathlib.Path, signature: str, locals_count: int, body: list[str]) -> None:
    """Replace the body of one smali method, keeping its original header."""
    text = path.read_text(encoding="utf-8")
    lines = text.splitlines(keepends=True)
    out: list[str] = []
    i = 0
    replaced = False

    while i < len(lines):
        line = lines[i]
        if line.startswith(".method ") and line.strip().endswith(signature):
            header = line
            i += 1
            while i < len(lines) and not lines[i].startswith(".end method"):
                i += 1
            if i >= len(lines):
                raise SystemExit(f"missing .end method for {signature} in {path}")

            out.append(header)
            out.append(f"    .locals {locals_count}\n\n")
            out.extend(f"    {instruction}\n" for instruction in body)
            out.append(".end method\n")
            i += 1
            replaced = True
            continue

        out.append(line)
        i += 1

    if not replaced:
        raise SystemExit(f"method not found: {signature} in {path}")
    path.write_text("".join(out), encoding="utf-8")
    print(f"  patched {path.name}: {signature}")


def patch_smali(decoded: pathlib.Path) -> None:
    # 1. The bridge used by FirstFragment: no ad init, no countdown, no ad show.
    adapter = decoded / "smali/com/thomson9atvremote/AdMonetizationAdapter.smali"
    replace_method(
        adapter,
        "constructor <init>(Landroid/view/View;Landroid/app/Activity;)V",
        0,
        [
            "invoke-direct {p0}, Lcom/thomson9atvremote/MonetizationAdapter;-><init>()V",
            "return-void",
        ],
    )
    replace_method(adapter, "IsActionAllowed()Z", 1, ["const/4 v0, 0x1", "return v0"])
    replace_method(adapter, "RegisterAction()V", 0, ["return-void"])

    # 2. Belt and braces: neutralise the ad helper itself so no code path can
    #    initialise AdMob, load an interstitial, count taps or write CLICKS.
    helper = decoded / "smali/com/thomson9atvremote/InterstitialAdHelper.smali"
    for signature in (
        "InitAds(Landroid/view/View;Landroid/app/Activity;)V",
        "ShowAd()V",
        "Show(Landroid/app/Activity;Lcom/thomson9atvremote/RewardHelperCallback;)V",
        "Init()V",
        "setClicksPending(I)V",
        "lambda$InitAds$1(Landroid/view/View;)V",
    ):
        replace_method(helper, signature, 0, ["return-void"])
    replace_method(helper, "IsActionAllowed()Z", 1, ["const/4 v0, 0x1", "return v0"])


def patch_layout(decoded: pathlib.Path) -> None:
    layout = decoded / "res/layout/fragment_remote.xml"
    text = layout.read_text(encoding="utf-8")

    old_adcontainer = (
        '<LinearLayout android:orientation="vertical" android:id="@id/adcontainer" '
        'android:layout_width="fill_parent" android:layout_height="60.0dip" '
        'app:layout_constraintTop_toTopOf="parent" />'
    )
    new_adcontainer = (
        '<LinearLayout android:orientation="vertical" android:id="@id/adcontainer" '
        'android:layout_width="fill_parent" android:layout_height="0.0dip" '
        'android:visibility="gone" app:layout_constraintTop_toTopOf="parent" />'
    )
    if old_adcontainer not in text:
        raise SystemExit(f"adcontainer view not found in {layout}")
    text = text.replace(old_adcontainer, new_adcontainer)

    old_button = (
        '<Button android:id="@id/watchAd" android:layout_width="wrap_content" '
        'android:layout_height="wrap_content" android:text="Watch Ad" '
        'android:layout_weight="1.0" />'
    )
    new_button = (
        '<Button android:id="@id/watchAd" android:layout_width="wrap_content" '
        'android:layout_height="wrap_content" android:text="Watch Ad" '
        'android:visibility="gone" android:layout_weight="1.0" />'
    )
    if old_button not in text:
        raise SystemExit(f"watchAd button not found in {layout}")
    text = text.replace(old_button, new_button)

    layout.write_text(text, encoding="utf-8")
    print(f"  patched {layout.name}: banner container + Watch Ad button hidden")


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__)
        return 2
    decoded = pathlib.Path(sys.argv[1]).resolve()
    if not (decoded / "smali").is_dir():
        raise SystemExit(f"not a decoded apktool directory: {decoded}")

    print(f"Patching {decoded}")
    patch_smali(decoded)
    patch_layout(decoded)
    print("Done. Ads, tap-gate and ad UI removed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
