package com.github.israelkli.intellijplugincopyfilewithproblems.services

import com.intellij.codeInspection.InspectionManager
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.codeInspection.ProblemHighlightType
import com.intellij.profile.codeInspection.InspectionProjectProfileManager
import com.intellij.psi.PsiFile
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/** Reports the whole file with a template that uses the platform's `#ref` placeholder. */
class RefTemplateInspection : LocalInspectionTool() {
    override fun getShortName() = "AaaRefTemplateTest"
    override fun getDisplayName() = "Ref template test"
    override fun getGroupDisplayName() = "Test"
    override fun isEnabledByDefault() = true

    override fun checkFile(file: PsiFile, manager: InspectionManager, isOnTheFly: Boolean): Array<ProblemDescriptor>? {
        val element = file.firstChild ?: return null
        return arrayOf(
            manager.createProblemDescriptor(element, "Suspicious text #ref", isOnTheFly, null, ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
        )
    }
}

class InspectionMessageTest : BasePlatformTestCase() {

    private fun inspectionMessages(): List<String> {
        myFixture.enableInspections(RefTemplateInspection())
        val psiFile = myFixture.configureByText("sample.txt", "hello")
        val document = psiFile.viewProvider.document ?: throw AssertionError("Document should exist")

        val tools = InspectionProjectProfileManager.getInstance(project).currentProfile.getInspectionTools(psiFile)
        println("Profile tools for sample.txt: ${tools.size}; first five: ${tools.take(5).map { it.shortName }}")

        return ProblemDetectionService().findProblemsForFile(psiFile, document, 0, document.textLength)
            .values.flatten()
            .filter { it.severity == "INSPECTION" }
            .map { it.message }
    }

    // Guards the harness: if the inspection never runs, the test below proves nothing.
    fun testEnabledInspectionIsReported() {
        val messages = inspectionMessages()
        assertTrue("Expected a report from the enabled inspection, got $messages", messages.any { it.startsWith("Suspicious text") })
    }

    fun testPlaceholderIsReplacedWithTheReportedText() {
        val message = inspectionMessages().single { it.startsWith("Suspicious text") }
        assertEquals("Suspicious text hello", message)
    }
}
