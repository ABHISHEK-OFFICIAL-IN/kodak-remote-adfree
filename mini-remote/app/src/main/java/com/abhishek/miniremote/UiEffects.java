package com.abhishek.miniremote;

import android.app.Activity;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;

/**
 * Lightweight UI-only feedback: pre-generated click sound + 20 ms haptic.
 * No animations or tone hardware — instant response, contains no IR logic.
 */
final class UiEffects {

    private final SoundPool sounds;
    private final int clickId;
    private final Vibrator vibrator;

    UiEffects(Activity activity) {
        SoundPool pool = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        this.sounds = pool;
        this.clickId = pool.load(activity, R.raw.click, 1);
        this.vibrator = (Vibrator) activity.getSystemService(Context.VIBRATOR_SERVICE);
    }

    void play(View button) {
        try {
            sounds.play(clickId, 0.5f, 0.5f, 1, 0, 1.0f);
        } catch (RuntimeException ignored) {
            // Sound is cosmetic — never block the IR send.
        }

        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(20);
            }
        }
    }

    void release() {
        try {
            sounds.release();
        } catch (RuntimeException ignored) {
            // Nothing to do.
        }
    }
}
