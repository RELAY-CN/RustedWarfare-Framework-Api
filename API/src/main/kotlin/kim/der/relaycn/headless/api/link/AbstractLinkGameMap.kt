/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.link

import kim.der.relaycn.headless.model.MapType

/**
 * Headless 游戏地图状态入口。
 *
 * 该接口提供当前地图加载状态、地图尺寸与地图切换能力。
 * 尺寸字段通常来自底层地图对象，调用方应先通过 [load] 判断地图是否已经完成加载。
 *
 * @author Dr (dr@der.kim)
 * @date 2026-05-29
 */
interface AbstractLinkGameMap {
    /**
     * 地图是否已经加载。
     *
     * 为 `false` 时，尺寸字段可能仍是默认值或上一次地图的残留值。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val load: Boolean

    /**
     * 地图宽度（格子数）。
     *
     * 该值不等同于像素宽度；像素宽度应读取 [widthInPixels]。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val width: Int

    /**
     * 地图高度（格子数）。
     *
     * 该值不等同于像素高度；像素高度应读取 [heightInPixels]。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val height: Int

    /**
     * 地图宽度（像素）。
     *
     * 用于需要与单位坐标、镜头或碰撞边界对齐的运行期计算。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val widthInPixels: Float

    /**
     * 地图高度（像素）。
     *
     * 用于需要与单位坐标、镜头或碰撞边界对齐的运行期计算。
     *
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    val heightInPixels: Float

    /**
     * 设置当前房间地图。
     *
     * 调用该方法可能触发底层地图解析、资源加载或房间状态变更。
     * [mapType] 决定 [mapName] 如何被解释，例如默认地图、MOD 地图或自定义地图。
     *
     * @param mapName 地图名或地图路径，具体语义由 [mapType] 决定
     * @param mapType 地图来源类型
     * @author Dr (dr@der.kim)
     * @date 2026-05-29
     */
    fun setMap(
        mapName: String,
        mapType: MapType,
    )
}
