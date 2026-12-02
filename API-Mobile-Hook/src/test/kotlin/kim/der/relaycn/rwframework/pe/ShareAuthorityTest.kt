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
import org.junit.jupiter.api.Test

class ShareAuthorityTest {
    @Test fun `patches only the production share method and retains demo and unrelated constants`() {
        val original = fixture()
        val result = ShareAuthority.patch(original, "com.corrodinggames.rts.relaycn.libgdx")
        val classes = DexBackedDexFile(null, result).classes
        val target = classes.single { it.type.endsWith("/d;") }
        val share = target.methods.single { it.name == "a" }
        val values = share.implementation!!.instructions.filterIsInstance<ReferenceInstruction>()
            .map { (it.reference as StringReference).string }
        assertEquals(listOf("com.corrodinggames.rts.relaycn.libgdx.fileProvider", "com.corrodinggames.rts.zx.demo.fileProvider"), values)
        val other = target.methods.single { it.name == "other" }
        assertEquals("com.corrodinggames.rts.zx.fileProvider",
            ((other.implementation!!.instructions.first() as ReferenceInstruction).reference as StringReference).string)
        assertThrows(IllegalStateException::class.java) { ShareAuthority.patch(result, "some.other.package") }
    }

    private fun fixture(): ByteArray {
        val name = "Lcom/corrodinggames/rts/zx/appFramework/d;"
        val instructions = listOf("com.corrodinggames.rts.zx.fileProvider", "com.corrodinggames.rts.zx.demo.fileProvider").map {
            ImmutableInstruction21c(Opcode.CONST_STRING, 0, ImmutableStringReference(it))
        } + ImmutableInstruction10x(Opcode.RETURN_VOID)
        fun method(methodName: String) = ImmutableMethod(name, methodName,
            listOf(ImmutableMethodParameter("Landroid/app/Activity;", null, null), ImmutableMethodParameter("Ljava/io/File;", null, null)),
            "V", 9, null, null, ImmutableMethodImplementation(3, instructions, null, null))
        val pool = DexPool(Opcodes.forApi(21))
        pool.internClass(ImmutableClassDef(name, 1, "Ljava/lang/Object;", null, null, null, null, listOf(method("a"), method("other"))))
        val output = MemoryDataStore()
        return try { pool.writeTo(output); output.data } finally { output.close() }
    }
}
