package com.abhishek.miniremote;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;

public class MainActivity extends Activity {

    private static final int POWER_HOLD_MS = 600;
    private static final int REPEAT_FIRST_MS = 500;
    private static final int REPEAT_EVERY_MS = 350;
    private static final int REQ_VOICE_PERMISSION = 42;
    private static final int REQ_SPEECH = 43;

    private ConsumerIrManager irManager;
    private boolean hasEmitter;
    private UiEffects effects;
    private IrSender irSender;
    private SharedPreferences prefs;
    private BrandProfiles.Brand brand;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable repeatRunnable;
    private Runnable powerRunnable;
    private boolean powerFired;

    private View pageRemoteView;
    private View pageNumbersView;
    private View pageSettingsView;
    private View pageBrandView;
    private View pageGuideView;
    private View pageTypeView;
    private View currentPage;

    private TextView txtNumberDisplay;
    private TextView txtRepeatValue;
    private TextView txtCurrentBrand;
    private EditText txtTypeInput;
    private Button brandTestButton;

    private final StringBuilder numberText = new StringBuilder();
    private final ArrayList<Object[]> irBindings = new ArrayList<>();
    private final ArrayList<Object[]> bigTextButtons = new ArrayList<>();
    private final ArrayList<Object[]> brandButtons = new ArrayList<>();
    private final Button[] digitButtons = new Button[10];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("mini_prefs", MODE_PRIVATE);
        brand = BrandProfiles.byKey(prefs.getString("brand", "thomson"));

        pageRemoteView = findViewById(R.id.pageRemote);
        pageNumbersView = findViewById(R.id.pageNumbers);
        pageSettingsView = findViewById(R.id.pageSettings);
        pageBrandView = findViewById(R.id.pageBrand);
        pageGuideView = findViewById(R.id.pageGuide);
        pageTypeView = findViewById(R.id.pageType);
        currentPage = pageRemoteView;

        txtNumberDisplay = findViewById(R.id.txtNumberDisplay);
        txtRepeatValue = findViewById(R.id.txtRepeatValue);
        txtCurrentBrand = findViewById(R.id.txtCurrentBrand);
        txtTypeInput = findViewById(R.id.txtTypeInput);

        effects = new UiEffects(this);
        effects.configure(prefs.getBoolean("sound", true), prefs.getBoolean("haptic", true));
        irSender = new IrSender();

        irManager = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        hasEmitter = irManager != null && irManager.hasIrEmitter();

        TextView status = findViewById(R.id.status);
        status.setText(hasEmitter ? R.string.ir_ready : R.string.ir_missing);
        if (!hasEmitter) {
            findViewById(R.id.statusDot).setBackgroundResource(R.drawable.bg_dot_amber);
        }
        TextView guideStatus = findViewById(R.id.txtGuideStatus);
        guideStatus.setText(hasEmitter
                ? "IR Connected hai — TV ki taraf point karke dabao"
                : "Is phone me IR blaster nahi mila");

        wireRemoteButtons();
        wirePowerButton();
        wireNavigation();
        wireNumbers();
        wireSettings();
        wireBrand();
        wireType();

        txtCurrentBrand.setText(brand.name);
        txtRepeatValue.setText(String.valueOf(getRepeatCount()));
        refreshBrandPage();
        applyBrand();
        applyBigText();

