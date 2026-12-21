package com.abhishek.miniremote;

import android.app.Activity;
import android.content.Context;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int ADDRESS = 0x01;
    private static final int REPEATS = 2;

    private static final int[][] BUTTONS = {
            {R.id.btnPower, 0x8A},
            {R.id.btnMute, 0xB2},
            {R.id.btnApps, 0x38},
            {R.id.btnSettings, 0xD8},
            {R.id.btnSource, 0x3A},
            {R.id.btnLeft, 0xA4},
            {R.id.btnUp, 0x64},
            {R.id.btnRight, 0xE4},
            {R.id.btnDown, 0x14},
            {R.id.btnOk, 0xB0},
            {R.id.btnBack, 0xCA},
            {R.id.btnHome, 0x92},
            {R.id.btnVolUp, 0xBD},
            {R.id.btnVolDown, 0xDD},
            {R.id.btnPrime, 0x8F},
            {R.id.btnYouTube, 0x4F},
            {R.id.btnSonyLiv, 0xCF}
    };

    private ConsumerIrManager irManager;
    private boolean hasEmitter;
    private UiEffects effects;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView status = findViewById(R.id.status);
        effects = new UiEffects(this);
        irManager = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        hasEmitter = irManager != null && irManager.hasIrEmitter();

        status.setText(hasEmitter ? R.string.ir_ready : R.string.ir_missing);
        if (!hasEmitter) {
            findViewById(R.id.statusDot).setBackgroundResource(R.drawable.bg_dot_amber);
        }

        for (int[] entry : BUTTONS) {
            Button button = findViewById(entry[0]);
            button.setEnabled(hasEmitter);
            button.setOnClickListener(v -> {
                effects.play(v);
                transmit(entry[1]);
            });
        }
    }

    @Override
    protected void onDestroy() {
        if (effects != null) {
            effects.release();
        }
        super.onDestroy();
    }

    private void transmit(int command) {
        if (!hasEmitter || irManager == null) {
            Toast.makeText(this, R.string.ir_missing, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            irManager.transmit(
                    NecEncoder.CARRIER_HZ,
                    NecEncoder.frame(ADDRESS, command, REPEATS)
            );
        } catch (Exception e) {
            Toast.makeText(this, R.string.ir_error, Toast.LENGTH_SHORT).show();
        }
    }
}
