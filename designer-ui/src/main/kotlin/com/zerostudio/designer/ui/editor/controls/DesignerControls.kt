package com.zerostudio.designer.ui.editor.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Reusable IDE-style action control with explicit accessibility role. */
@Composable
fun DesignerControlButton(
    label: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Text(
        label,
        modifier.clip(RoundedCornerShape(4.dp))
            .background(if (selected) Color(0xFF30496D) else Color(0xFF252932))
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        color = if (enabled) Color(0xFFE2E6ED) else Color(0xFF727987),
        fontSize = 9.sp
    )
}

/** Reusable catalog row; intentionally describes metadata and does not insert widgets. */
@Composable
fun DesignerCatalogItem(
    name: String,
    description: String,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) Color(0xFF293B56) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 5.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(27.dp).clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF2A303B)),
            contentAlignment = Alignment.Center
        ) {
            Text(name.take(1).uppercase(), color = Color(0xFF82B1FF), fontSize = 11.sp)
        }
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(name, color = Color(0xFFE2E4E9), fontSize = 9.sp)
            Text(description, color = Color(0xFF9AA2B1), fontSize = 7.sp)
        }
        Text("Demo", color = Color(0xFF9AA2B1), fontSize = 7.sp)
    }
}

/** Property editor supporting either constrained choice lists or free-form values. */
@Composable
fun DesignerPropertyControl(
    name: String,
    value: String,
    choices: List<String> = emptyList(),
    enabled: Boolean = true,
    onValueChange: (String) -> Unit
) {
    var expanded by remember(name) { mutableStateOf(false) }
    var input by remember(value) { mutableStateOf(value) }
    var customMode by remember(name, value) { mutableStateOf(false) }
    val isDimension = (
        name.contains("margin", ignoreCase = true) ||
            name.contains("padding", ignoreCase = true) ||
            name.contains("width", ignoreCase = true) ||
            name.contains("height", ignoreCase = true) ||
            name.contains("textSize", ignoreCase = true) ||
            Regex("-?\\d+(?:\\\\.\\d+)?(?:dp|sp|px)").matches(value)
        )
    var dimensionUnit by remember(name) {
        mutableStateOf(Regex("[a-zA-Z]+$").find(value)?.value?.takeIf { it in setOf("dp", "sp", "px") } ?: "dp")
    }
    val dimensionNumber = Regex("^-?\\d+(?:\\\\.\\d+)?").find(value)?.value ?: "0"
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(.9f), color = Color(0xFF9AA2B1), fontSize = 8.sp)
        if (choices.isNotEmpty() && !customMode) {
            Box(Modifier.weight(1.1f)) {
                Text(
                    "$value  ▾",
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF15171B))
                        .clickable(enabled = enabled) { expanded = true }
                        .padding(6.dp),
                    color = Color(0xFFE2E4E9), fontSize = 8.sp, fontFamily = FontFamily.Monospace
                )
                DropdownMenu(expanded, { expanded = false }) {
                    choices.forEach { choice ->
                        DropdownMenuItem(
                            text = { Text(choice, fontSize = 9.sp) },
                            onClick = { onValueChange(choice); expanded = false }
                        )
                    }
                    DropdownMenuItem(text = { Text("Custom value…", fontSize = 9.sp) }, onClick = {
                        customMode = true
                        expanded = false
                    })
                }
            }
        } else if (isDimension) {
            Row(Modifier.weight(1.1f), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = dimensionNumber,
                    onValueChange = { number ->
                        if (number.isEmpty() || number.matches(Regex("-?\\d*(?:\\\\.\\d*)?"))) {
                            onValueChange(number + dimensionUnit)
                        }
                    },
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp))
                        .background(Color(0xFF15171B)).padding(6.dp),
                    enabled = enabled,
                    singleLine = true,
                    textStyle = TextStyle(color = Color(0xFFE2E4E9), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                )
                Box {
                    Text(
                        dimensionUnit,
                        Modifier.clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                            .background(Color(0xFF252932)).clickable(enabled = enabled) { expanded = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        color = Color(0xFFE2E4E9), fontSize = 8.sp
                    )
                    DropdownMenu(expanded, { expanded = false }) {
                        listOf("dp", "sp", "px").forEach { unit ->
                            DropdownMenuItem(text = { Text(unit, fontSize = 9.sp) }, onClick = {
                                dimensionUnit = unit
                                onValueChange(dimensionNumber + unit)
                                expanded = false
                            })
                        }
                    }
                }
            }
        } else {
            BasicTextField(
                value = input,
                onValueChange = { input = it; onValueChange(it) },
                modifier = Modifier.weight(1.1f).clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF15171B)).padding(6.dp),
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(color = Color(0xFFE2E4E9), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            )
        }
    }
}
