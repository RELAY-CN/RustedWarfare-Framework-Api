package kim.der.relaycn.rwframework.pe

import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21c
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction21c
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore
import com.android.tools.smali.dexlib2.writer.pool.DexPool

/** 分享调用和 Manifest 的 provider 必须使用同一个安装包标识。 */
internal object ShareAuthority {
    /**
     * 将原分享方法中唯一的 FileProvider authority 替换为新安装包标识。
     *
     * @param bytes 已验证原版来源的 DEX 字节
     * @param applicationId 调用方已校验且与 Manifest 一致的安装包标识
     * @return 重新编码的 DEX，原输入数组不变
     * @throws IllegalStateException 目标方法缺少实现或 authority 未恰好命中一次
     */
    fun patch(bytes: ByteArray, applicationId: String): ByteArray {
        val dex = DexBackedDexFile(null, bytes)
        val pool = DexPool(dex.opcodes)
        var matches = 0
        dex.classes.forEach { type ->
            if (type.type != "Lcom/corrodinggames/rts/appFramework/d;") {
                pool.internClass(type)
            } else {
                val methods = type.methods.map { method ->
                    if (method.name != "a" || method.returnType != "V" ||
                        method.parameterTypes.map { it.toString() } != listOf("Landroid/app/Activity;", "Ljava/io/File;")) method
                    else {
                        val body = checkNotNull(method.implementation)
                        val instructions = body.instructions.map { instruction ->
                            if (instruction.opcode == Opcode.CONST_STRING && instruction is Instruction21c &&
                                (instruction.reference as StringReference).string == "com.corrodinggames.rts.fileProvider") {
                                matches++
                                ImmutableInstruction21c(Opcode.CONST_STRING, instruction.registerA,
                                    ImmutableStringReference("$applicationId.fileProvider"))
                            } else instruction
                        }
                        ImmutableMethod(method.definingClass, method.name, method.parameters, method.returnType,
                            method.accessFlags, method.annotations, method.hiddenApiRestrictions,
                            ImmutableMethodImplementation(body.registerCount, instructions, body.tryBlocks, body.debugItems))
                    }
                }
                pool.internClass(ImmutableClassDef(type.type, type.accessFlags, type.superclass, type.interfaces,
                    type.sourceFile, type.annotations, type.fields, methods))
            }
        }
        check(matches == 1) { "Expected one release share authority, found $matches" }
        val output = MemoryDataStore()
        return try { pool.writeTo(output); output.data } finally { output.close() }
    }
}
