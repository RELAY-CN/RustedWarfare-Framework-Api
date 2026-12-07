package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.asm.data.AsmInfo
import kim.der.relaycn.asm.data.MixinAnnotations
import kim.der.relaycn.asm.data.MixinClass
import kim.der.relaycn.asm.transformer.AsmTransformer
import kim.der.relaycn.asm.transformer.TargetClassContext
import kim.der.relaycn.asm.utils.transformer.ClassFileSource
import kim.der.relaycn.asm.utils.transformer.ClassHierarchy

/** 只对本次组包启用菜单补丁，避免全局 AsmRegistry 影响同一 JVM 的其他后端。 */
private object MenuTransformer : AsmTransformer() {
    private val mixinSource = ClassFileSource.fromLoader(MenuTransformer::class.java.classLoader)
    private val mixins = listOf("FocusMixin", "MenuRenderMixin", "SettingsMixin")
        .map { name ->
            val internalName = "kim/der/relaycn/rwframework/desktop/$name"
            MixinClass.read(requireNotNull(mixinSource.read(internalName)) { "Missing Mixin: $internalName" }, mixinSource)
        }.associateBy { requireNotNull(it.getAnnotation(MixinAnnotations.ASM_MIXIN)).value }

    override fun transform(className: String, classfileBuffer: ByteArray, source: ClassFileSource): ByteArray {
        val mixin = mixins[className] ?: return classfileBuffer
        val (node, reader) = readClassWithReader(className, classfileBuffer)
        val hierarchy = ClassHierarchy(source, node)
        check(TargetClassContext(className, node, AsmInfo(mixin, listOf(className)), hierarchy).applyAsm()) {
            "Menu mixin ${mixin.simpleName} did not transform $className"
        }
        return writeClass(node, hierarchy, reader)
    }
}

fun patchDesktopMenu(type: String, bytes: ByteArray, hierarchy: ClassLoader): ByteArray =
    MenuTransformer.transform(type, bytes, ClassFileSource.fromLoader(hierarchy))
