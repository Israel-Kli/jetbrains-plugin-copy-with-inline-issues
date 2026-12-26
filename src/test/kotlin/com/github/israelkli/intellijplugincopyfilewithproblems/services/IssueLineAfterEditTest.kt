package com.github.israelkli.intellijplugincopyfilewithproblems.services

import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/** Reports the word "bad" wherever it appears. */
class BadWordInspection : LocalInspectionTool() {
    override fun getShortName() = "BadWordTest"
    override fun getDisplayName() = "Bad word test"
    override fun getGroupDisplayName() = "Test"
    override fun isEnabledByDefault() = true

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): PsiElementVisitor = object : PsiElementVisitor() {
        override fun visitElement(element: PsiElement) {
            if (element.firstChild != null) return
            for (match in Regex("bad").findAll(element.text)) {
                holder.registerProblem(element, TextRange.from(match.range.first, match.value.length), "Bad word")
            }
        }
    }
}

class IssueLineAfterEditTest : BasePlatformTestCase() {

    private fun highlight(fileName: String, text: String): Document {
        myFixture.enableInspections(BadWordInspection())
        myFixture.configureByText(fileName, text)
        myFixture.doHighlighting()
        return myFixture.editor.document
    }

    private fun insert(document: Document, offset: Int, text: String) =
        WriteCommandAction.runWriteCommandAction(project) {
            document.insertString(offset, text)
            PsiDocumentManager.getInstance(project).commitDocument(document)
        }

    private fun linesWithIssues(document: Document, firstLine: Int = 0, lastLine: Int = document.lineCount - 1): Set<Int> =
        ProblemDetectionService().findProblemsForFile(
            myFixture.file, document,
            document.getLineStartOffset(firstLine), document.getLineEndOffset(lastLine)
        ).keys

    // Guards the harness: if the word is never highlighted, the tests below prove nothing.
    fun testIssueIsOnItsLineBeforeAnEdit() {
        assertEquals(setOf(1), linesWithIssues(highlight("before.txt", "first\nbad\nlast")))
    }

    fun testIssueMovesWithItsLineWhenALineIsAddedAbove() {
        val document = highlight("added.txt", "first\nbad\nlast")
        insert(document, 0, "new line\n")
        assertEquals(setOf(2), linesWithIssues(document))
    }

    fun testIssueInTheSelectionIsFoundWhenALineIsAddedAbove() {
        val document = highlight("selection.txt", "first\nbad\nlast")
        insert(document, 0, "new line\n")
        assertEquals(setOf(2), linesWithIssues(document, firstLine = 2, lastLine = 2))
    }
}
