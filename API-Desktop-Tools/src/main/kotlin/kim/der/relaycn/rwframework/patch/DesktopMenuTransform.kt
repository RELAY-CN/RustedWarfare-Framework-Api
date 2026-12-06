package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.asm.api.annotation.AsmMixin
import kim.der.relaycn.asm.data.AsmInfo
import kim.der.relaycn.asm.transformer.AsmTransformer
import kim.der.relaycn.asm.transformer.TargetClassContext
import kim.der.relaycn.asm.utils.transformer.ClassFileSource
import kim.der.relaycn.asm.utils.transformer.ClassHierarchy
import kim.der.relaycn.rwframework.desktop.FocusMixin
import kim.der.relaycn.rwframework.desktop.MenuRenderMixin
import kim.der.relaycn.rwframework.desktop.SettingsMixin

/** 只对本次组包启用菜单补丁，避免全局 AsmRegistry 影响同一 JVM 的其他后端。 */
private object MenuTransformer : AsmTransformer() {
    private val mixins = listOf(FocusMixin::class.java, MenuRenderMixin::class.java, SettingsMixin::class.java)
        .associateBy { it.getAnnotation(AsmMixin::class.java).value }

    override fun transform(className: String, classfileBuffer: ByteArray, loader: ClassLoader?): ByteArray {
        val mixin = mixins[className] ?: return classfileBuffer
        val (node, reader) = readClassWithReader(className, classfileBuffer)
        val hierarchy = ClassHierarchy(ClassFileSource.fromLoader(loader), node)
        check(TargetClassContext(className, node, AsmInfo(mixin, listOf(className)), hierarchy).applyAsm()) {
            "Menu mixin ${mixin.simpleName} did not transform $className"
        }
        return writeClass(node, hierarchy, reader)
    }
}

fun patchDesktopMenu(type: String, bytes: ByteArray, hierarchy: ClassLoader): ByteArray =
    MenuTransformer.transform(type, bytes, hierarchy)
