package io.github.nexalloy.morphe.music.misc.backgroundplayback

import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XC_MethodReplacement.returnConstant
import io.github.nexalloy.hookMethod
import io.github.nexalloy.patch

val BackgroundPlayback = patch(
    name = "Remove background playback restrictions",
    description = "Removes restrictions on background playback, including playing kids videos in the background.",
) {
    BackgroundPlaybackDisableFingerprint.hookMethod(XC_MethodReplacement.returnConstant(true))
    // The controller shape changed in 9.50; skip the hook when it cannot be located instead
    // of aborting the whole background playback patch.
    KidsBackgroundPlaybackPolicyControllerFingerprint.memberOrNull?.hookMethod(returnConstant(Unit))
}