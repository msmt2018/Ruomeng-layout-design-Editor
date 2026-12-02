package com.zerostudio.designer.ui.editor.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val toolBg = Color(0xFF1B1D22)
private val toolRaised = Color(0xFF252932)
private val toolDivider = Color(0xFF343A45)
private val toolFg = Color(0xFFE2E6ED)
private val toolMuted = Color(0xFF9AA2B1)
private val toolAccent = Color(0xFF82B1FF)
private val toolError = Color(0xFFFF7777)
private val toolWarning = Color(0xFFFFC66D)
private val toolSuccess = Color(0xFF72C995)

private data class ProblemRow(
    val severity: String,
    val title: String,
    val source: String,
    val location: String,
    val component: String
)

@Composable
fun DesignerProblemsToolWindow() {
    val problems = remember {
        listOf(
            ProblemRow("Warning", "Preview renderer is using the Demo adapter", "Preview", "Renderer · —", "root"),
            ProblemRow("Info", "No Android XML project is attached", "Project", "Workspace · —", "root"),
            ProblemRow("Warning", "Constraint anchors are not validated against an SDK model", "Layout", "activity_main.xml · 18", "title"),
            ProblemRow("Info", "Device profile values are local preview overrides", "Device", "Preview config · —", "root")
        )
    }
    var query by rememberSaveable { mutableStateOf("") }
    var severity by rememberSaveable { mutableStateOf("All") }
    var groupBySource by rememberSaveable { mutableStateOf(true) }
    val visible = problems.filter {
        (severity == "All" || it.severity == severity) &&
            (query.isBlank() || listOf(it.title, it.source, it.location, it.component).any { value -> value.contains(query, true) })
    }
    Column(Modifier.fillMaxSize().background(toolBg).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Inspection results", color = toolFg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${problems.count { it.severity == "Error" }} errors  ·  ${problems.count { it.severity == "Warning" }} warnings",
                color = toolMuted, fontSize = 8.sp)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("All", "Error", "Warning", "Info").forEach { item ->
                ToolFilter(item, severity == item) { severity = item }
            }
            Spacer(Modifier.weight(1f))
            Text("Group by source", color = toolMuted, fontSize = 8.sp)
            Switch(checked = groupBySource, onCheckedChange = { groupBySource = it }, modifier = Modifier.size(width = 34.dp, height = 20.dp))
        }
        ToolSearch(query, { query = it }, "Filter inspection results…", Modifier.fillMaxWidth().padding(vertical = 7.dp))
        HorizontalDivider(color = toolDivider)
        if (visible.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No inspection results match this filter.", color = toolMuted, fontSize = 9.sp)
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                val rows = if (groupBySource) visible.groupBy { it.source }.toList() else listOf("All sources" to visible)
                rows.forEach { (source, items) ->
                    Text(source.uppercase(), Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 4.dp),
                        color = toolMuted, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .6.sp)
                    items.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                                .clickable(role = Role.Button) { query = item.component }
                                .padding(horizontal = 7.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(severityGlyph(item.severity), color = severityColor(item.severity), fontSize = 11.sp)
                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                Text(item.title, color = toolFg, fontSize = 9.sp)
                                Text("${item.location}  ·  ${item.component}", color = toolMuted, fontSize = 7.sp)
                            }
                            Text("›", color = toolMuted, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = toolDivider)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${visible.size} of ${problems.size} results", color = toolMuted, fontSize = 8.sp)
            Spacer(Modifier.weight(1f))
            Text("Demo diagnostics · not SDK validation", color = toolMuted, fontSize = 7.sp)
        }
    }
}

@Composable
fun DesignerBuildToolWindow() {
    val initialOutput = listOf(
        "> Layout Editor session initialized",
        "> Configuration: Pixel 8 Pro · API 35",
        "> Document provider: DemoLayoutDocument",
        "> Renderer: DemoPreviewAdapter",
        "BUILD INFO: No Gradle build is attached to this preview session."
    )
    val output = remember { mutableStateListOf<String>().apply { addAll(initialOutput) } }
    var query by rememberSaveable { mutableStateOf("") }
    var channel by rememberSaveable { mutableStateOf("All") }
    var followOutput by rememberSaveable { mutableStateOf(true) }
    val channels = listOf("All", "Build", "Sync", "Preview")
    val visible = output.filter { line ->
        (channel == "All" || line.contains(channel, true) || (channel == "Preview" && line.contains("Renderer", true))) &&
            (query.isBlank() || line.contains(query, true))
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF17191E)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Build output", color = toolFg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("No task running", color = toolMuted, fontSize = 8.sp)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            channels.forEach { ToolFilter(it, channel == it) { channel = it } }
            Spacer(Modifier.weight(1f))
            Text("Follow", color = toolMuted, fontSize = 8.sp)
            Switch(checked = followOutput, onCheckedChange = { followOutput = it }, modifier = Modifier.size(width = 34.dp, height = 20.dp))
            Text("Clear", Modifier.clip(RoundedCornerShape(4.dp)).clickable(role = Role.Button) { output.clear() }
                .padding(horizontal = 7.dp, vertical = 5.dp), color = toolAccent, fontSize = 8.sp)
        }
        ToolSearch(query, { query = it }, "Search build output…", Modifier.fillMaxWidth().padding(vertical = 7.dp))
        HorizontalDivider(color = toolDivider)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            visible.forEachIndexed { index, line ->
                Text(
                    line,
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    color = when {
                        line.startsWith("BUILD INFO") -> toolWarning
                        line.startsWith(">") -> toolAccent
                        else -> toolFg
                    },
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            if (visible.isEmpty()) Text("No output matches this filter.", color = toolMuted, fontSize = 8.sp)
        }
        HorizontalDivider(color = toolDivider)
        Text(if (followOutput) "Output follow enabled · ${output.size} lines" else "Output follow paused · ${output.size} lines",
            Modifier.padding(top = 6.dp), color = toolMuted, fontSize = 7.sp)
        Text("This window displays session diagnostics only; it does not invoke Gradle.", color = toolMuted, fontSize = 7.sp)
    }
}

