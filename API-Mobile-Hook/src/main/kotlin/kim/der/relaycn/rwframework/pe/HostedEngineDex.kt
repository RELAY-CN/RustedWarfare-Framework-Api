package kim.der.relaycn.rwframework.pe

import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21c
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction10x
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction21c
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore
import com.android.tools.smali.dexlib2.writer.pool.DexPool

/** 已校验 1.15 输入的宿主补丁共用一次 DEX 重编码。 */
internal object HostedEngineDex {
    private const val SHARE = "Lcom/corrodinggames/rts/appFramework/d;"
    private const val MASTER = "Lcom/corrodinggames/rts/gameFramework/j/m;"
    /**
     * 替换分享 authority，同时切断原引擎崩溃和 ANR 共用的上报入口。
     *
     * @param bytes 已验证原版来源的 DEX 字节
     * @param applicationId 调用方已校验且与 Manifest 一致的安装包标识
     * @return 重新编码的 DEX，原输入数组不变
     * @throws IllegalStateException 目标方法缺少实现、标记不符或任一补丁未恰好命中一次
     */
    fun patch(bytes: ByteArray, applicationId: String): ByteArray {
        val dex = DexBackedDexFile(null, bytes)
        val pool = DexPool(dex.opcodes)
        var matches = 0
        var reports = 0
        dex.classes.forEach { type ->
            if (type.type != SHARE && type.type != MASTER) {
                pool.internClass(type)
            } else {
                val methods = type.methods.map { method ->
                    val parameters = method.parameterTypes.map { it.toString() }
                    if (method.name != "a" || method.returnType != "V") return@map method
                    val replacement = if (type.type == MASTER && parameters == listOf("Ljava/lang/String;", "Ljava/lang/String;")) {
                        val body = checkNotNull(method.implementation)
                        check(body.instructions.any {
                            it is Instruction21c && (it.reference as? StringReference)?.string == "startErrorReport"
                        }) { "Unexpected Android error reporter" }
                        reports++
                        ImmutableMethodImplementation(body.registerCount, listOf(ImmutableInstruction10x(Opcode.RETURN_VOID)), null, null)
                    } else if (type.type == SHARE && parameters == listOf("Landroid/app/Activity;", "Ljava/io/File;")) {
                        val body = checkNotNull(method.implementation)
                        val instructions = body.instructions.map { instruction ->
                            if (instruction.opcode == Opcode.CONST_STRING && instruction is Instruction21c &&
                                (instruction.reference as StringReference).string == "com.corrodinggames.rts.fileProvider") {
                                matches++
                                ImmutableInstruction21c(Opcode.CONST_STRING, instruction.registerA,
                                    ImmutableStringReference("$applicationId.fileProvider"))
                            } else instruction
                        }
                        ImmutableMethodImplementation(body.registerCount, instructions, body.tryBlocks, body.debugItems)
                    } else return@map method
                    ImmutableMethod(method.definingClass, method.name, method.parameters, method.returnType,
                        method.accessFlags, method.annotations, method.hiddenApiRestrictions, replacement)
                }
                pool.internClass(ImmutableClassDef(type.type, type.accessFlags, type.superclass, type.interfaces,
                    type.sourceFile, type.annotations, type.fields, methods))
            }
        }
        check(matches == 1) { "Expected one release share authority, found $matches" }
        check(reports == 1) { "Expected one Android error reporter, found $reports" }
        val output = MemoryDataStore()
        return try { pool.writeTo(output); output.data } finally { output.close() }
    }
}
