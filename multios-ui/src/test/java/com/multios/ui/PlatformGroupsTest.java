package com.multios.ui;

import com.multios.api.PlatformType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformGroupsTest {

    @Test
    void groupsKnownPlatformsByNameToken() {
        assertEquals("WINDOWS", PlatformGroups.groupKey(PlatformType.WINDOWS_NATIVE));
        assertEquals("JAVA", PlatformGroups.groupKey(PlatformType.JAVA_8));
        assertEquals("JAVA", PlatformGroups.groupKey(PlatformType.JAVA_21));
        assertEquals("LEGACY", PlatformGroups.groupKey(PlatformType.WINDOWS_98));
        assertEquals("CONSOLES", PlatformGroups.groupKey(PlatformType.PLAYSTATION_2));
        assertEquals("MOBILE", PlatformGroups.groupKey(PlatformType.ANDROID));
        assertEquals("OTHER", PlatformGroups.groupKey(PlatformType.LINUX));
    }

    @Test
    void allFilterIncludesEveryPlatformAndSpecificFiltersStayExclusive() {
        assertTrue(PlatformGroups.matches(PlatformType.LINUX, "ALL"));
        assertTrue(PlatformGroups.matches(PlatformType.WINDOWS_98, "LEGACY"));
        assertFalse(PlatformGroups.matches(PlatformType.WINDOWS_98, "WINDOWS"));
        assertFalse(PlatformGroups.matches(PlatformType.LINUX, "WINDOWS"));
        assertTrue(PlatformGroups.matches(PlatformType.JAVA_21, "JAVA"));
    }
}
