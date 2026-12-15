package com.winlator.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FrameRateCapTest {
    @Test
    public void numericValuesResolveToAtMost35AndKeepLowerLimits() {
        assertEquals(35, FrameRateCap.effective(0));
        assertEquals(35, FrameRateCap.effective(-5));
        assertEquals(24, FrameRateCap.effective(24));
        assertEquals(30, FrameRateCap.effective(30));
        assertEquals(35, FrameRateCap.effective(35));
        assertEquals(35, FrameRateCap.effective(36));
        assertEquals(35, FrameRateCap.effective(60));
        assertEquals(35, FrameRateCap.effective(120));
    }

    @Test
    public void stringValuesResolveMissingAndInvalidTo35() {
        assertEquals("35", FrameRateCap.effective((String)null));
        assertEquals("35", FrameRateCap.effective(""));
        assertEquals("35", FrameRateCap.effective("not-a-number"));
        assertEquals("35", FrameRateCap.effective("0"));
        assertEquals("24", FrameRateCap.effective("24"));
        assertEquals("30", FrameRateCap.effective(" 30 "));
        assertEquals("35", FrameRateCap.effective("60"));
    }
}
