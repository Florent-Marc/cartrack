package com.example.myapplication.update;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReleaseVersionTest {
    @Test
    public void comparesNumericComponents() {
        assertTrue(ReleaseVersion.isNewer("v1.10.0", "1.9.9"));
        assertTrue(ReleaseVersion.isNewer("v1.0.1", "1.0"));
        assertTrue(ReleaseVersion.isNewer("v2.0.0", "1.99.99"));
        assertFalse(ReleaseVersion.isNewer("v1.0.10", "1.1.0"));
    }

    @Test
    public void ignoresEquivalentVersionsAndUnsupportedTags() {
        assertFalse(ReleaseVersion.isNewer("v1.0.0", "1.0"));
        assertFalse(ReleaseVersion.isNewer("v2.0.0-rc.1", "1.0"));
        assertFalse(ReleaseVersion.isNewer("release-2", "1.0"));
        assertFalse(ReleaseVersion.isNewer("v9999999999.1.1", "1.0"));
    }
}
