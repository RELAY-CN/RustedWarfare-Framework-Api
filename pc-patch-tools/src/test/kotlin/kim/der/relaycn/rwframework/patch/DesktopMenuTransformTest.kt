package kim.der.relaycn.rwframework.patch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes.*
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodInsnNode

class DesktopMenuTransformTest {
    @Test
    fun redirectsOnlyCheckedWritesInTheSelectedBundle() {
        val owner = "com/corrodinggames/librocket/scripts/Root"
        val writer = ClassWriter(0)
        writer.visit(V1_8, ACC_PUBLIC, owner, null, "java/lang/Object", null)
        writer.visitMethod(ACC_PUBLIC, "open", "(Ljava/lang/String;Ljava/lang/Object;)V", null, null).apply {
            visitCode()
            repeat(3) { visitInsn(ACONST_NULL) }
            visitMethodInsn(INVOKEVIRTUAL, "com/corrodinggames/librocket/b", "setDocument",
                "(Ljava/lang/String;Ljava/util/HashMap;)Lcom/ElementDocument;", false)
            visitInsn(POP)
            visitInsn(RETURN)
            visitMaxs(3, 3)
            visitEnd()
        }
        writer.visitMethod(ACC_PUBLIC, "loadSettings", "()V", null, null).apply {
            visitCode()
            for (attribute in listOf("checked", "value", "checked")) {
                visitInsn(ACONST_NULL)
                visitLdcInsn(attribute)
                visitInsn(ACONST_NULL)
                visitMethodInsn(INVOKEVIRTUAL, "com/Element", "setAttribute", "(Ljava/lang/String;Ljava/lang/String;)V", false)
            }
            visitInsn(RETURN)
            visitMaxs(3, 1)
            visitEnd()
        }
        writer.visitEnd()
        val original = writer.toByteArray()
        val loader = javaClass.classLoader
        val patched = ClassNode()
        ClassReader(patchDesktopMenu(owner, original, loader)).accept(patched, 0)
        val writes = patched.methods.single { it.name == "loadSettings" }.instructions.filterIsInstance<MethodInsnNode>()
        assertEquals(listOf("setChecked", "setAttribute", "setChecked"), writes.map { it.name })
        assertEquals("com/Element", writes[1].owner)
        val open = patched.methods.single { it.name == "open" }.instructions
        assertEquals("openDocument", open.filterIsInstance<MethodInsnNode>().single().name)
        assertSame(original, DesktopGameTransform().apply(owner, original, loader))
    }
}
