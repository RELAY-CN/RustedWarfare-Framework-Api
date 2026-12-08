package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.rwframework.GameGL

/**
 * 桌面注入代码访问已选渲染后端的统一入口。
 */
object DesktopHooks {
    /**
     * 把 [GameGL.backend] 作为桌面兼容后端使用，不独立创建或关闭后端。
     *
     * 首次访问可能触发 GameGL 的服务发现；已选择的渲染后端必须实现 [DesktopBackend]。
     *
     * @throws ClassCastException 渲染后端未实现桌面契约
     */
    val backend: DesktopBackend get() = GameGL.backend as DesktopBackend
}
