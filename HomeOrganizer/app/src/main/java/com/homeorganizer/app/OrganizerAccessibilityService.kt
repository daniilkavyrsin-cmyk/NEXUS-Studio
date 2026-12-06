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
        val raw = prefs.getString("pairs", "").orEmpty()
        pairs = raw.lines().mapNotNull {
            val parts = it.split("\t")
            if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
        }
        if (pairs.isEmpty()) {
            prefs.edit().putString("action", "").apply()
            return
        }
        running = true
        index = 0
        handler.postDelayed({ performNext() }, 500)
    }

    private fun performNext() {
        if (index >= pairs.size) {
            getSharedPreferences("home_organizer", MODE_PRIVATE).edit().putString("action", "").apply()
            running = false
            return
        }
        val root = rootInActiveWindow
        if (root == null) {
            index++
            handler.postDelayed({ performNext() }, 500)
            return
        }
        val (sourceLabel, targetLabel) = pairs[index]
        val source = findIconBounds(root, sourceLabel)
        val target = findIconBounds(root, targetLabel)
        root.recycle()
        if (source == null || target == null || source == target) {
            index++
            handler.postDelayed({ performNext() }, 350)
            return
        }
        val path = Path().apply {
            moveTo(source.first, source.second)
            lineTo(source.first, source.second)
            lineTo(target.first, target.second)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 1050))
            .build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                index++
                handler.postDelayed({ performNext() }, 1100)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                index++
                handler.postDelayed({ performNext() }, 500)
            }
        }, handler)
    }

    private fun findIconBounds(root: AccessibilityNodeInfo, label: String): Pair<Float, Float>? {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        var best: Pair<Float, Float>? = null
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            val text = (node.text?.toString() ?: node.contentDescription?.toString()).orEmpty()
            if (text.equals(label, ignoreCase = true)) {
                var candidate = node
                var depth = 0
                while (candidate.parent != null && depth < 4) {
                    val parent = candidate.parent
                    if (parent == null) break
                    if (parent.isClickable) {
                        candidate = parent
                        break
                    }
                    candidate = parent
                    depth++
                }
                val rect = android.graphics.Rect()
                candidate.getBoundsInScreen(rect)
                if (rect.width() > 24 && rect.height() > 24) {
                    best = (rect.centerX().toFloat() to rect.centerY().toFloat())
                    if (candidate !== node) candidate.recycle()
                }
                if (node !== root) node.recycle()
                break
            }
            for (i in 0 until node.childCount) node.getChild(i)?.let { stack.add(it) }
            if (node !== root) node.recycle()
        }
        stack.forEach { it.recycle() }
        return best
    }

    override fun onInterrupt() {
        running = false
    }
}
