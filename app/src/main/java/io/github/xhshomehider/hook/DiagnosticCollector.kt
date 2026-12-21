package io.github.xhshomehider.hook

import android.view.View
import io.github.xhshomehider.XLog
import io.github.xhshomehider.core.logic.XhsFeedMatcher
import java.util.concurrent.atomic.AtomicInteger

/**
 * 诊断辅助：仅在完整诊断日志（VERBOSE）模式且日志条数未达上限时输出单行诊断摘要。
 * 去重键与计数均绑定 XLog.policyGeneration()，切换日志策略或上限后自动重置。
 */
object DiagnosticCollector {
    private const val MAX_DUMPS_PER_GENERATION = 40
    private val lastGeneration = AtomicInteger(-1)
    private val dumpCount = AtomicInteger(0)

    fun maybeDump(
        root: View,
        fragName: String,
        method: String,
        match: XhsFeedMatcher.MatchResult,
        outerVpIndex: Int?
    ) {
        if (!HostBridgeClient.config.diagnosticEnabled || !XLog.isVerboseAvailable()) return
        try {
            val gen = XLog.policyGeneration()
            val prevGen = lastGeneration.get()
            if (prevGen != gen && lastGeneration.compareAndSet(prevGen, gen)) {
                dumpCount.set(0)
            }
            val dedupKey = "$gen|$method|$match|$outerVpIndex"
            if (root.getTag(HookAnchors.KEY_DUMPED) == dedupKey) return
            val seq = dumpCount.incrementAndGet()
            if (seq > MAX_DUMPS_PER_GENERATION) return
            root.setTag(HookAnchors.KEY_DUMPED, dedupKey)

            val loc = IntArray(2)
            try { root.getLocationOnScreen(loc) } catch (_: Throwable) {}
            val bounds = "[${loc[0]},${loc[1]}][${loc[0] + root.width},${loc[1] + root.height}]"
            XLog.d("DIAG #$seq $method frag=$fragName match=$match outerVp=$outerVpIndex bounds=$bounds")
        } catch (_: Throwable) {}
    }
}
