package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.asm.AsmRegistry
import kim.der.relaycn.asm.transformer.AsmProcessor
import kim.der.relaycn.rwframework.desktop.*
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.FieldInsnNode

/** 组包阶段统一注册原版注入点；运行时由当前发行包的 DesktopBackend 接管。 */
internal class DesktopGameTransform {
    private val processor = AsmProcessor()

    init {
        listOf(StartupMixin::class.java, AudioCloseMixin::class.java, BattleroomFontMixin::class.java,
            UiFrameMixin::class.java, TextureMixin::class.java, DesktopRenderMixin::class.java,
            FramePacingMixin::class.java).forEach(AsmRegistry::register)
    }

    fun apply(type: String, bytes: ByteArray, hierarchy: ClassLoader): ByteArray {
        val patched = processor.transform(type, bytes, hierarchy)
        return if (patched === bytes) bytes else stripUnusedMixinFields(patched)
    }

    private fun stripUnusedMixinFields(bytes: ByteArray): ByteArray {
        val node = ClassNode()
        ClassReader(bytes).accept(node, 0)
        val changed = node.fields.removeIf { field ->
            if (!field.name.startsWith("\$asmInstance\$") ||
                !field.desc.startsWith("Lkim/der/relaycn/rwframework/desktop/")
            ) {
                false
            } else {
                // 内联后的 handler 不应再引用补丁类，打包前移除框架生成的空字段。
                for (method in node.methods) {
                    for (instruction in method.instructions) {
                        check(
                            instruction !is FieldInsnNode || instruction.owner != node.name ||
                                instruction.name != field.name,
                        ) {
                            "Build-only mixin escaped into runtime: ${node.name}.${field.name}"
                        }
                    }
                }
                true
            }
        }
        if (!changed) {
            return bytes
        }
        return ClassWriter(0).also { node.accept(it) }.toByteArray()
    }
}
