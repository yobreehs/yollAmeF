package io.github.nexalloy.morphe.youtube.layout.miniplayer

import io.github.nexalloy.FindClassFunc
import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterImmediately
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterWithin
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.RestrictQuery
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.methodCall
import io.github.nexalloy.morphe.newInstance
import io.github.nexalloy.morphe.opcode

/**
 * Draggable miniplayer rect getter, used as the class holder for the horizontal drag hooks.
 */
@RestrictQuery
internal object MiniplayerRectDragFieldsNameFingerprint : Fingerprint(
    filters = listOf(
        opcode(Opcode.IF_GEZ),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Landroid/graphics/Rect;",
            location = MatchAfterImmediately(),
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "width",
            returnType = "I",
            location = MatchAfterImmediately(),
        ),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        opcode(Opcode.NEG_INT, location = MatchAfterImmediately()),
        opcode(Opcode.GOTO, location = MatchAfterImmediately()),
        fieldAccess(
            opcode = Opcode.IGET,
            type = "I",
            location = MatchAfterImmediately(),
        ),
    ),
)

/**
 * In 21.47+ the miniplayer controller class is no longer the class of this fingerprint;
 * it is the class that declares the previous-rect field read by the filter above.
 */
private val miniplayerControllerFinder: FindClassFunc = {
    val field = MiniplayerRectDragFieldsNameFingerprint.match()
        .instructionMatches[1].instruction.fieldRef!!
    val controllerDescriptor = field.descriptor.substringBefore("->")
    findClass {
        matcher {
            descriptor = controllerDescriptor
        }
    }.single()
}

/**
 * The method that repositions the miniplayer with the dragged rect.
 */
internal object MiniplayerHorizontalRepositionFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET,
            definingClass = "Landroid/graphics/Rect;",
            name = "left",
        ),
    ),
) {
    init {
        classFinder = miniplayerControllerFinder
    }
}

/**
 * Offscreen miniplayer bounds handler.
 */
internal object MiniplayerOffscreenHandlerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I", "I", "I", "I"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Landroid/graphics/Rect;"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "set",
            parameters = listOf("I", "I", "I", "I"),
            returnType = "V",
        ),
    ),
) {
    init {
        classFinder = miniplayerControllerFinder
    }
}

/**
 * Offscreen rect validator used when dragging the miniplayer.
 */
@RestrictQuery
internal object MiniplayerOffscreenRectValidatorFingerprint : Fingerprint(
    // Private in 21.44+, public before that.
    parameters = listOf("I", "I", "I"),
    filters = listOf(
        opcode(Opcode.IGET_OBJECT),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Landroid/graphics/Rect;",
            location = MatchAfterImmediately(),
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "centerX",
            returnType = "I",
            location = MatchAfterImmediately(),
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "centerY",
            returnType = "I",
            location = MatchAfterWithin(3),
        ),
        newInstance(type = "Landroid/graphics/Point;", location = MatchAfterWithin(3)),
    ),
)

/**
 * The watch layout that intercepts touch events to detect the offscreen miniplayer button press.
 */
internal object NextGenWatchLayoutOnInterceptTouchEventFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;",
    name = "onInterceptTouchEvent",
    parameters = listOf("Landroid/view/MotionEvent;"),
)

/**
 * The previous drag rect field of [MiniplayerRectDragFieldsNameFingerprint], read to block
 * offscreen repositioning.
 */
val miniplayerPreviousRectField = findFieldDirect {
    val match = MiniplayerRectDragFieldsNameFingerprint.instructionMatches[1]
    match.instruction.fieldRef ?: error("Miniplayer previous rect field not found")
}