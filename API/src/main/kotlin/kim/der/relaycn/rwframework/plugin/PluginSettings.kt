package kim.der.relaycn.rwframework.plugin

import kim.der.relaycn.rwframework.ui.GameSetting

/** ID 必须以插件 ID 加点号开头；prepare 不改变状态，失败时 close 释放预备资源。 */
interface PluginSettings {
    /**
     * 读取当前设置贡献，用于注册校验和界面展示。
     *
     * @return 本插件命名空间下的设置列表
     */
    fun snapshot(): List<GameSetting>
    /**
     * 校验并准备一次更新，在 commit 之前不得改变可见设置状态。
     *
     * @param values 待保存的设置 ID 与文本值
     * @return 调用方负责提交或回滚并最终关闭的事务；校验失败由实现抛出异常
     */
    fun prepare(values: Map<String, String>): SettingsTransaction
}
