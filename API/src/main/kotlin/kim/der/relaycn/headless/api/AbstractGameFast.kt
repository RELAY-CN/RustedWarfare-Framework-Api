/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api

/**
 * Headless 高频路径快捷能力。
 *
 * 该接口收纳少量需要绕开反射或 ASM 查找的热点操作，让注入层可以直接调用稳定的 Kotlin 门面。
 * 实现通常绑定到底层游戏类加载器，调用方应通过 `AbstractGameModule.gameFast` 获取当前模块对应实例。
 *
 * ## 使用边界
 *
 * - 该接口只适合承载高频、低分配、语义稳定的快捷入口
 * - 不应把普通业务流程或一次性初始化逻辑塞入这里
 * - 返回值必须保持与底层游戏包处理语义一致，避免破坏协议链路
 *
 * @author Dr (dr@der.kim)
 * @date 2025-02-09
 */
interface AbstractGameFast {
    /**
     * 判断指定游戏网络包是否应被过滤。
     *
     * [packet] 类型由底层游戏网络栈决定。实现应只读取包状态或执行必要的协议判定，
     * 不应在该入口中修改房间状态；返回 `true` 表示该包已被过滤或不应继续进入后续处理链。
     *
     * @param packet 底层游戏网络包对象
     * @return `true` 表示过滤该包；`false` 表示允许继续处理
     * @author Dr (dr@der.kim)
     * @date 2025-02-09
     */
    fun filteredPacket(packet: Any): Boolean
}
