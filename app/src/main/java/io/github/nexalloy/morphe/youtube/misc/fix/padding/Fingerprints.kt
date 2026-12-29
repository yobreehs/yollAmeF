package io.github.nexalloy.morphe.youtube.misc.fix.padding

import io.github.nexalloy.RequireAppVersion
import io.github.nexalloy.SkipTest
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.youtube.interaction.channelsearch.ChannelSearchResultsFragmentOnCreateViewFingerprint
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterImmediately
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterWithin
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.methodCall
import io.github.nexalloy.morphe.opcode

internal object PageBottomMarginFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;", "Z"),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->findFocus()Landroid/view/View;"),
        methodCall(
            smali = "Landroid/view/View;->onCheckIsTextEditor()Z",
            location = MatchAfterWithin(5)
        ),
        fieldAccess(
            opcode = Opcode.IGET,
            definingClass = "Landroid/graphics/Rect;",
            name = "bottom"
        )
    )
)

/**
 * Matches two methods on the supported versions: the feed list and another list wrapper.
 * It is hooked as a list ([PatchExecutor.dexMethodList]) instead of a single method, so the
 * unique-match check of the test harness does not apply.
 */
@SkipTest
@RequireAppVersion(minVersion = "20.26.000")
internal object FeedListPaddingFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "setClipToPadding"
        ),
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "setPadding",
            location = MatchAfterImmediately()
        )
    )
)


/**
 * Sets the bottom padding of the list of a browse page laid out behind the navigation bar,
 * to the navigation bar height plus the bottom window inset, once the window insets are known.
 */
/**
 * 21.51+ sets the bottom padding of the search results list in a method of the search results
 * fragment, with the list as the first parameter.
 */
@RequireAppVersion(minVersion = "21.51.000")
internal object SearchResultsListBottomPaddingFingerprint : Fingerprint(
    classFingerprint = ChannelSearchResultsFragmentOnCreateViewFingerprint,
    returnType = "V",
    parameters = listOf("Landroid/support/v7/widget/RecyclerView;", "I", "Z"),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "getPaddingRight"
        ),
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "setPadding",
            location = MatchAfterWithin(12)
        )
    )
)

@get:RequireAppVersion(minVersion = "21.51.000")
internal val searchResultsSetPaddingMethod = findMethodDirect {
    SearchResultsListBottomPaddingFingerprint.instructionMatches.last().instruction.methodRef!!
}

/**
 * 21.50 and older set the bottom padding of a browse page list in a lambda.
 */
@RequireAppVersion(maxVersion = "21.50.999")
internal object BrowseListBottomPaddingFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        // In 21.49 the bottom inset is read before the paddings of the list, not after,
        // so the field access comes first and the getPaddingRight call only follows later.
        fieldAccess(
            opcode = Opcode.IGET,
            definingClass = "Landroid/graphics/Rect;",
            name = "bottom"
        ),
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "getPaddingRight",
            location = MatchAfterWithin(15)
        ),
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "setPadding",
            location = MatchAfterWithin(3)
        )
    )
)

@get:RequireAppVersion(maxVersion = "21.50.999")
internal val browseListSetPaddingMethod = findMethodDirect {
    BrowseListBottomPaddingFingerprint.instructionMatches.last().instruction.methodRef!!
}


internal val pageBottomMarginConstructor = findMethodDirect {
    val match = PageBottomMarginFingerprint.match()
    match.method.instructions.drop(match.instructionMatches.last().index + 1).first {
        it.methodRef?.name == "<init>" &&
                it.methodRef?.paramTypes?.map { it.descriptor } == listOf("I", "I", "[B")
    }.methodRef!!
}

internal val pageKeyboardInsetsMethod = findMethodDirect {
    val match = PageBottomMarginFingerprint.match()
    val instructions = match.method.instructions
    // Look at the whole keyboard branch: in 21.49 the inset helper is called after the
    // Rect.bottom fallback, not between the focus check and the fallback.
    instructions.subList(
        match.instructionMatches[1].index + 1,
        instructions.size
    ).last {
            it.opcode in listOf(Opcode.INVOKE_STATIC.opCode, Opcode.INVOKE_STATIC_RANGE.opCode) &&
                    it.methodRef?.paramTypes?.map { it.descriptor } == listOf("Landroid/view/View;")
        }.methodRef!!
}
