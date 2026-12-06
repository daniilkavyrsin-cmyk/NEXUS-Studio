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

        pairs = prefs.getString("pairs", "").orEmpty().lines().mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
        }
        if (pairs.isEmpty()) {
            prefs.edit().putString("action", "").apply()
            return
        }

        running = true
        index = 0
        handler.postDelayed({ performNext() }, 900)
    }

    private fun performNext() {
        if (index >= pairs.size) {
            getSharedPreferences("home_organizer", MODE_PRIVATE)
                .edit().putString("action", "").apply()
            running = false
            return
        }

        val root = rootInActiveWindow
        if (root == null) {
            skipPair(600)
            return
        }

        val (sourceLabel, targetLabel) = pairs[index]
        val source = findIconBounds(root, sourceLabel)
        val target = findIconBounds(root, targetLabel)
        root.recycle()

        if (source == null || target == null || source == target) {
            skipPair(450)
            return
        }

        // First segment keeps the finger down; the second continues the same pointer
        // to the target, so the launcher receives one continuous long-press-and-drag.
        val holdPath = Path().apply {
            moveTo(source.first, source.second)
            lineTo(source.first, source.second)
        }
        val holdStroke = GestureDescription.StrokeDescription(
            holdPath, 0, 750, true
        )
        val holdGesture = GestureDescription.Builder()
            .addStroke(holdStroke)
            .build()

        dispatchGesture(holdGesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                val dragPath = Path().apply {
                    moveTo(source.first, source.second)
                    lineTo(target.first, target.second)
                }
                val continuedStroke = holdStroke.continueStroke(
                    dragPath, 0, 650, false
                )
                val dragGesture = GestureDescription.Builder()
                    .addStroke(continuedStroke)
                    .build()

                dispatchGesture(dragGesture, object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        skipPair(1300)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        skipPair(700)
                    }
                }, handler)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                skipPair(700)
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
            val nodeText = node.text?.toString().orEmpty()
            val description = node.contentDescription?.toString().orEmpty()

            if (nodeText.equals(label, ignoreCase = true) ||
                description.equals(label, ignoreCase = true)) {
                var candidate = AccessibilityNodeInfo.obtain(node)
                repeat(5) {
                    if (candidate.isClickable) return@repeat
                    val parent = candidate.parent ?: return@repeat
                    candidate.recycle()
                    candidate = parent
                }
                val bounds = android.graphics.Rect()
                candidate.getBoundsInScreen(bounds)
                if (bounds.width() >= 24 && bounds.height() >= 24) {
                    result = bounds.centerX().toFloat() to bounds.centerY().toFloat()
                }
                candidate.recycle()
                node.recycle()
                break
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let(stack::add)
            }
            if (node !== root) node.recycle()
        }

        stack.forEach { it.recycle() }
        return result
    }

    override fun onInterrupt() {
        running = false
        handler.removeCallbacksAndMessages(null)
    }
}
