package com.zerostudio.designer.ui.editor.catalog

/**
 * Replaceable component metadata seam.
 *
 * This registry describes the read-only demo catalog and editor property metadata only.
 * It deliberately does not create Android Views, Compose widget wrappers, or insert nodes.
 */
data class DesignerPropertyDefinition(
    val name: String,
    val label: String = name.substringAfterLast(':'),
    val defaultValue: String = "",
    val choices: List<String> = emptyList(),
    val description: String = ""
)

data class DesignerComponentDefinition(
    val type: String,
    val category: String,
    val description: String,
    val properties: List<DesignerPropertyDefinition> = emptyList()
)

interface DesignerComponentRegistry {
    fun categories(): List<String>
    fun all(): List<DesignerComponentDefinition>
    fun find(type: String): DesignerComponentDefinition?
    fun query(category: String, text: String): List<DesignerComponentDefinition>
}

/** Built-in placeholder catalog; replace with migrated Android designer metadata later. */
object DemoDesignerComponentRegistry : DesignerComponentRegistry {
    private val definitions = listOf(
        DesignerComponentDefinition("TextView", "Text", "Displays text content", listOf(
            DesignerPropertyDefinition("android:text", "Text", "TextView"),
            DesignerPropertyDefinition("android:textSize", "Text size", "14sp"),
            DesignerPropertyDefinition("android:textColor", "Text color", "#FF000000")
        )),
        DesignerComponentDefinition("EditText", "Text", "Editable text field", listOf(
            DesignerPropertyDefinition("android:hint", "Hint", "Enter text"),
            DesignerPropertyDefinition("android:inputType", "Input type", "text", listOf("text", "textEmailAddress", "number", "textPassword"))
        )),
        DesignerComponentDefinition("Button", "Buttons", "Standard action button", listOf(
            DesignerPropertyDefinition("android:text", "Text", "Button"),
            DesignerPropertyDefinition("android:enabled", "Enabled", "true", listOf("true", "false"))
        )),
        DesignerComponentDefinition("ImageButton", "Buttons", "Image-based action"),
        DesignerComponentDefinition("CheckBox", "Buttons", "Independent selection", listOf(
            DesignerPropertyDefinition("android:checked", "Checked", "false", listOf("true", "false"))
        )),
        DesignerComponentDefinition("RadioButton", "Buttons", "Single-choice selection", listOf(
            DesignerPropertyDefinition("android:checked", "Checked", "false", listOf("true", "false"))
        )),
        DesignerComponentDefinition("Switch", "Buttons", "Binary setting control", listOf(
            DesignerPropertyDefinition("android:checked", "Checked", "false", listOf("true", "false"))
        )),
        DesignerComponentDefinition("ImageView", "Common", "Displays image resources", listOf(
            DesignerPropertyDefinition("android:contentDescription", "Content description")
        )),
        DesignerComponentDefinition("ProgressBar", "Widgets", "Progress indication", listOf(
            DesignerPropertyDefinition("android:indeterminate", "Indeterminate", "true", listOf("true", "false"))
        )),
        DesignerComponentDefinition("SeekBar", "Widgets", "Adjustable value"),
        DesignerComponentDefinition("RecyclerView", "Widgets", "Recycling item container"),
        DesignerComponentDefinition("WebView", "Widgets", "Web content surface"),
        DesignerComponentDefinition("LinearLayout", "Layouts", "Linear child arrangement", listOf(
            DesignerPropertyDefinition("android:orientation", "Orientation", "vertical", listOf("horizontal", "vertical")),
            DesignerPropertyDefinition("android:gravity", "Gravity", "top", listOf("top", "center", "bottom", "start", "end"))
        )),
        DesignerComponentDefinition("ConstraintLayout", "Layouts", "Constraint-based arrangement"),
        DesignerComponentDefinition("FrameLayout", "Layouts", "Stacked child container"),
        DesignerComponentDefinition("GridLayout", "Layouts", "Grid child arrangement", listOf(
            DesignerPropertyDefinition("android:columnCount", "Column count", "2")
        )),
        DesignerComponentDefinition("ScrollView", "Containers", "Vertical scrolling container"),
        DesignerComponentDefinition("HorizontalScrollView", "Containers", "Horizontal scrolling container"),
        DesignerComponentDefinition("CardView", "Containers", "Elevated content container"),
        DesignerComponentDefinition("NestedScrollView", "Containers", "Nested scrolling container")
    )

    override fun categories(): List<String> = listOf("Common") + definitions.map { it.category }.distinct()
    override fun all(): List<DesignerComponentDefinition> = definitions
    override fun find(type: String): DesignerComponentDefinition? = definitions.firstOrNull { it.type == type }
    override fun query(category: String, text: String): List<DesignerComponentDefinition> =
        definitions.filter { item ->
            (category == "Common" && item.category == "Common" || category != "Common" && item.category == category) &&
                (text.isBlank() || item.type.contains(text, true) ||
                    item.description.contains(text, true) ||
                    item.properties.any { it.name.contains(text, true) || it.label.contains(text, true) })
        }
}
