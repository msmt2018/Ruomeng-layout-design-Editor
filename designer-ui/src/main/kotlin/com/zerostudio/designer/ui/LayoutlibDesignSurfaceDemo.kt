package com.zerostudio.designer.ui

import android.util.Xml
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.xmlpull.v1.XmlPullParser

private const val DEMO_LAYOUT_ASSET = "layoutlib-demo/activity_designer.xml"

/** Android-process compatibility probe for the published Layoutlib artifacts. */
@Composable
fun LayoutlibDesignSurfaceDemo(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var xmlStatus by remember { mutableStateOf("Checking XML…") }
    var bridgeAvailable by remember { mutableStateOf(false) }
    var awtAvailable by remember { mutableStateOf(false) }
    var runtimeStatus by remember { mutableStateOf("Checking Layoutlib runtime…") }

    LaunchedEffect(context) {
        runCatching {
            context.assets.open(DEMO_LAYOUT_ASSET).buffered().use { input ->
                val parser = Xml.newPullParser()
                parser.setInput(input, "UTF-8")
                var count = 0
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG) count++
                }
                count
            }
        }.onSuccess {
            xmlStatus = "Parsed successfully · $it elements"
        }.onFailure {
            xmlStatus = "XML parse failed · ${it.javaClass.simpleName}: ${it.message}"
        }

        bridgeAvailable = runCatching {
            Class.forName("com.android.layoutlib.bridge.Bridge")
        }.isSuccess
        awtAvailable = runCatching {
            Class.forName("java.awt.image.BufferedImage")
        }.isSuccess
        runtimeStatus = when {
            !bridgeAvailable -> "Layoutlib Bridge class is not loadable"
            !awtAvailable -> "Desktop AWT is unavailable in this Android runtime"
            else -> "Bridge and AWT classes are present; render-session integration remains unverified"
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Layoutlib · Design Surface", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Android runtime compatibility experiment", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Runtime probe", style = MaterialTheme.typography.titleMedium)
                    ProbeRow("Sample XML", xmlStatus)
                    ProbeRow("Layoutlib Bridge", if (bridgeAvailable) "Available" else "Not loadable")
                    ProbeRow("java.awt BufferedImage", if (awtAvailable) "Available" else "Unavailable")
                    Text(runtimeStatus, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text("Design Surface", style = MaterialTheme.typography.titleLarge)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8ECF4))
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Preview · 360 × 800 dp", color = Color(0xFF27364B), fontWeight = FontWeight.SemiBold)
                        Text("Compose fallback", color = Color(0xFF53647B), style = MaterialTheme.typography.labelSmall)
                    }
                    Column(
                        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Welcome back", color = Color(0xFF182333), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("A sample Android layout", color = Color(0xFF657184))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE4E8EF)))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(44.dp).background(Color(0xFFDCE8FF), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Text("R", color = Color(0xFF2457A7), fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Ruomeng Designer", color = Color(0xFF182333), fontWeight = FontWeight.SemiBold)
                                Text("Layoutlib integration test", color = Color(0xFF657184), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
                    }
                }
            }
            Text(
                "This canvas is Compose UI, not an XML render. XML parsing verifies syntax only. " +
                    "A true Layoutlib result also requires a compatible Bridge, render session, resource resolver and platform runtime.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ProbeRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
