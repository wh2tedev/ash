package io.github.rosemoe.sora.widget;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ClosingPairTrackerTest {

    private final ClosingPairTracker tracker = new ClosingPairTracker();

    @Test
    public void closerFollowsTextTypedBeforeIt() {
        tracker.add(1, ')');
        tracker.onInsert(1, 3);
        assertTrue(tracker.consume(4));
        assertFalse(tracker.consume(4));
    }

    @Test
    public void nestedPairsAreSkippedInTurn() {
        tracker.add(1, ')');          // ()
        tracker.onInsert(1, 2);       // ([])
        tracker.add(2, ']');
        assertTrue(tracker.consume(2));
        assertTrue(tracker.consume(3));
    }

    @Test
    public void deletedCloserIsForgotten() {
        tracker.add(5, '}');
        tracker.onDelete(4, 2);
        assertFalse(tracker.consume(4));
        assertFalse(tracker.consume(5));
    }

    @Test
    public void otherCharactersAreIgnored() {
        tracker.add(0, '>');
        assertFalse(tracker.consume(0));
    }
}
