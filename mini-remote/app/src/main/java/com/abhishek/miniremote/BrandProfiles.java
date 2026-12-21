package com.abhishek.miniremote;

import java.util.Arrays;

/**
 * TV brand code sets. Every set is a plain NEC layout:
 * address, ~address, command, ~command at 38 kHz.
 * Codes are looked up by command index; -1 means "not available for this brand".
 */
final class BrandProfiles {

    static final int POWER = 0;
    static final int MUTE = 1;
    static final int APPS = 2;
    static final int TV_SETTINGS = 3;
    static final int SOURCE = 4;
    static final int LEFT = 5;
    static final int RIGHT = 6;
    static final int UP = 7;
    static final int DOWN = 8;
    static final int OK = 9;
    static final int BACK = 10;
    static final int HOME = 11;
    static final int VOL_UP = 12;
    static final int VOL_DOWN = 13;
    static final int PRIME = 14;
    static final int YOUTUBE = 15;
    static final int SONYLIV = 16;
    static final int CH_UP = 17;
    static final int CH_DOWN = 18;
    static final int DIGIT_0 = 19; // digit d command = DIGIT_0 + d
    static final int CODE_COUNT = 29;

    private BrandProfiles() {
    }

    static final class Brand {
        final String key;
        final String name;
        final int address;
        final int leaderMark;
        final int leaderSpace;
        final int[] codes = new int[CODE_COUNT];
        /** Direct letter IR codes a-z; -1 unless a brand set really has them. */
        final int[] letterCodes = new int[26];

        Brand(String key, String name, int address, int leaderMark, int leaderSpace) {
            this.key = key;
            this.name = name;
            this.address = address;
            this.leaderMark = leaderMark;
            this.leaderSpace = leaderSpace;
            Arrays.fill(codes, -1);
            Arrays.fill(letterCodes, -1);
        }

        int letterCode(char c) {
            int index = Character.toLowerCase(c) - 'a';
            return (index >= 0 && index < 26) ? letterCodes[index] : -1;
        }
    }

    static Brand byKey(String key) {
        if ("samsung".equals(key)) {
            return samsung();
        }
        if ("lg".equals(key)) {
            return lg();
        }
        return thomson();
    }

    /** Original Thomson/Kodak set from the scanned app (address 0x01). */
    private static Brand thomson() {
        Brand b = new Brand("thomson", "Thomson / Kodak", 0x01, 9000, 4500);
        b.codes[POWER] = 0x8A;
        b.codes[MUTE] = 0xB2;
        b.codes[APPS] = 0x38;
        b.codes[TV_SETTINGS] = 0xD8;
        b.codes[SOURCE] = 0x3A;
        b.codes[LEFT] = 0xA4;
        b.codes[RIGHT] = 0xE4;
        b.codes[UP] = 0x64;
        b.codes[DOWN] = 0x14;
        b.codes[OK] = 0xB0;
        b.codes[BACK] = 0xCA;
        b.codes[HOME] = 0x92;
        b.codes[VOL_UP] = 0xBD;
        b.codes[VOL_DOWN] = 0xDD;
        b.codes[PRIME] = 0x8F;
        b.codes[YOUTUBE] = 0x4F;
        b.codes[SONYLIV] = 0xCF;
        // Number/CH codes for this exact set are not publicly verified,
        // so they stay -1 (buttons explain this instead of sending a guess).
        return b;
    }

    /** Samsung TV set (address 0x07, short 4.5 ms leader). Test before use. */
    private static Brand samsung() {
        Brand b = new Brand("samsung", "Samsung", 0x07, 4500, 4500);
        b.codes[POWER] = 0x02;
        b.codes[MUTE] = 0x0F;
        b.codes[APPS] = 0x79;
        b.codes[HOME] = 0x79;
        b.codes[TV_SETTINGS] = 0x4F;
        b.codes[SOURCE] = 0x01;
        b.codes[LEFT] = 0x65;
        b.codes[RIGHT] = 0x62;
        b.codes[UP] = 0x60;
        b.codes[DOWN] = 0x61;
        b.codes[OK] = 0x68;
        b.codes[BACK] = 0x58;
        b.codes[VOL_UP] = 0x07;
        b.codes[VOL_DOWN] = 0x0B;
        b.codes[CH_UP] = 0x12;
        b.codes[CH_DOWN] = 0x10;
        int[] digits = {0x11, 0x04, 0x05, 0x06, 0x08, 0x09, 0x0A, 0x0C, 0x0D, 0x0E};
        for (int d = 0; d <= 9; d++) {
            b.codes[DIGIT_0 + d] = digits[d];
        }
        return b;
    }

    /** LG TV set (address 0x20, inverse 0xDF). */
    private static Brand lg() {
        Brand b = new Brand("lg", "LG", 0x20, 9000, 4500);
        b.codes[POWER] = 0x08;
        b.codes[MUTE] = 0x09;
        b.codes[APPS] = 0x7C;
        b.codes[HOME] = 0x7C;
        b.codes[TV_SETTINGS] = 0x43;
        b.codes[SOURCE] = 0x0B;
        b.codes[LEFT] = 0x07;
        b.codes[RIGHT] = 0x06;
        b.codes[UP] = 0x40;
        b.codes[DOWN] = 0x41;
        b.codes[OK] = 0x44;
        b.codes[BACK] = 0x28;
        b.codes[VOL_UP] = 0x02;
        b.codes[VOL_DOWN] = 0x03;
        b.codes[CH_UP] = 0x00;
        b.codes[CH_DOWN] = 0x01;
        b.codes[DIGIT_0 + 0] = 0x10;
        for (int d = 1; d <= 9; d++) {
            b.codes[DIGIT_0 + d] = 0x10 + d;
        }
        return b;
    }
}
