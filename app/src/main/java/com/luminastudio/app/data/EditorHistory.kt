package com.luminastudio.app.data

/** Simple bounded undo/redo stack for immutable [EditState] snapshots. */
class EditorHistory(
    initial: EditState = EditState(),
    private val maxEntries: Int = 30,
) {
    private val undoStack = ArrayDeque<EditState>()
    private val redoStack = ArrayDeque<EditState>()

    var current: EditState = initial
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun commit(next: EditState) {
        if (next == current) return
        undoStack.addLast(current)
        if (undoStack.size > maxEntries) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        current = next
    }

    fun undo(): EditState? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): EditState? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }

    fun reset(state: EditState = EditState()) {
        undoStack.clear()
        redoStack.clear()
        current = state
    }
}
