package com.abhishek.miniremote;

import android.app.Activity;
import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.TextView;

/**
 * UI-only feedback: short tone, 30 ms haptic, button scale and signal wave.
 * Contains no IR logic — the transmit path stays exactly as it was.
 */
final class UiEffects {

    private final ToneGenerator tone;
    private final Vibrator vibrator;
    private final View wave;
    private final TextView status;

    UiEffects(Activity activity, View wave, TextView status) {
        this.wave = wave;
        this.status = status;

        ToneGenerator generator = null;
        try {
            generator = new ToneGenerator(AudioManager.STREAM_MUSIC, 45);
        } catch (RuntimeException ignored) {
            // Some devices do not allow a tone generator; visuals still work.
        }
        this.tone = generator;
        this.vibrator = (Vibrator) activity.getSystemService(Context.VIBRATOR_SERVICE);
    }

    void play(View button) {
        ScaleAnimation scale = new ScaleAnimation(
                1f, 0.94f, 1f, 0.94f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(80);
        scale.setRepeatCount(1);
        scale.setRepeatMode(Animation.REVERSE);
        button.startAnimation(scale);

        AlphaAnimation waveFade = new AlphaAnimation(0.25f, 1f);
        waveFade.setDuration(150);
        waveFade.setRepeatCount(1);
        waveFade.setRepeatMode(Animation.REVERSE);
        wave.startAnimation(waveFade);

        if (tone != null) {
            try {
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 25);
            } catch (RuntimeException ignored) {
                // Ignore audio failures — feedback is cosmetic.
            }
        }

        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(30);
            }
        }

        CharSequence previous = status.getText();
        status.setText("Sending…");
        status.postDelayed(() -> status.setText(previous), 350);
    }

    void release() {
        if (tone != null) {
            try {
                tone.release();
            } catch (RuntimeException ignored) {
                // Nothing to do.
            }
        }
    }
}
