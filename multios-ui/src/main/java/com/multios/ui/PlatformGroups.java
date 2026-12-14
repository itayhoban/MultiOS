package com.multios.ui;

import com.multios.api.PlatformType;

import java.util.List;
import java.util.Objects;

/**
 * Sidebar groupings for {@link PlatformType} values discovered at runtime.
 * Classification uses enum-name tokens only. Launch plans stay inside each plugin.
 */
final class PlatformGroups {

    static final List<String> FILTER_IDS = List.of(
            "ALL",
            "WINDOWS",
            "JAVA",
            "LEGACY",
            "CONSOLES",
            "MOBILE"
    );

    private PlatformGroups() {
    }

    static String displayLabel(String filterId) {
        return switch (filterId) {
            case "ALL" -> "ALL PLATFORMS";
            case "WINDOWS" -> "WINDOWS";
            case "JAVA" -> "JAVA";
            case "LEGACY" -> "LEGACY";
            case "CONSOLES" -> "CONSOLES";
            case "MOBILE" -> "MOBILE";
            default -> filterId;
        };
    }

    static boolean matches(PlatformType platformType, String filterId) {
        if ("ALL".equals(filterId)) {
            return true;
        }
        return groupKey(platformType).equals(filterId);
    }

    /**
     * @return one of WINDOWS, JAVA, LEGACY, CONSOLES, MOBILE, or OTHER
     */
    static String groupKey(PlatformType platformType) {
        String name = Objects.requireNonNull(platformType, "platformType must not be null").name();
        if (name.startsWith("JAVA")) {
            return "JAVA";
        }
        if (containsToken(name, "ANDROID", "IOS", "MOBILE")) {
            return "MOBILE";
        }
        if (containsToken(name, "PLAYSTATION", "NINTENDO", "XBOX", "CONSOLE", "SWITCH")) {
            return "CONSOLES";
        }
        if (containsToken(name, "98", "DOS", "LEGACY", "RETRO")) {
            return "LEGACY";
        }
        if (name.startsWith("WINDOWS") || containsToken(name, "WIN32", "WIN64")) {
            return "WINDOWS";
        }
        return "OTHER";
    }

    private static boolean containsToken(String name, String... tokens) {
        for (String token : tokens) {
            if (name.contains(token)) {
                return true;
            }
        }
        return false;
    }
}
