package org.lsposed.hiddenapibypass;

/**
 * FemAlloy: compile-time stand-in for the {@code org.lsposed.hiddenapibypass:hiddenapibypass}
 * artifact, which is not published to the Maven repositories this module resolves against.
 *
 * <p>Only {@link #addHiddenApiExemptions(String...)} is used by the extension sources.
 * The real bypass is not required on the Android versions this module targets, so the
 * call is a no-op here; the glass menu code still works through normal reflection.
 */
public final class HiddenApiBypass {

    private HiddenApiBypass() {
    }

    public static boolean addHiddenApiExemptions(String... signaturePrefixes) {
        return true;
    }
}
