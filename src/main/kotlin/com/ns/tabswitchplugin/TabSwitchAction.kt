package com.ns.tabswitchplugin

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.asSequence
import com.intellij.openapi.ui.popup.JBPopup
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.ColoredListCellRenderer
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBScrollPane
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import javax.swing.JList

class TabSwitchAction : AnAction() {

    private var projectOnly = false

    private var list: JBList<VirtualFile> = JBList()
    private lateinit var popup: JBPopup

    init {
        list.cellRenderer = object : ColoredListCellRenderer<VirtualFile>() {
            override fun customizeCellRenderer(
                list: JList<out VirtualFile>, value: VirtualFile, index: Int, selected: Boolean, hasFocus: Boolean
            ) {
                append(value.presentableName)
            }
        }
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val fileEditorManager = FileEditorManager.getInstance(project)
        val openFiles = fileEditorManager.openFiles.toMutableList()

        initListListener(project, fileEditorManager, openFiles)
        showPopup(project, openFiles)
    }

    private fun initListListener(
        project: Project, fileEditorManager: FileEditorManager, openFiles: MutableList<VirtualFile>
    ) {
        for (listener in list.keyListeners) {
            list.removeKeyListener(listener)
        }
        list.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent?) {
                when (e?.keyChar?.lowercaseChar()) {
                    KeyEvent.VK_ENTER.toChar() -> openFile(fileEditorManager)
                    'c' -> closeFile(project, fileEditorManager, openFiles)
                    'o' -> closeOthers(project, fileEditorManager, openFiles)
                    'h' -> closeHidden(project, fileEditorManager, openFiles)
                    'f' -> changeFiltering(project, openFiles)
                }
            }
        })
    }

    private fun showPopup(project: Project, openFiles: MutableList<VirtualFile>) {
        val files = filterFiles(project, openFiles).toTypedArray()
        list.setListData(files)
        val scrollPane = JBScrollPane(list)

        popup = JBPopupFactory.getInstance().createComponentPopupBuilder(scrollPane, list).setTitle("Open Tabs")
            .setRequestFocus(true).setFocusable(true).createPopup()

        popup.showInFocusCenter()
        list.setSelectedValue(files[0], true)
    }

    private fun filterFiles(project: Project, openFiles: MutableList<VirtualFile>): MutableList<VirtualFile> {
        if (projectOnly) return openFiles.filter { file -> file.path.contains(project.basePath.toString()) }
            .toMutableList()

        return openFiles
    }

    private fun openFile(fileEditorManager: FileEditorManager) {
        list.selectedValue?.let {
            fileEditorManager.openFile(it)
        }

        popup.closeOk(null)
    }

    private fun closeFile(project: Project, fileEditorManager: FileEditorManager, openFiles: MutableList<VirtualFile>) {
        list.selectedValue?.let {
            fileEditorManager.closeFile(it)
            openFiles.remove(it)
        }

        reload(project, openFiles)
    }

    private fun closeOthers(
        project: Project, fileEditorManager: FileEditorManager, openFiles: MutableList<VirtualFile>
    ) {
        val selected = list.selectedValue
        selected?.let {
            openFiles.forEach { file ->
                if (file.name != it.name) fileEditorManager.closeFile(file)
            }
            openFiles.removeIf { file -> file.name != it.name }
        }
        reload(project, openFiles)
    }

    private fun closeHidden(
        project: Project, fileEditorManager: FileEditorManager, openFiles: MutableList<VirtualFile>
    ) {
        val filtered = list.model.asSequence().map { it.name }
        openFiles.forEach { file ->
            if (!filtered.contains(file.name)) fileEditorManager.closeFile(file)
        }
        openFiles.removeIf { !filtered.contains(it.name) }
        reload(project, openFiles)
    }

    private fun changeFiltering(
        project: Project, openFiles: MutableList<VirtualFile>
    ) {
        projectOnly = !projectOnly
        reload(project, openFiles)
    }

    private fun reload(
        project: Project, openFiles: MutableList<VirtualFile>
    ) {
        popup.closeOk(null)
        showPopup(project, openFiles)
    }
}
