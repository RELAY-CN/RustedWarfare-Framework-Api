package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.rwframework.GameGL
import org.objectweb.asm.*

/** 只改写桌面原生 GL 的同签名静态方法；固定管线和其他重载保留原行为。 */
object DesktopRenderCalls {
    private val target = Type.getInternalName(GameGL::class.java)
    private val signatures = GameGL::class.java.declaredMethods
        .filter { java.lang.reflect.Modifier.isStatic(it.modifiers) && it.name.startsWith("gl") }
        .map { it.name + Type.getMethodDescriptor(it) }.toSet()
    private val owners = setOf("GL11", "GL12", "GL13", "GL14", "GL15", "GL20", "GL30")
        .map { "org/lwjgl/opengl/$it" }.toSet()

    fun apply(bytes: ByteArray): ByteArray {
        val reader = ClassReader(bytes)
        val writer = ClassWriter(reader, 0)
        var changed = false
        reader.accept(object : ClassVisitor(Opcodes.ASM9, writer) {
            override fun visitMethod(access: Int, name: String, descriptor: String, signature: String?,
                                     exceptions: Array<out String>?): MethodVisitor {
                return object : MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    override fun visitMethodInsn(opcode: Int, owner: String, name: String, descriptor: String, isInterface: Boolean) {
                        val replace = opcode == Opcodes.INVOKESTATIC && owner in owners && name + descriptor in signatures
                        changed = changed || replace
                        super.visitMethodInsn(opcode, if (replace) target else owner, name, descriptor, isInterface)
                    }
                }
            }
        }, 0)
        return if (changed) writer.toByteArray() else bytes
    }
}
