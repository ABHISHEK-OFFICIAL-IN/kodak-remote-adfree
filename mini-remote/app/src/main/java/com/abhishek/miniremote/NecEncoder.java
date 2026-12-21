package com.abhishek.miniremote;

/**
 * Builds the exact NEC IR frame used by the original Thomson/Kodak remote:
 * 38 kHz carrier, 9 ms leader, 4.5 ms space, address + inverted address,
 * command + inverted command (LSB first), 562 us trailer and a repeat frame.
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

    /** Returns the mark/space pattern in microseconds. */
    static int[] frame(int address, int command, int repeats) {
        int[] bytes = {
                address & 0xFF,
                (~address) & 0xFF,
                command & 0xFF,
                (~command) & 0xFF
        };

        int[] pattern = new int[2 + bytes.length * 16 + 1 + 1 + repeats * 4];
        int i = 0;
        pattern[i++] = HDR_MARK;
        pattern[i++] = HDR_SPACE;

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
        pattern[i++] = FRAME_LENGTH - used;

        for (int r = 0; r < repeats; r++) {
            pattern[i++] = HDR_MARK;
            pattern[i++] = REPEAT_SPACE;
            pattern[i++] = BIT_SPACE;
            pattern[i++] = REPEAT_TRAILER;
        }

        return pattern;
    }
}
