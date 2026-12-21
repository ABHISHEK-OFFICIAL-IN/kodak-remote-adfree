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
 * Lightweight per-button feedback: distinct generated sounds
 * (tick / mute / power) plus haptic pulses. No animations.
 * Sound and haptic can be switched off from Settings.
 */
final class UiEffects {

    private final SoundPool sounds;
    private final int tickId;
    private final int muteId;
    private final int powerId;
    private final Vibrator vibrator;

    private boolean soundOn = true;
    private boolean hapticOn = true;

    UiEffects(Activity activity) {
        SoundPool pool = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        this.sounds = pool;
        this.tickId = pool.load(activity, R.raw.click, 1);
        this.muteId = pool.load(activity, R.raw.mute, 1);
        this.powerId = pool.load(activity, R.raw.power, 1);
        this.vibrator = (Vibrator) activity.getSystemService(Context.VIBRATOR_SERVICE);
    }

    void configure(boolean sound, boolean haptic) {
        this.soundOn = sound;
        this.hapticOn = haptic;
    }

    void play(View button) {
        playNormal(button);
    }

    void playNormal(View button) {
        play(tickId, 0.5f, 20);
    }

    void playMute(View button) {
        play(muteId, 0.7f, 35);
    }

    void playPower(View button) {
        play(powerId, 0.9f, 120);
    }

    private void play(int soundId, float volume, int vibrateMs) {
        if (soundOn) {
            try {
                sounds.play(soundId, volume, volume, 1, 0, 1.0f);
            } catch (RuntimeException ignored) {
                // Sound is cosmetic — never block the IR send.
            }
        }
        if (hapticOn && vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(vibrateMs, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(vibrateMs);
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
