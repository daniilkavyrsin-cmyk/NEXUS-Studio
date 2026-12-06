package com.homeorganizer.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class OrganizerAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var pairs: List<Pair<String, String>> = emptyList()
    private var index = 0

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || running) return
        val prefs = getSharedPreferences("home_organizer", MODE_PRIVATE)
        if (prefs.getString("action", "") != "organize") return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg != "com.miui.home" && pkg != "com.mi.android.globallauncher") return
        pairs = prefs.getString("pairs", "").orEmpty().lines().mapNotNull {
            val parts = it.split("\t")
            if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
        }
        if (pairs.isEmpty()) {
            prefs.edit().putString("action", "").apply()
            return
        }
        running = true
        index = 0
        handler.postDelayed({ performNext() }, 600)
    }

    private fun performNext() {
        if (index >= pairs.size) {
            getSharedPreferences("home_organizer", MODE_PRIVATE).edit().putString("action", "").apply()
            running = false
            return
        }
        val root = rootInActiveWindow
        if (root == null) {
            skipPair(500)
            return
        }
        val (sourceLabel, targetLabel) = pairs[index]
        val source = findIconBounds(root, sourceLabel)
        val target = findIconBounds(root, targetLabel)
        root.recycle()
        if (source == null || target == null || source == target) {
            skipPair(350)
            return
        }

        // Hold the source icon first so HyperOS enters drag mode, then drop it on the target.
        val holdPath = Path().apply { moveTo(source.first, source.second) }
        val hold = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(holdPath, 0, 650))
            .build()
        dispatchGesture(hold, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                val dragPath = Path().apply {
                    moveTo(source.first, source.second)
                    lineTo(target.first, target.second)
                }
                val drag = GestureDescription.Builder()
                    .addStroke(GestureDescription.StrokeDescription(dragPath, 0, 700))
                    .build()
                dispatchGesture(drag, object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        skipPair(1200)
                    }
                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        skipPair(600)
                    }
                }, handler)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                skipPair(600)
            }
        }, handler)
    }

    private fun skipPair(delay: Long) {
        index++
        handler.postDelayed({ performNext() }, delay)
    }

    private fun findIconBounds(root: AccessibilityNodeInfo, label: String): Pair<Float, Float>? {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        var result: Pair<Float, Float>? = null
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            val text = (node.text?.toString() ?: node.contentDescription?.toString()).orEmpty()
            if (text.equals(label, ignoreCase = true)) {
                var candidate = node
                var depth = 0
                while (depth < 4) {
                    val parent = candidate.parent ?: break
                    if (candidate !== node) candidate.recycle()
                    candidate = parent
                    depth++
                    if (candidate.isClickable) break
                }
                val rect = android.graphics.Rect()
                candidate.getBoundsInScreen(rect)
                if (rect.width() > 24 && rect.height() > 24) {
                    result = rect.centerX().toFloat() to rect.centerY().toFloat()
                }
                if (candidate !== node) candidate.recycle()
                if (node !== root) node.recycle()
                break
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { stack.add(it) }
            }
            if (node !== root) node.recycle()
        }
        stack.forEach { it.recycle() }
        return result
    }

    override fun onInterrupt() {
        running = false
    }
}
