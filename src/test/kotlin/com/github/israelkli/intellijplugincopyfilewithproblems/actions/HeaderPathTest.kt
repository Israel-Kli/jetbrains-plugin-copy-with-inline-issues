package com.github.israelkli.intellijplugincopyfilewithproblems.actions

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.nio.file.Files
import java.nio.file.Path

private class HeaderProbeAction : BaseFileAction() {
    override fun actionPerformed(e: AnActionEvent) {}

    fun headerFor(psiFile: PsiFile): String {
        val document = PsiDocumentManager.getInstance(psiFile.project).getDocument(psiFile)
            ?: throw AssertionError("Document should exist")
        return buildFileContentWithInlineIssues(psiFile, document, psiFile.project, psiFile.virtualFile)
            .content.lineSequence().first()
    }
}

class HeaderPathTest : BasePlatformTestCase() {

    private val probe = HeaderProbeAction()
    private val created = mutableListOf<Path>()

    override fun tearDown() {
        try {
            created.asReversed().forEach { it.toFile().deleteRecursively() }
        } finally {
            super.tearDown()
        }
    }

    private fun headerOfFileAt(path: Path): String {
        // Remember the topmost directory this test creates, so tearDown removes all of it.
        var top = path.parent
        while (top.parent != null && !Files.exists(top.parent)) top = top.parent
        if (!Files.exists(top)) created.add(top)

        Files.createDirectories(path.parent)
        Files.writeString(path, "plain text\n")
        created.add(path)

        val virtualFile = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(path)
            ?: throw AssertionError("File should be visible to the VFS: $path")
        val psiFile = PsiManager.getInstance(project).findFile(virtualFile)
            ?: throw AssertionError("PSI file should exist: $path")
        return probe.headerFor(psiFile)
    }

    private fun basePath(): String = project.basePath ?: throw AssertionError("Project should have a base path")

    fun testFileInsideProjectGetsProjectRelativePath() {
        val header = headerOfFileAt(Path.of(basePath(), "headerPathTest", "inside.txt"))

        assertEquals("// File: headerPathTest/inside.txt", header)
    }

    fun testFileInSiblingDirectorySharingThePrefixKeepsItsFullPath() {
        // "<base>-sibling" starts with the same characters as the project
        // directory without being inside it.
        val sibling = Path.of(basePath() + "-sibling", "notes.txt")

        val header = headerOfFileAt(sibling)

        assertEquals("// File: ${sibling.toString().replace('\\', '/')}", header)
    }
}
