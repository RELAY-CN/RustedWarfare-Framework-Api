package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.rwframework.RenderBackend

/** 原版游戏传入正在处理的 UI、音频和纹理对象，具体类型由桌面适配层解析。 */
interface DesktopBackend : RenderBackend {
    fun initialize()
    fun closeAudioStreams(stream: Any)
    fun prepareChatFont(rocket: Any)
    fun updateIme(rocket: Any)
    fun trackTexture(texture: Any)
    fun releaseTexture(texture: Any, cacheName: String?)
}
