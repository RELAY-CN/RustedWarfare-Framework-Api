package kim.der.relaycn.rwframework.pe

import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction10x
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction21c
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore
import com.android.tools.smali.dexlib2.writer.pool.DexPool
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class HostedEngineDexTest {
    @Test
    @DisplayName("只修改分享授权域和错误上报方法")
    fun patchesOnlyShareAuthorityAndErrorReporter() {
        val original = fixture()
        val result = HostedEngineDex.patch(original, "com.corrodinggames.rts.relaycn.libgdx")
        val classes = DexBackedDexFile(null, result).classes
        val target = classes.single { it.type.endsWith("/d;") }
        val share = target.methods.single { it.name == "a" }
        val values = share.implementation!!.instructions.filterIsInstance<ReferenceInstruction>()
            .map { (it.reference as StringReference).string }
        assertEquals(listOf("com.corrodinggames.rts.relaycn.libgdx.fileProvider", "com.corrodinggames.rts.demo.fileProvider"), values)
        val other = target.methods.single { it.name == "other" }
        assertEquals("com.corrodinggames.rts.fileProvider",
            ((other.implementation!!.instructions.first() as ReferenceInstruction).reference as StringReference).string)
        val master = classes.single { it.type.endsWith("/m;") }
        assertEquals(listOf(Opcode.RETURN_VOID), master.methods.single { it.name == "a" }.implementation!!.instructions.map { it.opcode })
        assertEquals(Opcode.CONST_STRING, master.methods.single { it.name == "b" }.implementation!!.instructions.first().opcode)
        assertThrows(IllegalStateException::class.java) { HostedEngineDex.patch(result, "some.other.package") }
        assertThrows(IllegalStateException::class.java) { HostedEngineDex.patch(fixture("other"), "some.other.package") }
    }

    private fun fixture(marker: String = "startErrorReport"): ByteArray {
        val name = "Lcom/corrodinggames/rts/appFramework/d;"
        val instructions = listOf("com.corrodinggames.rts.fileProvider", "com.corrodinggames.rts.demo.fileProvider").map {
            ImmutableInstruction21c(Opcode.CONST_STRING, 0, ImmutableStringReference(it))
        } + ImmutableInstruction10x(Opcode.RETURN_VOID)
        fun method(methodName: String) = ImmutableMethod(name, methodName,
            listOf(ImmutableMethodParameter("Landroid/app/Activity;", null, null), ImmutableMethodParameter("Ljava/io/File;", null, null)),
            "V", 9, null, null, ImmutableMethodImplementation(3, instructions, null, null))
        val pool = DexPool(Opcodes.forApi(21))
        val master = "Lcom/corrodinggames/rts/gameFramework/j/m;"
        val methods = listOf("a", "b").map { id ->
            ImmutableMethod(master, id, List(2) { ImmutableMethodParameter("Ljava/lang/String;", null, null) },
                "V", 9, null, null, ImmutableMethodImplementation(3, listOf(
                    ImmutableInstruction21c(Opcode.CONST_STRING, 0, ImmutableStringReference(marker)),
                    ImmutableInstruction10x(Opcode.RETURN_VOID)), null, null))
        }
        pool.internClass(ImmutableClassDef(master, 1, "Ljava/lang/Object;", null, null, null, null, methods))
        pool.internClass(ImmutableClassDef(name, 1, "Ljava/lang/Object;", null, null, null, null, listOf(method("a"), method("other"))))
        val output = MemoryDataStore()
        return try { pool.writeTo(output); output.data } finally { output.close() }
    }
}
