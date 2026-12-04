package com.ishanrtripathi.jcpskcalculator;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PlayUpdatePolicyTest {

    @Test
    public void highPriorityUpdateForcesImmediate() {
        assertTrue(PlayUpdateManager.shouldForceImmediate(4, null));
        assertTrue(PlayUpdateManager.shouldForceImmediate(5, 0));
    }

    @Test
    public void staleUpdateForcesImmediate() {
        assertTrue(PlayUpdateManager.shouldForceImmediate(1, 7));
        assertTrue(PlayUpdateManager.shouldForceImmediate(0, 14));
    }

    @Test
    public void normalRecentUpdateUsesFlexible() {
        assertFalse(PlayUpdateManager.shouldForceImmediate(0, null));
        assertFalse(PlayUpdateManager.shouldForceImmediate(3, 6));
    }
}
