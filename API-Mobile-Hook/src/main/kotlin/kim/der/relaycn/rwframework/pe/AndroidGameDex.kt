package kim.der.relaycn.rwframework.pe

import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import kim.der.relaycn.rwframework.patch.GameRenderCalls
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.HexFormat
import java.util.zip.ZipFile

/** 原版 1.15 把游戏代码放在单个 classes.dex 中。 */
object AndroidGameDex {
    private const val ORIGINAL = "3f2da87c881ea0dd62d536066e62003fa14d434d265f47c6ba6d80ff5bb83d9e"

    @JvmStatic
    fun main(args: Array<String>) {
        require(args.size == 2) { "Expected input APK and output DEX" }
        val apk = Path.of(args[0]).toRealPath()
        val out = Path.of(args[1]).toAbsolutePath().normalize()
        require(!Files.exists(out) || !Files.isSameFile(apk, out)) { "Output aliases original APK" }
        val digest = MessageDigest.getInstance("SHA-256")
        DigestInputStream(Files.newInputStream(apk), digest).use { it.transferTo(OutputStream.nullOutputStream()) }
        check(HexFormat.of().formatHex(digest.digest()) == ORIGINAL) { "Unsupported Android APK SHA-256" }
        val original = ZipFile(apk.toFile()).use { zip ->
            zip.getInputStream(checkNotNull(zip.getEntry("classes.dex"))).use { it.readBytes() }
        }
        val patched = GameRenderCalls.transform(original)
        check(patched !== original) { "No Android rendering calls matched" }
        fun classNames(dex: ByteArray) = DexBackedDexFile(null, dex).classes.mapTo(HashSet()) { it.type }
        check(classNames(original) == classNames(patched)) { "DEX class set changed" }
        Files.createDirectories(out.parent)
        val result = Files.createTempFile(out.parent, "game-patched-", ".dex")
        try {
            Files.write(result, patched)
            Files.move(result, out, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(result)
        }
        println("Android 1.15: redirected GLES20 calls in classes.dex")
    }
}
