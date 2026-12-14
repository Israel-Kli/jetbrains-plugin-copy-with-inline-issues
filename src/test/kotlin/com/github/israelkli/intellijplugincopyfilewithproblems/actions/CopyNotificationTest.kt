package com.github.israelkli.intellijplugincopyfilewithproblems.actions

import com.github.israelkli.intellijplugincopyfilewithproblems.settings.PluginSettings
import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.notification.Notifications
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.Project
import com.intellij.testFramework.fixtures.BasePlatformTestCase

private class NotifyProbeAction : BaseFileAction() {
    override fun actionPerformed(e: AnActionEvent) {}

    fun notify(project: Project, lineCount: Int, issueCount: Int) =
        notifyCopyResult(project, lineCount, issueCount)
}

class CopyNotificationTest : BasePlatformTestCase() {

    private val probe = NotifyProbeAction()
    private val received = mutableListOf<Notification>()
    private var savedLevel = ""

    override fun setUp() {
        super.setUp()
        val state = PluginSettings.getInstance().state
        savedLevel = state.notificationLevel
        state.notificationLevel = "STATUS_BAR"
        project.messageBus.connect(testRootDisposable).subscribe(Notifications.TOPIC, object : Notifications {
            override fun notify(notification: Notification) {
                if (notification.groupId == "Copy with inline issues") received.add(notification)
            }
        })
    }

    override fun tearDown() {
        try {
            PluginSettings.getInstance().state.notificationLevel = savedLevel
        } finally {
            super.tearDown()
        }
    }

    private fun notifyAndCapture(issueCount: Int): Notification {
        received.clear()
        probe.notify(project, lineCount = 3, issueCount = issueCount)
        assertEquals("Exactly one copy notification should be shown", 1, received.size)
        return received.single()
    }

    fun testCopyWithIssuesIsInformation() {
        assertEquals(NotificationType.INFORMATION, notifyAndCapture(issueCount = 2).type)
    }

    // A clean copy is a successful copy, not something the user must act on.
    fun testCopyWithNoIssuesIsInformation() {
        assertEquals(NotificationType.INFORMATION, notifyAndCapture(issueCount = 0).type)
    }
}
