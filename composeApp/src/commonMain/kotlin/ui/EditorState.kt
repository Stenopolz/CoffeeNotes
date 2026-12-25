package ui

sealed interface EditorState<out T> {
    data object Loading : EditorState<Nothing>

    /** [item] is null when the editor creates a new item. */
    data class Ready<T>(val item: T?) : EditorState<T>
}
