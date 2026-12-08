package kim.der.relaycn.rwframework.plugin

/** 原生设置与插件设置在同一宿主线程事务内保存，禁止跨异步命令拆分提交。 */
interface GameSettings {
    /**
     * 校验原生设置变更并准备可回滚事务，此时不修改可见或持久化状态。
     *
     * 调用与后续提交均在宿主线程内完成；失败直接抛出，由协调器清理此前准备的事务。
     *
     * @param values 本次需要更新的原生设置 ID 与字符串值，不包含其他提供方的设置
     * @return 调用方必须提交或放弃并最终关闭的事务，回滚须恢复原值及其持久化状态
     */
    fun prepareSettings(values: Map<String, String>): SettingsTransaction
}
