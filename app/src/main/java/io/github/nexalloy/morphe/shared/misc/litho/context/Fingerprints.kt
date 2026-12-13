package io.github.nexalloy.morphe.shared.misc.litho.context

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.findClassDirect
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findFieldFromToString
import io.github.nexalloy.morphe.youtube.shared.conversionContextFingerprintToString
import io.github.nexalloy.SkipTest
import org.luckypray.dexkit.result.FieldUsingType

val conversionContextClass = findClassDirect {
    conversionContextFingerprintToString(this).declaredClass!!
}
val identifierFieldData = findFieldDirect {
    val stringFieldIndex =
        if (findMethod { matcher { usingStrings(", pathInternal=") } }.any()) 2 else 1
    conversionContextClass(this).methods.single {
        it.isConstructor && it.paramCount != 0
    }.usingFields.filter {
        it.usingType == FieldUsingType.Write && it.field.typeName == String::class.java.name
    }[stringFieldIndex].field
}

val pathBuilderFieldData = findFieldDirect {
    conversionContextClass(this).fields.single { it.typeSign == "Ljava/lang/StringBuilder;" }
}

// Added in Morphe v1.45 for ContextInterface#patch_getHorizontalCollectionSwipeProtector()
// and ContextInterface#patch_getHeightConstraint(). Located through the fields printed by
// the conversion context toString(), same as the upstream patcher does.
val horizontalCollectionSwipeProtectorFieldData = findFieldDirect {
    conversionContextFingerprintToString(this)
        .findFieldFromToString("horizontalCollectionSwipeProtector=")
}

val heightConstraintFieldData = findFieldDirect {
    conversionContextFingerprintToString(this)
        .findFieldFromToString("heightConstraint=")
}

/**
 * Observable list used by the feed, search results and related videos. The extension keeps
 * these lists so a hidden element can be removed from its list instead of leaving an empty
 * placeholder (the "phantom" shelf) behind.
 */
internal object ObservableListConstructorFingerprint : Fingerprint(
    name = "<init>",
    accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.CONSTRUCTOR),
    parameters = listOf("Ljava/util/List;", "L"),
) {
    init {
        classMatcher { superClass("java.util.AbstractList") }
    }
}
