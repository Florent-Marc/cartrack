package com.example.myapplication.update;

import java.util.regex.Pattern;

final class ReleaseVersion {
    private static final Pattern VERSION =
            Pattern.compile("v?[0-9]{1,9}\\.[0-9]{1,9}(?:\\.[0-9]{1,9})?");

    private ReleaseVersion() {}

    static boolean isNewer(String candidate, String installed) {
        if (!VERSION.matcher(candidate).matches() || !VERSION.matcher(installed).matches()) {
            return false;
        }
        String[] available = candidate.replaceFirst("^v", "").split("\\.");
        String[] current = installed.replaceFirst("^v", "").split("\\.");
        for (int i = 0; i < 3; i++) {
            int comparison = Integer.compare(component(available, i), component(current, i));
            if (comparison != 0) return comparison > 0;
        }
        return false;
    }

    private static int component(String[] version, int index) {
        return index < version.length ? Integer.parseInt(version[index]) : 0;
    }
}
