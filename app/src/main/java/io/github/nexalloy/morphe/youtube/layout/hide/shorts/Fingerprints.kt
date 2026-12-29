package io.github.nexalloy.morphe.youtube.layout.hide.shorts

import io.github.nexalloy.RequireAppVersion
import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterImmediately
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterWithin
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.literal
import io.github.nexalloy.morphe.methodCall
import io.github.nexalloy.morphe.opcode

internal object ShortsExperimentalPlayerFeatureFlagFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(45677719L)
    )
)


internal object RenderNextUIFeatureFlagFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(45649743L)
    )
)

/**
 * 21.51+ keeps the first tap of a double tap in one of two fields, depending on whether
 * the taps are traced.
 */
@RequireAppVersion(minVersion = "21.51.000")
internal object DoubleTapToLikeLogicFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;"),
    filters = listOf(
        literal(255),
        methodCall("Landroid/view/MotionEvent;->getEventTime()J"),
        methodCall("Ljava/lang/Math;->hypot(DD)D"),
        // If the taps are traced.
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf(),
            returnType = "Z",
            location = MatchAfterWithin(15)
        ),
        // Traced first tap.
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            location = MatchAfterWithin(15)
        ),
        opcode(Opcode.IF_NEZ, location = MatchAfterImmediately()),
        // If there is a first tap that is not traced.
        fieldAccess(
            opcode = Opcode.IGET_BOOLEAN,
            definingClass = "this",
            location = MatchAfterWithin(5)
        ),
        opcode(Opcode.IF_NEZ, location = MatchAfterWithin(5))
    )
)

/**
 * 21.50 and older.
 */
@RequireAppVersion(maxVersion = "21.50.999")
internal object DoubleTapToLikeLogicLegacyFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;"),
    filters = listOf(
        literal(255),
        methodCall("Landroid/view/MotionEvent;->getEventTime()J"),
        methodCall("Ljava/lang/Math;->hypot(DD)D"),
        fieldAccess(
            opcode = Opcode.IGET_BOOLEAN,
            definingClass = "this",
            location = MatchAfterWithin(25)
        ),
        opcode(Opcode.IF_EQZ, location = MatchAfterWithin(5))
    )
)

@get:RequireAppVersion(minVersion = "21.51.000")
val isDoubleTapField = findFieldDirect {
    DoubleTapToLikeLogicFingerprint.instructionMatches[6].instruction.fieldRef!!
}

@get:RequireAppVersion(minVersion = "21.51.000")
val doubleTapTracedField = findFieldDirect {
    DoubleTapToLikeLogicFingerprint.instructionMatches[4].instruction.fieldRef!!
}

@get:RequireAppVersion(maxVersion = "21.50.999")
val isLegacyDoubleTapField = findFieldDirect {
    DoubleTapToLikeLogicLegacyFingerprint.instructionMatches[3].instruction.fieldRef!!
}
