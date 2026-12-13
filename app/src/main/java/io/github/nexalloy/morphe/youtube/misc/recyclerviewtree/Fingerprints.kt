package io.github.nexalloy.morphe.youtube.misc.recyclerviewtree

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.OpcodeFilter
import io.github.nexalloy.morphe.findMethodDirect
import org.luckypray.dexkit.result.ClassData

/**
 * The observer binder constructor. The opcodes are not guaranteed to be contiguous, so the
 * query only pins the first one and the rest are verified while walking the instructions.
 */
val recyclerViewTreeObserverFingerprint = Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    strings = listOf("LithoRVSLCBinder"),
    filters = listOf(
        OpcodeFilter(Opcode.CHECK_CAST),
        OpcodeFilter(Opcode.NEW_INSTANCE),
        OpcodeFilter(Opcode.INVOKE_DIRECT),
        OpcodeFilter(Opcode.INVOKE_VIRTUAL),
        OpcodeFilter(Opcode.NEW_INSTANCE),
    ),
)

private val ClassData.isObject
    get() = this.descriptor.startsWith("L")

val RecyclerView_addOnScrollListener = findMethodDirect {
    recyclerViewTreeObserverFingerprint.run().let { method ->
        val recyclerView = method.paramTypes[1]
        method.invokes.single {
            it.declaredClass == recyclerView && it.paramTypes.singleOrNull { clz -> clz.isObject } != null
        }
    }
}
