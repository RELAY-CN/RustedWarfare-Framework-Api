/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.scripts

/**
 * 当前房间的脚本入口。宿主负责在隔离加载器内初始化底层脚本环境。
 *
 * @property multiplayer 与本房间共用的多人脚本，在房间初始化后使用
 *
 * @author Dr (dr@der.kim)
 * @date 2025-05-19
 */
interface AbstractScriptRoot {
    val multiplayer: AbstractScriptMultiPlayer
}
