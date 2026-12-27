package kim.der.relaycn.headless.api

import kim.der.relaycn.headless.api.link.AbstractLinkGameFunction
import kim.der.relaycn.headless.api.link.AbstractLinkGameMap
import kim.der.relaycn.headless.api.link.AbstractLinkGameServerData
import kim.der.relaycn.headless.api.link.AbstractLinkGameValue
import kim.der.relaycn.headless.api.link.engine.AbstractLinkMissionEngine
import kim.der.relaycn.headless.api.player.AbstractLinkPlayerOps
import kim.der.relaycn.headless.api.room.AbstractLinkRoomOps
import kim.der.relaycn.headless.api.scripts.AbstractScriptRoot

/**
 * 一个已装配房间的游戏接口，由宿主选定房间后交给调用方。所有属性属于同一局，关房后停止使用。
 * 跨线程修改游戏状态须经 [AbstractGameFunction.suspendMainThreadOperations] 排到该局游戏线程。
 *
 * @property gameData 本帧及下一帧的指令队列
 * @property gameFunction 主线程调度、开局同步及指令提交
 * @property gameUnitData 本局单位注册表和 Mod 加载信息
 * @property gameScriptRoot 本局脚本入口
 * @property gameLinkValue 模拟帧、网络帧和玩家存活状态
 * @property gameLinkMap 地图尺寸与切图操作
 * @property gameLinkFunction 暂停、存档和战役室操作
 * @property gameLinkMissionEngine 任务进度与可信终局判定
 * @property gameLinkServerData 房间设置和玩家槽位数据
 * @property gamePlayerOps 槽位扩容、迁位和离线清理
 * @property gameRoomOps 多人开局与固定 AI 规则
 */
interface HeadlessGame {
    val gameData: AbstractGameData
    val gameFunction: AbstractGameFunction
    val gameUnitData: GameUnitCatalog
    val gameScriptRoot: AbstractScriptRoot
    val gameLinkValue: AbstractLinkGameValue
    val gameLinkMap: AbstractLinkGameMap
    val gameLinkFunction: AbstractLinkGameFunction
    val gameLinkMissionEngine: AbstractLinkMissionEngine
    val gameLinkServerData: AbstractLinkGameServerData
    val gamePlayerOps: AbstractLinkPlayerOps
    val gameRoomOps: AbstractLinkRoomOps

    /** 对局中同步所有玩家，开局前只刷新战役室展示。 */
    fun syncAllPlayers()

    /** 在当前房间广播战役室展示状态。 */
    fun refreshRoomDisplay()

    /** 在调用线程临时绑定本房间，正常返回或抛错时均恢复之前的上下文加载器。 */
    fun <T> runWithContextClassLoader(action: () -> T): T
}
