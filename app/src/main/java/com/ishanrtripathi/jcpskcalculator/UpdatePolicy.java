package com.ishanrtripathi.jcpskcalculator;

/**
 * Pure decision rules for the self-hosted update channel (APK downloaded from GitHub Releases).
 *
 * - A newer MAJOR version (e.g. 2.x -> 3.0) is always mandatory.
 * - A newer MINOR/patch version (e.g. 2.0 -> 2.1) is optional, but the user may skip up to
 *   MAX_SKIPPED_RELEASES releases. After that, the next release becomes mandatory.
 */
public final class UpdatePolicy {

    public enum Decision { NONE, OPTIONAL, MANDATORY }

    public static final int MAX_SKIPPED_RELEASES = 2;

    private UpdatePolicy() {
    }

    /**
     * @param installedCode   BuildConfig.VERSION_CODE of the running app
     * @param installedName   BuildConfig.VERSION_NAME of the running app, e.g. "2.0"
     * @param remoteCode      versionCode published in version.json
     * @param remoteName      versionName published in version.json, e.g. "2.1"
     * @param skippedReleases how many distinct releases the user has already dismissed with "Later"
     */
    public static Decision decide(int installedCode, String installedName,
                                  int remoteCode, String remoteName,
                                  int skippedReleases) {
        if (remoteCode <= installedCode) {
            return Decision.NONE;
        }
        if (majorOf(remoteName) > majorOf(installedName)) {
            return Decision.MANDATORY;
        }
        if (skippedReleases >= MAX_SKIPPED_RELEASES) {
            return Decision.MANDATORY;
        }
        return Decision.OPTIONAL;
    }

    /** Returns the major part of a version name such as "2.1" (2). Unparseable input returns 0. */
    public static int majorOf(String versionName) {
        if (versionName == null) {
            return 0;
        }
        String trimmed = versionName.trim();
        int dot = trimmed.indexOf('.');
        String head = dot < 0 ? trimmed : trimmed.substring(0, dot);
        try {
            return Integer.parseInt(head.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
