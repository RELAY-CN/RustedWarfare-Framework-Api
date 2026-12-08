package kim.der.relaycn.rwframework.patch

import kim.der.relaycn.asm.data.AsmInfo
import kim.der.relaycn.asm.data.MixinAnnotations
import kim.der.relaycn.asm.data.MixinClass
import kim.der.relaycn.asm.transformer.AsmTransformer
import kim.der.relaycn.asm.transformer.TargetClassContext
import kim.der.relaycn.asm.utils.transformer.ClassFileSource
import kim.der.relaycn.asm.utils.transformer.ClassHierarchy
import kim.der.relaycn.rwframework.desktop.FocusMixin
import kim.der.relaycn.rwframework.desktop.MenuRenderMixin
import kim.der.relaycn.rwframework.desktop.SettingsMixin

/** 只对本次组包启用菜单补丁，避免全局 AsmRegistry 影响同一 JVM 的其他后端。 */
private object MenuTransformer : AsmTransformer() {
    // 类型引用可重构；成员及注解解析仍走 classfile，不读取 object.INSTANCE。
    private val mixins = listOf(FocusMixin::class.java, MenuRenderMixin::class.java, SettingsMixin::class.java)
        .map(MixinClass::read)
        .associateBy { requireNotNull(it.getAnnotation(MixinAnnotations.ASM_MIXIN)).value }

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

/**
 * 使用独立的菜单 Mixin 集合变换单个 class，不向全局注册表登记这些补丁。
 *
 * @param type 斜杠分隔的 JVM 内部类名
 * @param bytes 对应的 classfile 字节
 * @param hierarchy 解析类层级的调用方加载器，本函数不关闭它
 * @return 命中目标时的转换字节；非目标类返回原数组
 * @throws IllegalStateException 目标菜单 Mixin 未成功应用
 */
fun patchDesktopMenu(type: String, bytes: ByteArray, hierarchy: ClassLoader): ByteArray =
    MenuTransformer.transform(type, bytes, ClassFileSource.fromLoader(hierarchy))
