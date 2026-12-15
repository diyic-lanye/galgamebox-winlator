package com.winlator.inputcontrols;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ControlsProfileTouchDefaultsTest {
    @Test
    public void newProfileClicksAtTouchpointByDefault() {
        ControlsProfile profile = new ControlsProfile(null, 0);

        assertTrue(profile.isMoveCursorToTouchpoint());

        profile.setMoveCursorToTouchpoint(false);
        assertFalse(profile.isMoveCursorToTouchpoint());
    }
}
