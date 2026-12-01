package com.example.jarvisassistant

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class JarvisAccessibilityService : AccessibilityService() {

    companion object {
        var targetApp: String = ""
        var targetPerson: String = ""
        var messageToSend: String = ""
        var isTaskPending: Boolean = false
        private var step = 0
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isTaskPending || event == null) return

        val packageName = event.packageName?.toString() ?: return
        val rootNode = rootInActiveWindow ?: return

        // যদি ইনস্টাগ্রাম খোলা থাকে
        if (packageName == "com.instagram.android" && targetApp == "instagram") {
            automateInstagramMessage(rootNode)
        }
    }

    private fun automateInstagramMessage(rootNode: AccessibilityNodeInfo) {
        when (step) {
            0 -> {
                // ধাপ ১: ইনস্টাগ্রামের মেসেজ বা সার্চ বাটনে ক্লিক করা
                val messageBtn = findNodeByDescription(rootNode, "Message") 
                    ?: findNodeByDescription(rootNode, "Search and explore")
                if (messageBtn != null) {
                    performClick(messageBtn)
                    step = 1
                }
            }
            1 -> {
                // ধাপ ২: সার্চ বক্স খুঁজে বের করে প্রাপকের নাম (যেমন: Debtanu) টাইপ করা
                val searchInput = findEditText(rootNode)
                if (searchInput != null) {
                    typeText(searchInput, targetPerson)
                    step = 2
                }
            }
            2 -> {
                // ধাপ ৩: সার্চ রেজাল্ট থেকে নামের ওপর ক্লিক করা
                val userRow = findNodeByText(rootNode, targetPerson)
                if (userRow != null) {
                    performClick(userRow)
                    step = 3
                }
            }
            3 -> {
                // ধাপ ৪: মেসেজ বক্সে মেসেজ (যেমন: Hi) লেখা
                val msgBox = findEditText(rootNode)
                if (msgBox != null) {
                    typeText(msgBox, messageToSend)
                    step = 4
                }
            }
            4 -> {
                // ধাপ ৫: Send বাটনে ক্লিক করা এবং কাজ শেষ করা
                val sendBtn = findNodeByText(rootNode, "Send")
                if (sendBtn != null) {
                    performClick(sendBtn)
                    resetTask() // কাজ সম্পন্ন!
                }
            }
        }
    }

    // নোড খুঁজে বের করার সহায়ক ফাংশনগুলো
    private fun findNodeByText(root: AccessibilityNodeInfo, text: String): AccessibilityNodeInfo? {
        val list = root.findAccessibilityNodeInfosByText(text)
        return list.firstOrNull()
    }

    private fun findNodeByDescription(root: AccessibilityNodeInfo, desc: String): AccessibilityNodeInfo? {
        if (root.contentDescription?.toString()?.contains(desc, ignoreCase = true) == true) {
            return root
        }
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val result = findNodeByDescription(child, desc)
            if (result != null) return result
        }
        return null
    }

    private fun findEditText(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (root.className == "android.widget.EditText") return root
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val result = findEditText(child)
            if (result != null) return result
        }
        return null
    }

    private fun performClick(node: AccessibilityNodeInfo) {
        var clickableNode: AccessibilityNodeInfo? = node
        while (clickableNode != null && !clickableNode.isClickable) {
            clickableNode = clickableNode.parent
        }
        clickableNode?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun typeText(node: AccessibilityNodeInfo, text: String) {
        val arguments = Bundle()
        arguments.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    private fun resetTask() {
        isTaskPending = false
        step = 0
        targetApp = ""
        targetPerson = ""
        messageToSend = ""
    }

    override fun onInterrupt() {}
}
