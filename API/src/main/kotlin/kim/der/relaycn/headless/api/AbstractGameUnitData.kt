/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api

/** 单位与 Mod 的只读目录，供宿主外的调用方查询，不传递游戏对象。 */
interface GameUnitCatalog {
    /** 本局是否启用 Mod 单位数据。 */
    val useMod: Boolean

    /** 按模块名分组的单位内部名与校验值，基础单位归入 [coreName]。 */
    fun getUnitData(coreName: String): Map<String, Map<String, Int>>

    /** 当前 Mod 加载过程及结果。 */
    fun getRwModLoadInfo(): List<String>
}

/**
 * Headless 仿真层的单位数据抽象。
 *
 * 用于在“基础单位数据 + Mod 单位数据”之间提供统一的读取与重载入口。
 * 具体实现通常会绑定到资源加载器/类加载器，因此调用方应在游戏模块初始化完成后再使用。
 *
 * ## 使用边界
 *
 * - [reloadUnitData] 可能触发底层资源扫描、缓存重建或 Mod 数据切换，不应放在高频路径
 * - [fastGameObjectList] 暴露的是底层单位对象列表视图，元素类型由游戏实现决定
 * - [getUnitData] 返回的嵌套映射结构沿用历史协议，不在该接口层转换为强类型对象
 *
 * @author Dr (dr@der.kim)
 * @date 2026-04-20
 */
interface AbstractGameUnitData : GameUnitCatalog {
    /**
     * 当前是否启用/使用 Mod 单位数据。
     *
     * 该字段通常由加载流程控制，调用方不应在运行期随意切换以避免缓存与资源状态不一致。
     * 是否立即切换底层缓存由实现决定；需要重建资源时应配合 [reloadUnitData] 使用。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-05
     */
    override var useMod: Boolean

    /**
     * 本局隔离加载器内的实时对象列表，仅供同一房间的引擎适配代码遍历。
     *
     * 元素由底层游戏持有，不能跨帧、跨房间缓存。外部调用方通过 [getUnitData] 读取单位校验信息。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-06-05
     */
    val fastGameObjectList: List<*>

    /**
     * 重新加载单位数据。
     *
     * 可能触发底层资源重新解析与缓存重建，调用方应避免在高频路径中调用。
     * 若底层 Mod 资源不可用或内存预留失败，异常语义由具体实现决定。
     *
     * @throws Exception 当底层资源加载、内存预留或缓存重建失败时可能抛出实现相关异常
     * @author Dr (dr@der.kim)
     * @date 2026-04-20
     */
    fun reloadUnitData()
}
