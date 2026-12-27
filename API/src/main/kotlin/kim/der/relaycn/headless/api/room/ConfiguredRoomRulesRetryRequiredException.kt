/*
 * Copyright 2020-2026 Dr (dr@der.kim) and contributors.
 */

package kim.der.relaycn.headless.api.room

/**
 * 原生房间规则重放遇到可恢复的配置前置条件失败。
 *
 * 该异常位于宿主与 Headless isolation 共享的 room contract 包中，供同一 [AbstractLinkRoomOps] 调用边界
 * 传递“固定 AI 尚未真实落位”这类可重试状态；普通运行时异常不得复用它，否则 `ServerRoom` 的普通失败 fallback
 * 会被错误绕过并长期挂起 matchmaking。
 *
 * @param message 诊断信息
 * @param cause 原始失败原因
 * @author Dr (dr@der.kim)
 * @date 2026-08-18
 */
class ConfiguredRoomRulesRetryRequiredException(
    message: String,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)
