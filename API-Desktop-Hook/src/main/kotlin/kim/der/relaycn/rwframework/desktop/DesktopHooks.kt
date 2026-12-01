package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.rwframework.GameGL

object DesktopHooks {
    val backend: DesktopBackend get() = GameGL.backend as DesktopBackend
}
