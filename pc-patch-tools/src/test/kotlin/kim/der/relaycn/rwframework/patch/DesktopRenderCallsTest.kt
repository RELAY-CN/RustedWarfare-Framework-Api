package kim.der.relaycn.rwframework.patch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.objectweb.asm.*

class DesktopRenderCallsTest {
    @Test
    fun redirectsOnlyNativeCallsWithMatchingDescriptors() {
        val writer = ClassWriter(0)
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "org/newdawn/slick/opengl/renderer/ImmediateModeOGLRenderer", null, "java/lang/Object", null)
        writer.visitMethod(Opcodes.ACC_STATIC, "draw", "()V", null, null).apply {
            visitCode()
            for (owner in listOf("org/lwjgl/opengl/GL11", "example/GL11")) {
                visitInsn(Opcodes.ICONST_0)
                visitMethodInsn(Opcodes.INVOKESTATIC, owner, "glClear", "(I)V", false)
            }
            visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11", "glClear", "()V", false)
            visitInsn(Opcodes.RETURN)
            visitMaxs(1, 0)
            visitEnd()
        }
        val calls = mutableListOf<String>()
        ClassReader(DesktopGameTransform().apply("org/newdawn/slick/opengl/renderer/ImmediateModeOGLRenderer", writer.toByteArray(), javaClass.classLoader)).accept(object : ClassVisitor(Opcodes.ASM9) {
            override fun visitMethod(access: Int, name: String, descriptor: String, signature: String?,
                                     exceptions: Array<out String>?) = object : MethodVisitor(Opcodes.ASM9) {
                override fun visitMethodInsn(opcode: Int, owner: String, name: String, descriptor: String, isInterface: Boolean) {
                    calls.add(owner)
                }
            }
        }, 0)
        assertEquals(listOf("kim/der/relaycn/rwframework/desktop/DesktopRenderMixin", "example/GL11", "org/lwjgl/opengl/GL11"), calls)
    }
}
