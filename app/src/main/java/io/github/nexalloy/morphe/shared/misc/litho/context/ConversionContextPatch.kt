package io.github.nexalloy.morphe.shared.misc.litho.context

import app.morphe.extension.shared.patches.components.ContextInterface
import app.morphe.extension.shared.patches.components.LithoFilterPatch
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findFieldFromToString
import io.github.nexalloy.morphe.youtube.shared.conversionContextFingerprintToString
import io.github.nexalloy.patch
import java.lang.reflect.Field
import java.lang.reflect.Modifier

lateinit var identifierField: Field
lateinit var pathBuilderField: Field
lateinit var horizontalCollectionSwipeProtectorField: Field
lateinit var heightConstraintField: Field
var commandEventDataDecoratorsField: Field? = null

val commandEventDataDecoratorsFieldData = findFieldDirect {
    conversionContextFingerprintToString(this)
        .findFieldFromToString(", globalCommandEventDataDecoratorsInternal=")
}

private class ItemDecorator(private val item: Any?) :
    LithoFilterPatch.ListItemDecoratorInterface {
    override fun patch_getListItem(): Any? = item
}

private fun allFields(type: Class<*>): Sequence<Field> =
    generateSequence(type) { it.superclass }
        .flatMap { it.declaredFields.asSequence() }
        .filterNot { Modifier.isStatic(it.modifiers) }

/**
 * The decorator holds a data object, and the list item is the object field of that data object.
 * The patcher usually adds the ListItemDecoratorInterface to these classes; the Xposed module
 * cannot add interfaces to host classes, so the item is read reflectively and wrapped instead.
 */
private fun itemOf(decorator: Any): Any? {
    for (field in allFields(decorator.javaClass)) {
        if (field.type.isPrimitive) continue
        val value = runCatching {
            field.isAccessible = true
            field.get(decorator)
        }.getOrNull() ?: continue

        if (field.type == Any::class.java) {
            return value
        }

        val itemField = allFields(value.javaClass).firstOrNull { it.type == Any::class.java }
        if (itemField != null) {
            runCatching {
                itemField.isAccessible = true
                itemField.get(value)
            }.getOrNull()?.let { return it }
        }
    }
    return null
}

data class ConversionContext(val conversion: Any) : ContextInterface {
    override fun patch_getPathBuilder() =
        pathBuilderField.get(conversion) as StringBuilder

    override fun patch_getIdentifier() =
        identifierField.get(conversion) as? String ?: ""

    override fun patch_getHorizontalCollectionSwipeProtector() =
        horizontalCollectionSwipeProtectorField.get(conversion)

    override fun patch_getHeightConstraint() =
        heightConstraintField.get(conversion) as? Int

    override fun patch_getCommandEventDataDecorators(): List<*>? {
        val raw = runCatching {
            commandEventDataDecoratorsField?.get(conversion) as? List<*>
        }.getOrNull() ?: return null
        return raw.filterNotNull().map { ItemDecorator(itemOf(it)) }
    }

    override fun toString() = conversion.toString()
}

/**
 * Shared factory for the ConversionContext patch used by both YouTube and YT Music.
 */
internal val conversionContextPatch = patch(
    description = "Hooks the method to use the conversion context in an extension."
) {

    identifierField = ::identifierFieldData.field
    pathBuilderField = ::pathBuilderFieldData.field
    horizontalCollectionSwipeProtectorField = ::horizontalCollectionSwipeProtectorFieldData.field
    heightConstraintField = ::heightConstraintFieldData.field

    // Optional on older bases. Without it, hiding a component still works, but the list item
    // remains and can leave an empty placeholder (a phantom shelf) in the feed.
    commandEventDataDecoratorsField = runCatching {
        ::commandEventDataDecoratorsFieldData.field
    }.getOrNull()
}