package kim.der.relaycn.rwframework.desktop

/** 选择桌面菜单补丁的后端负责处理原版对象，框架无需在编译时加载游戏。 */
interface DesktopMenuBackend {
    /**
     * 处理原元素查找顶层焦点子元素的递归调用。
     *
     * @param element 原版 Element 对象
     * @return 后端选择的焦点元素；该子树无符合条件的焦点时为 null
     */
    fun focusedChild(element: Any): Any?
    /**
     * 接管 postUpdate 内的菜单绘制调用，由后端决定当前是否有可见文档。
     *
     * @param rocket 正在更新的原版 LibRocket 实例
     */
    fun renderVisibleUi(rocket: Any)
    /**
     * 接管原版脚本的文档切换，参数沿用 setDocument 调用。
     *
     * @param rocket 原版 CommonLibRocket 实例
     * @param path 原脚本提供的文档路径，可为 null；合法性由后端检查
     * @param metadata 原脚本附带的文档数据，可为 null
     * @return 原版 ElementDocument 兼容对象；后端未返回文档时为 null
     */
    fun openDocument(rocket: Any, path: String?, metadata: HashMap<*, *>?): Any?
    /**
     * 接管加载设置时的 checked 属性更新，处理原值与 DOM 开关状态之间的转换。
     *
     * @param element 正在恢复设置的原版 Element
     * @param attribute 被重定向的属性名，当前补丁匹配 checked
     * @param value 原脚本提供的属性值，可为 null
     */
    fun setChecked(element: Any, attribute: String, value: String?)
}

/**
 * 当前桌面后端的可选菜单能力，仅在启用菜单补丁时访问。
 *
 * @throws ClassCastException 当前后端未实现 [DesktopMenuBackend]
 */
internal val menu: DesktopMenuBackend get() = DesktopHooks.backend as DesktopMenuBackend
