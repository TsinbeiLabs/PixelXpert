/* Adapted from PixelInjector DialerDechip.kt (GPL-3.0-only).
 * See META-INF/licenses/Community-NOTICE.txt. */
package com.tsinbei.pixelxpert.xposed.modpacks.dialer

import org.luckypray.dexkit.DexKitBridge
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap

object DialerFeedbackResolver {
    private data class ChipList(val holder: Field?, val list: Field, val copy: Method?)
    private val lists = ConcurrentHashMap<Class<*>, List<ChipList>>()
    private val enums = ConcurrentHashMap<Class<*>, List<Field>>()

    @JvmStatic
    fun resolve(loader: ClassLoader): List<Method> {
        System.loadLibrary("dexkit")
        return DexKitBridge.create(loader, true).use { bridge ->
            bridge.findMethod {
                matcher { usingStrings("exception thrown when producing chip") }
            }.map { it.toDexMethod().getMethodInstance(loader) }
                .also { if (it.isEmpty()) throw NoSuchMethodException("Dialer feedback chip adapter") }
        }
    }

    @JvmStatic
    @Throws(ReflectiveOperationException::class)
    fun removeFeedback(model: Any) {
        for (binding in lists.getOrPut(model.javaClass) { chipLists(model.javaClass) }) {
            val owner = binding.holder?.get(model) ?: if (binding.holder == null) model else continue
            val chips = binding.list.get(owner) as? List<*> ?: continue
            if (chips.none(::isFeedback)) continue
            val kept = chips.filterNot(::isFeedback)
            binding.list.set(owner, binding.copy?.invoke(null, kept) ?: ArrayList(kept))
        }
    }

    private fun isFeedback(chip: Any?): Boolean = chip != null &&
        enums.getOrPut(chip.javaClass) { fields(chip.javaClass).filter { field -> field.type.isEnum } }
            .any { (it.get(chip) as? Enum<*>)?.name == "TRANSCRIPT_AUDIO_FEEDBACK" }

    private fun fields(type: Class<*>): List<Field> = type.declaredFields
        .filterNot { Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }

    private fun chipLists(type: Class<*>): List<ChipList> = fields(type).flatMap { field ->
        when {
            List::class.java.isAssignableFrom(field.type) -> listOfNotNull(binding(null, field))
            field.type.classLoader === type.classLoader && !field.type.isEnum -> fields(field.type)
                .filter { List::class.java.isAssignableFrom(it.type) }.mapNotNull { binding(field, it) }
            else -> emptyList()
        }
    }

    private fun binding(holder: Field?, list: Field): ChipList? {
        if (list.type.isAssignableFrom(ArrayList::class.java)) return ChipList(holder, list, null)
        val copy = list.type.declaredMethods.firstOrNull {
            Modifier.isStatic(it.modifiers) && it.returnType == list.type &&
                it.parameterTypes.contentEquals(arrayOf(Collection::class.java))
        } ?: return null // Unknown list representation: preserve the original model.
        copy.isAccessible = true
        return ChipList(holder, list, copy)
    }
}
