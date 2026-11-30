package kim.der.relaycn.rwframework.pe

import com.android.tools.smali.dexlib2.DexFileFactory
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.rewriter.*
import kim.der.relaycn.rwframework.GameGL
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import java.util.zip.ZipFile

/** 1.15-ZX 使用 DEX 静态调用；保持寄存器、返回值和其余重载原样。 */
object AndroidGameDex {
    private const val ORIGINAL = "7a4d5b042e2f07529ac041e06000efa6387dd8694ec3d128ec48e0604c467dda"
    private const val GLES = "Landroid/opengl/GLES20;"

    @JvmStatic
    fun main(args: Array<String>) {
        require(args.size == 2) { "Expected input APK and output DEX" }
        val apk = Path.of(args[0]).toRealPath()
        val out = Path.of(args[1]).toAbsolutePath().normalize()
        require(!Files.exists(out) || !Files.isSameFile(apk, out)) { "Output aliases original APK" }
        val digest = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(apk).use { input ->
            java.security.DigestInputStream(input, digest).transferTo(java.io.OutputStream.nullOutputStream())
        }
        check(HexFormat.of().formatHex(digest.digest()) == ORIGINAL) { "Unsupported Android APK SHA-256" }
        Files.createDirectories(out.parent)
        val source = Files.createTempFile(out.parent, "game-original-", ".dex")
        val result = Files.createTempFile(out.parent, "game-patched-", ".dex")
        try {
            ZipFile(apk.toFile()).use { zip ->
                zip.getInputStream(zip.getEntry("classes.dex")).use { Files.copy(it, source, java.nio.file.StandardCopyOption.REPLACE_EXISTING) }
            }
            val dex = DexFileFactory.loadDexFile(source.toFile(), null)
            val signatures = GameGL::class.java.declaredMethods
                .filter { java.lang.reflect.Modifier.isStatic(it.modifiers) && it.name.startsWith("gl") }
                .map { m -> m.name + m.parameterTypes.joinToString("", "(", ")") { it.descriptorString() } + m.returnType.descriptorString() }.toSet()
            val hooks = mutableSetOf<String>()
            val module = object : RewriterModule() {
                override fun getMethodReferenceRewriter(rewriters: Rewriters) = Rewriter<MethodReference> { ref ->
                    val signature = ref.name + ref.parameterTypes.joinToString("", "(", ")") + ref.returnType
                    if (ref.definingClass == GLES && signature in signatures) {
                        hooks.add(signature)
                        ImmutableMethodReference(GameGL::class.java.descriptorString(), ref.name, ref.parameterTypes, ref.returnType)
                    } else ref
                }
            }
            DexFileFactory.writeDexFile(result.toString(), DexRewriter(module).dexFileRewriter.rewrite(dex))
            check(hooks.isNotEmpty()) { "No Android rendering references matched" }
            val verified = DexFileFactory.loadDexFile(result.toFile(), null)
            check(verified.classes.map { it.type }.toSet() == dex.classes.map { it.type }.toSet()) { "DEX class set changed" }
            Files.move(result, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
            println("Android 1.15-ZX: ${hooks.size} GLES20 signatures redirected, ${dex.classes.size} original classes")
        } finally {
            Files.deleteIfExists(source)
            Files.deleteIfExists(result)
        }
    }
}
