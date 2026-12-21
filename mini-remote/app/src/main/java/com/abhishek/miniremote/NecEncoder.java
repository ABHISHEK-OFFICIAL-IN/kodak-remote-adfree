package com.abhishek.miniremote;

/**
 * Builds NEC IR frames: leader, address + inverted address, command +
 * inverted command (MSB first), trailer and repeat frames.
 * The leader timings are parameters so short-leader sets (Samsung) work too.
 */
final class NecEncoder {

    static final int CARRIER_HZ = 38000;

    private static final int HDR_MARK = 9000;
    private static final int HDR_SPACE = 4500;
    private static final int BIT_MARK_ZERO = 562;
    private static final int BIT_MARK_ONE = 1687;
    private static final int BIT_SPACE = 562;
    private static final int TRAILER = 562;
    private static final int FRAME_LENGTH = 110000;
    private static final int REPEAT_SPACE = 2250;
    private static final int REPEAT_TRAILER = 98188;

    private NecEncoder() {
    }

    static int[] frame(int address, int command, int repeats) {
        return frame(address, command, repeats, HDR_MARK, HDR_SPACE);
    }

    /** Returns the mark/space pattern in microseconds. */
    static int[] frame(int address, int command, int repeats, int leaderMark, int leaderSpace) {
        int[] bytes = {
                address & 0xFF,
                (~address) & 0xFF,
                command & 0xFF,
                (~command) & 0xFF
        };

        int[] pattern = new int[2 + bytes.length * 16 + 1 + 1 + repeats * 4];
        int i = 0;
        pattern[i++] = leaderMark;
        pattern[i++] = leaderSpace;

        for (int value : bytes) {
            for (int bit = 7; bit >= 0; bit--) {
                pattern[i++] = BIT_SPACE;
                pattern[i++] = ((value >> bit) & 1) != 0 ? BIT_MARK_ONE : BIT_MARK_ZERO;
            }
        }

        pattern[i++] = TRAILER;

        int used = 0;
        for (int j = 0; j < i; j++) {
            used += pattern[j];
        }
        pattern[i++] = Math.max(0, FRAME_LENGTH - used);

        for (int r = 0; r < repeats; r++) {
            pattern[i++] = leaderMark;
            pattern[i++] = REPEAT_SPACE;
            pattern[i++] = BIT_SPACE;
            pattern[i++] = REPEAT_TRAILER;
        }

        return pattern;
    }
}