private data class LogEntry(val time: String, val level: String, val tag: String, val message: String)

@Composable
fun DesignerLogcatToolWindow() {
    val logs = remember {
        mutableStateListOf(
            LogEntry("06:24:51.104", "I", "DesignerSession", "Preview session created"),
            LogEntry("06:24:51.226", "D", "DeviceProfile", "Loaded Pixel 8 Pro · API 35"),
            LogEntry("06:24:51.492", "W", "PreviewAdapter", "Using Demo renderer; Layoutlib is not connected"),
            LogEntry("06:24:52.018", "I", "EditorDocument", "activity_main.xml loaded from demo provider"),
            LogEntry("06:24:52.341", "D", "SceneSnapshot", "Hit-test index initialized")
        )
    }
    var query by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf("V") }
    var paused by rememberSaveable { mutableStateOf(false) }
    var levelExpanded by remember { mutableStateOf(false) }
    val levels = listOf("V", "D", "I", "W", "E")
    val visible = logs.filter { entry ->
        (level == "V" || levels.indexOf(entry.level) >= levels.indexOf(level)) &&
            (query.isBlank() || listOf(entry.time, entry.level, entry.tag, entry.message).any { it.contains(query, true) })
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF17191E)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Logcat", color = toolFg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${visible.size} entries", color = toolMuted, fontSize = 8.sp)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box {
                Text("Level: ${level}  ▾", Modifier.clip(RoundedCornerShape(4.dp)).background(toolRaised)
                    .clickable(role = Role.Button) { levelExpanded = true }.padding(horizontal = 8.dp, vertical = 6.dp),
                    color = toolFg, fontSize = 8.sp)
                DropdownMenu(levelExpanded, { levelExpanded = false }) {
                    levels.forEach { value ->
                        DropdownMenuItem(text = { Text(when(value) { "V" -> "Verbose"; "D" -> "Debug"; "I" -> "Info"; "W" -> "Warning"; else -> "Error" }, fontSize = 9.sp) },
                            onClick = { level = value; levelExpanded = false })
                    }
                }
            }
            ToolSearch(query, { query = it }, "Search tag or message…", Modifier.weight(1f))
            Text(if (paused) "Resume" else "Pause", Modifier.clip(RoundedCornerShape(4.dp))
                .clickable(role = Role.Button) { paused = !paused }.padding(horizontal = 7.dp, vertical = 6.dp),
                color = if (paused) toolWarning else toolAccent, fontSize = 8.sp)
            Text("Clear", Modifier.clip(RoundedCornerShape(4.dp)).clickable(role = Role.Button) { logs.clear() }
                .padding(horizontal = 7.dp, vertical = 6.dp), color = toolMuted, fontSize = 8.sp)
        }
        HorizontalDivider(Modifier.padding(top = 8.dp), color = toolDivider)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 5.dp)) {
            visible.forEach { entry ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                    Text(entry.time, Modifier.width(82.dp), color = toolMuted, fontSize = 7.sp, fontFamily = FontFamily.Monospace)
                    Text(entry.level, Modifier.width(16.dp), color = logLevelColor(entry.level), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Column(Modifier.weight(1f)) {
                        Text(entry.tag, color = toolAccent, fontSize = 7.sp, fontWeight = FontWeight.SemiBold)
                        Text(entry.message, color = toolFg, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            if (visible.isEmpty()) Text("No log entries match this filter.", color = toolMuted, fontSize = 8.sp)
        }
        HorizontalDivider(color = toolDivider)
        Text(if (paused) "Capture paused · local demo buffer" else "Live capture unavailable · local demo buffer",
            Modifier.padding(top = 6.dp), color = toolMuted, fontSize = 7.sp)
    }
}

@Composable
private fun ToolFilter(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(label, Modifier.clip(RoundedCornerShape(4.dp))
        .background(if (selected) Color(0xFF344C70) else toolRaised)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { role = Role.Button }
        .padding(horizontal = 8.dp, vertical = 5.dp),
        color = if (selected) Color.White else toolMuted, fontSize = 8.sp)
}

@Composable
private fun ToolSearch(value: String, onValue: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF111318)).padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("⌕", color = toolMuted, fontSize = 11.sp)
        BasicTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.padding(start = 7.dp).fillMaxWidth(),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = toolFg, fontSize = 8.sp),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(hint, color = toolMuted, fontSize = 8.sp)
                inner()
            }
        )
    }
}

private fun severityGlyph(severity: String) = when (severity) {
    "Error" -> "●"
    "Warning" -> "▲"
    else -> "ⓘ"
}

private fun severityColor(severity: String) = when (severity) {
    "Error" -> toolError
    "Warning" -> toolWarning
    else -> toolAccent
}

private fun logLevelColor(level: String) = when (level) {
    "E" -> toolError
    "W" -> toolWarning
    "I" -> toolSuccess
    else -> toolAccent
}
