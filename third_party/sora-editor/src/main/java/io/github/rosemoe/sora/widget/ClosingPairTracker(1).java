/*
 * Lumen: added to Sora Editor. Distributed under the LGPL-2.1, like the rest of this module.
 */
package io.github.rosemoe.sora.widget;

import java.util.ArrayList;

/**
 * Remembers where the closing characters inserted by auto completion are, so typing one of them
 * can step over it. Closers typed or pasted by the user are never tracked.
 * <p>
 * Positions are char indices and follow every insertion and deletion.
 */
final class ClosingPairTracker {

    private static final String CLOSERS = ")]}\"'";
    private static final int CAPACITY = 64;

    private final ArrayList<Integer> positions = new ArrayList<>();

    static boolean isCloser(char c) {
        return CLOSERS.indexOf(c) >= 0;
    }

    void add(int index, char closer) {
        if (!isCloser(closer)) {
            return;
        }
        if (positions.size() == CAPACITY) {
            positions.remove(0);
        }
        positions.add(index);
    }

    void onInsert(int start, int length) {
        for (int i = 0; i < positions.size(); i++) {
            int position = positions.get(i);
            if (position >= start) {
                positions.set(i, position + length);
            }
        }
    }

    void onDelete(int start, int length) {
        for (int i = positions.size() - 1; i >= 0; i--) {
            int position = positions.get(i);
            if (position >= start + length) {
                positions.set(i, position - length);
            } else if (position >= start) {
                positions.remove(i);
            }
        }
    }

    /** Forgets the closer at {@code index} and reports whether it was tracked. */
    boolean consume(int index) {
        return positions.remove(Integer.valueOf(index));
    }

    boolean contains(int index) {
        return positions.contains(index);
    }

    void clear() {
        positions.clear();
    }
}