        if (!hasEmitter) {
            showPage(pageGuideView);
        }
    }

    // ------------------------------------------------------------------ wiring

    private void bind(Button button, int command) {
        irBindings.add(new Object[]{button, Integer.valueOf(command)});
    }

    private void addBigText(int buttonId, float baseSp) {
        bigTextButtons.add(new Object[]{(Button) findViewById(buttonId), Float.valueOf(baseSp)});
    }

    private void wireRemoteButtons() {
        wireNormal(R.id.btnMute, BrandProfiles.MUTE);
        wireNormal(R.id.btnApps, BrandProfiles.APPS);
        wireNormal(R.id.btnTvSetup, BrandProfiles.TV_SETTINGS);
        wireNormal(R.id.btnSource, BrandProfiles.SOURCE);
        wireNormal(R.id.btnOk, BrandProfiles.OK);
        wireNormal(R.id.btnBack, BrandProfiles.BACK);
        wireNormal(R.id.btnHome, BrandProfiles.HOME);
        wireNormal(R.id.btnPrime, BrandProfiles.PRIME);
        wireNormal(R.id.btnYouTube, BrandProfiles.YOUTUBE);
        wireNormal(R.id.btnSonyLiv, BrandProfiles.SONYLIV);

        wireRepeatable(R.id.btnVolUp, BrandProfiles.VOL_UP);
        wireRepeatable(R.id.btnVolDown, BrandProfiles.VOL_DOWN);
        wireRepeatable(R.id.btnChUp, BrandProfiles.CH_UP);
        wireRepeatable(R.id.btnChDown, BrandProfiles.CH_DOWN);
        wireRepeatable(R.id.btnUp, BrandProfiles.UP);
        wireRepeatable(R.id.btnDown, BrandProfiles.DOWN);
        wireRepeatable(R.id.btnLeft, BrandProfiles.LEFT);
        wireRepeatable(R.id.btnRight, BrandProfiles.RIGHT);

        addBigText(R.id.btnPrime, 12f);
        addBigText(R.id.btnSource, 11f);
        addBigText(R.id.btnNumbers, 14f);
        addBigText(R.id.btnType, 13f);
        addBigText(R.id.btnMute, 12f);
        addBigText(R.id.btnYouTube, 12f);
        addBigText(R.id.btnSonyLiv, 12f);
        addBigText(R.id.btnTvSetup, 12f);
        addBigText(R.id.btnApps, 12f);
        addBigText(R.id.btnOk, 18f);
    }

    private void wireNormal(int viewId, final int command) {
        Button button = findViewById(viewId);
        bind(button, command);
        button.setOnClickListener(v -> {
            if (command == BrandProfiles.MUTE) {
                effects.playMute(v);
            } else {
                effects.playNormal(v);
            }
            transmitCommand(command);
        });
    }

    private void wireRepeatable(int viewId, final int command) {
        Button button = findViewById(viewId);
        bind(button, command);
        button.setOnTouchListener((v, event) -> {
            if (!hasEmitter) {
                return true;
            }
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.setPressed(true);
                effects.playNormal(v);
                transmitCommand(command);
                repeatRunnable = () -> {
                    transmitCommand(command);
                    mainHandler.postDelayed(repeatRunnable, REPEAT_EVERY_MS);
                };
                mainHandler.postDelayed(repeatRunnable, REPEAT_FIRST_MS);
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                stopRepeat();
                v.setPressed(false);
                return true;
            }
            return true;
        });
    }

    private void stopRepeat() {
        if (repeatRunnable != null) {
            mainHandler.removeCallbacks(repeatRunnable);
            repeatRunnable = null;
        }
    }

    private void wirePowerButton() {
        Button power = findViewById(R.id.btnPower);
        bind(power, BrandProfiles.POWER);
        power.setOnTouchListener((v, event) -> {
            if (!hasEmitter) {
                return true;
            }
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.setPressed(true);
                powerFired = false;
                powerRunnable = () -> {
                    powerFired = true;
                    effects.playPower(v);
                    transmitCommand(BrandProfiles.POWER);
                };
                mainHandler.postDelayed(powerRunnable, POWER_HOLD_MS);
                return true;
            }
            if (action == MotionEvent.ACTION_UP) {
                if (powerRunnable != null) {
                    mainHandler.removeCallbacks(powerRunnable);
                }
                v.setPressed(false);
                if (!powerFired) {
                    Toast.makeText(this, "Power ke liye dabaye rakho (600 ms)", Toast.LENGTH_SHORT).show();
                }
                powerFired = false;
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                if (powerRunnable != null) {
                    mainHandler.removeCallbacks(powerRunnable);
                }
                v.setPressed(false);
                return true;
            }
            return true;
        });
    }

    private void wireNavigation() {
        findViewById(R.id.btnSettings).setOnClickListener(v -> {
            effects.playNormal(v);
            showPage(pageSettingsView);
        });
        findViewById(R.id.statusPill).setOnClickListener(v -> showPage(pageSettingsView));
        findViewById(R.id.btnNumbers).setOnClickListener(v -> {
            effects.playNormal(v);
            showPage(pageNumbersView);
        });
        findViewById(R.id.btnType).setOnClickListener(v -> {
            effects.playNormal(v);
            showPage(pageTypeView);
        });
        findViewById(R.id.btnBackSettings).setOnClickListener(v -> {
            effects.playNormal(v);
            showPage(pageRemoteView);
        });
        findViewById(R.id.btnBackGuide).setOnClickListener(v -> {
            effects.playNormal(v);
            showPage(pageRemoteView);
        });
        findViewById(R.id.btnBackBrand).setOnClickListener(v -> {
            effects.playNormal(v);
            showPage(pageSettingsView);
        });
        findViewById(R.id.btnBackNumbers).setOnClickListener(v -> {
            effects.playNormal(v);
            showPage(pageRemoteView);
        });
        findViewById(R.id.btnBackType).setOnClickListener(v -> {
            effects.playNormal(v);
            showPage(pageRemoteView);
        });
    }

    private void wireNumbers() {
        int[] digitIds = {
                R.id.btnNum1, R.id.btnNum2, R.id.btnNum3,
                R.id.btnNum4, R.id.btnNum5, R.id.btnNum6,
                R.id.btnNum7, R.id.btnNum8, R.id.btnNum9,
                R.id.btnNum0
        };
        for (int pos = 0; pos < digitIds.length; pos++) {
            final int digit = (pos + 1) % 10;
            Button button = findViewById(digitIds[pos]);
            digitButtons[digit] = button;
            addBigTextButton(button, 20f);
            button.setOnClickListener(v -> {
                effects.playNormal(v);
                appendDigit(digit);
                transmitCommand(BrandProfiles.DIGIT_0 + digit);
            });
        }

        Button send = findViewById(R.id.btnNumSend);
        addBigTextButton(send, 14f);
        send.setOnClickListener(v -> {
            effects.playNormal(v);
            sendEnteredNumber();
        });
        findViewById(R.id.btnNumDelete).setOnClickListener(v -> {
            effects.playNormal(v);
            if (numberText.length() > 0) {
                numberText.deleteCharAt(numberText.length() - 1);
                updateNumberDisplay();
            }
        });
        findViewById(R.id.btnNumClear).setOnClickListener(v -> {
            effects.playNormal(v);
            numberText.setLength(0);
            updateNumberDisplay();
        });
    }

    private void addBigTextButton(Button button, float baseSp) {
        bigTextButtons.add(new Object[]{button, Float.valueOf(baseSp)});
    }

    private void appendDigit(int digit) {
        if (numberText.length() < 6) {
            numberText.append((char) ('0' + digit));
            updateNumberDisplay();
        }
    }

    private void updateNumberDisplay() {
        txtNumberDisplay.setText(numberText.length() == 0 ? "—" : numberText.toString());
    }

    private void sendEnteredNumber() {
        if (numberText.length() == 0) {
            Toast.makeText(this, "Pehle number dabao", Toast.LENGTH_SHORT).show();
            return;
        }
        final int[] codes = new int[numberText.length()];
        for (int i = 0; i < numberText.length(); i++) {
            int digit = numberText.charAt(i) - '0';
            codes[i] = brand.codes[BrandProfiles.DIGIT_0 + digit];
            if (codes[i] < 0) {
                Toast.makeText(this, "Is brand ke number codes nahi mile", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        sendCodeSequence(codes);
    }

    private void wireSettings() {
        Switch swSound = findViewById(R.id.swSound);
        Switch swHaptic = findViewById(R.id.swHaptic);
        Switch swBigText = findViewById(R.id.swBigText);
        swSound.setChecked(prefs.getBoolean("sound", true));
        swHaptic.setChecked(prefs.getBoolean("haptic", true));
        swBigText.setChecked(prefs.getBoolean("bigtext", false));

        swSound.setOnCheckedChangeListener((buttonView, checked) -> {
            prefs.edit().putBoolean("sound", checked).apply();
            effects.configure(checked, prefs.getBoolean("haptic", true));
        });
        swHaptic.setOnCheckedChangeListener((buttonView, checked) -> {
            prefs.edit().putBoolean("haptic", checked).apply();
            effects.configure(prefs.getBoolean("sound", true), checked);
        });
        swBigText.setOnCheckedChangeListener((buttonView, checked) -> {
            prefs.edit().putBoolean("bigtext", checked).apply();
            applyBigText();
        });

        findViewById(R.id.btnRepeatMinus).setOnClickListener(v -> {
            effects.playNormal(v);
            setRepeatCount(getRepeatCount() - 1);
        });
        findViewById(R.id.btnRepeatPlus).setOnClickListener(v -> {
            effects.playNormal(v);
            setRepeatCount(getRepeatCount() + 1);
        });
        findViewById(R.id.rowBrand).setOnClickListener(v -> showPage(pageBrandView));
        findViewById(R.id.rowGuide).setOnClickListener(v -> showPage(pageGuideView));
    }

    private void wireBrand() {
        brandTestButton = findViewById(R.id.btnBrandTest);
        addBrandButton(R.id.btnBrandThomson, "thomson");
        addBrandButton(R.id.btnBrandSamsung, "samsung");
        addBrandButton(R.id.btnBrandLg, "lg");
        brandTestButton.setOnClickListener(v -> {
            effects.playPower(v);
            if (transmitCommand(BrandProfiles.POWER)) {
                Toast.makeText(this, "Power bheja — TV check karo", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addBrandButton(int viewId, final String key) {
        Button button = findViewById(viewId);
        brandButtons.add(new Object[]{button, key});
        button.setOnClickListener(v -> {
            effects.playNormal(v);
            selectBrand(key);
        });
    }

    private void selectBrand(String key) {
        brand = BrandProfiles.byKey(key);
        prefs.edit().putString("brand", key).apply();
        txtCurrentBrand.setText(brand.name);
        refreshBrandPage();
        applyBrand();
        Toast.makeText(this, brand.name + " set — ab Test Power dabao", Toast.LENGTH_SHORT).show();
    }

    private void refreshBrandPage() {
        for (Object[] entry : brandButtons) {
            Button button = (Button) entry[0];
            String key = (String) entry[1];
            String label = BrandProfiles.byKey(key).name;
            button.setText(key.equals(brand.key) ? label + "  ✓" : label);
        }
    }

    // ------------------------------------------------------------ typing / voice

    private void wireType() {
        Button send = findViewById(R.id.btnTypeSend);
        addBigTextButton(send, 15f);
        send.setOnClickListener(v -> {
            effects.playNormal(v);
            sendTypedText();
        });

        findViewById(R.id.btnVoice).setOnClickListener(v -> {
            effects.playNormal(v);
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{Manifest.permission.RECORD_AUDIO},
                        REQ_VOICE_PERMISSION);
            } else {
                startVoiceInput();
            }
        });

        wireChip(R.id.btnChipYouTube, "YouTube");
        wireChip(R.id.btnChipPrime, "Prime Video");
        wireChip(R.id.btnChipSony, "SonyLIV");
        wireChip(R.id.btnChipGoogle, "Google");
    }

    private void wireChip(int viewId, final String text) {
        findViewById(viewId).setOnClickListener(v -> {
            effects.playNormal(v);
            txtTypeInput.setText(text);
            txtTypeInput.setSelection(txtTypeInput.length());
        });
    }

    private void startVoiceInput() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Bolo…");
        try {
            startActivityForResult(intent, REQ_SPEECH);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Is phone me voice input nahi mila", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_VOICE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startVoiceInput();
            } else {
                Toast.makeText(this, "Mic permission nahi mili — voice nahi chalega", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String text = results.get(0);
                if (text != null) {
                    if (text.length() > 40) {
                        text = text.substring(0, 40);
                    }
                    txtTypeInput.setText(text);
                    txtTypeInput.setSelection(txtTypeInput.length());
                }
            }
        }
    }

    private void sendTypedText() {
        String raw = txtTypeInput.getText().toString().trim();
        if (raw.isEmpty()) {
            Toast.makeText(this, "Pehle kuch likho", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean allDigits = true;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (!Character.isDigit(c) && c != ' ') {
                allDigits = false;
                break;
            }
        }

        if (allDigits) {
            String digits = raw.replace(" ", "");
            int[] codes = new int[digits.length()];
            for (int i = 0; i < digits.length(); i++) {
                int digit = digits.charAt(i) - '0';
                codes[i] = brand.codes[BrandProfiles.DIGIT_0 + digit];
                if (codes[i] < 0) {
                    Toast.makeText(this, "Is brand ke number codes nahi mile", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            sendCodeSequence(codes);
            return;
        }

        int[] codes = new int[raw.length()];
        int count = 0;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == ' ') {
                continue;
            }
            int code;
            if (Character.isDigit(c)) {
                code = brand.codes[BrandProfiles.DIGIT_0 + (c - '0')];
            } else if (Character.isLetter(c)) {
                code = brand.letterCode(c);
            } else {
                continue;
            }
            if (code < 0) {
                Toast.makeText(this,
                        "Is brand ke letter codes nahi hain — letters TV par D-pad se likho. Number/PIN chalega.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            codes[count++] = code;
        }
        sendCodeSequence(Arrays.copyOf(codes, count));
    }

    private void sendCodeSequence(final int[] codes) {
        if (codes.length == 0) {
            return;
        }
        final int address = brand.address;
        final int repeats = getRepeatCount();
        final int leaderMark = brand.leaderMark;
        final int leaderSpace = brand.leaderSpace;
        irSender.postSequence(() -> {
            for (int code : codes) {
                if (!doTransmit(address, code, repeats, leaderMark, leaderSpace)) {
                    runOnUiThread(() -> Toast.makeText(this, R.string.ir_error, Toast.LENGTH_SHORT).show());
                    break;
                }
                try {
                    Thread.sleep(90);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }

    // ------------------------------------------------------------------ pages

    private void showPage(View page) {
        View[] pages = {pageRemoteView, pageNumbersView, pageSettingsView,
                pageBrandView, pageGuideView, pageTypeView};
        for (View p : pages) {
            p.setVisibility(p == page ? View.VISIBLE : View.GONE);
        }
        currentPage = page;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (currentPage != pageRemoteView) {
            showPage(pageRemoteView);
        } else {
            super.onBackPressed();
        }
    }

    // --------------------------------------------------------------- state utils

    private void applyBrand() {
        for (Object[] binding : irBindings) {
            Button button = (Button) binding[0];
            int command = ((Integer) binding[1]).intValue();
            button.setEnabled(hasEmitter && brand.codes[command] >= 0);
        }
        for (int d = 0; d < 10; d++) {
            if (digitButtons[d] != null) {
                digitButtons[d].setEnabled(hasEmitter && brand.codes[BrandProfiles.DIGIT_0 + d] >= 0);
            }
        }
        if (brandTestButton != null) {
            brandTestButton.setEnabled(hasEmitter);
        }
    }

    private void applyBigText() {
        float multiplier = prefs.getBoolean("bigtext", false) ? 1.35f : 1.0f;
        for (Object[] entry : bigTextButtons) {
            Button button = (Button) entry[0];
            float base = ((Float) entry[1]).floatValue();
            button.setTextSize(base * multiplier);
        }
    }

    private int getRepeatCount() {
        int value = prefs.getInt("repeat", 2);
        return Math.max(1, Math.min(4, value));
    }

    private void setRepeatCount(int value) {
        int clamped = Math.max(1, Math.min(4, value));
        prefs.edit().putInt("repeat", clamped).apply();
        txtRepeatValue.setText(String.valueOf(clamped));
    }

    // ------------------------------------------------------------------- sending

    private boolean transmitCommand(int commandIndex) {
        if (!hasEmitter || irManager == null) {
            Toast.makeText(this, R.string.ir_missing, Toast.LENGTH_SHORT).show();
            return false;
        }
        int code = brand.codes[commandIndex];
        if (code < 0) {
            Toast.makeText(this, "Ye code is brand me nahi hai", Toast.LENGTH_SHORT).show();
            return false;
        }
        final int address = brand.address;
        final int repeats = getRepeatCount();
        final int leaderMark = brand.leaderMark;
        final int leaderSpace = brand.leaderSpace;
        return irSender.post(() -> {
            if (!doTransmit(address, code, repeats, leaderMark, leaderSpace)) {
                runOnUiThread(() -> Toast.makeText(this, R.string.ir_error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private boolean doTransmit(int address, int code, int repeats, int leaderMark, int leaderSpace) {
        try {
            irManager.transmit(
                    NecEncoder.CARRIER_HZ,
                    NecEncoder.frame(address, code, repeats, leaderMark, leaderSpace));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (irSender != null) {
            irSender.shutdown();
        }
        if (effects != null) {
            effects.release();
        }
        super.onDestroy();
    }
}
