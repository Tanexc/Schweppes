package ru.mephi.schweppes.feature.snepsworkbench

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.mephi.schweppes.tool.sneps.application.service.CommandLanguage
import ru.mephi.schweppes.tool.sneps.dto.CanvasEdgeDto
import ru.mephi.schweppes.tool.sneps.dto.CanvasGraphDto
import ru.mephi.schweppes.tool.sneps.dto.CanvasNodeDto
import ru.mephi.schweppes.tool.sneps.dto.InferenceJournalEventDto
import ru.mephi.schweppes.tool.sneps.dto.NodeInspectorDto
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun SnepsWorkbenchScreen(component: SnepsWorkbenchComponent) {
    var graph by remember { mutableStateOf(component.graph()) }
    var selectedNode by remember { mutableStateOf<NodeInspectorDto?>(null) }
    var consoleInput by remember { mutableStateOf("(describe Анна)") }
    var consoleLanguage by remember { mutableStateOf(CommandLanguage.SNePSUL) }
    var consoleOutput by remember { mutableStateOf<List<String>>(emptyList()) }
    var journal by remember { mutableStateOf<List<InferenceJournalEventDto>>(emptyList()) }
    var exportDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun refresh() {
        graph = component.graph()
        journal = component.journal()
        selectedNode?.let { selectedNode = component.inspect(it.id) }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Toolbar(
                onLoadLms = { component.resetToLmsDemo(); selectedNode = null; refresh() },
                onResetEmpty = { component.resetEmpty(); selectedNode = null; refresh() },
                onExportJson = { exportDialog = "JSON snapshot" to component.exportJson() },
                onExportOutNet = { exportDialog = "outnet" to component.exportOutNet() },
                onExportDot = { exportDialog = "DOT" to component.exportDot() },
                onBack = component.onBack,
            )
            Divider()
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    GraphCanvas(
                        graph = graph,
                        selectedId = selectedNode?.id,
                        onNodeClick = { id -> selectedNode = component.inspect(id) },
                    )
                }
                VerticalDivider()
                NodeInspectorPanel(
                    inspector = selectedNode,
                    modifier = Modifier.width(340.dp).fillMaxHeight()
                )
            }
            HorizontalDivider()
            BottomPanel(
                consoleInput = consoleInput,
                onInputChange = { consoleInput = it },
                language = consoleLanguage,
                onLanguageChange = { consoleLanguage = it },
                output = consoleOutput,
                journal = journal,
                onRun = {
                    consoleOutput = component.submit(consoleInput, consoleLanguage)
                    refresh()
                },
            )
        }
    }

    exportDialog?.let { (title, content) ->
        AlertDialog(
            onDismissRequest = { exportDialog = null },
            confirmButton = { TextButton(onClick = { exportDialog = null }) { Text("Close") } },
            title = { Text("Export: $title") },
            text = {
                Box(modifier = Modifier.heightIn(max = 480.dp).widthIn(min = 480.dp)) {
                    SelectionContainerScrollable(content)
                }
            }
        )
    }
}

@Composable
private fun Toolbar(
    onLoadLms: () -> Unit,
    onResetEmpty: () -> Unit,
    onExportJson: () -> Unit,
    onExportOutNet: () -> Unit,
    onExportDot: () -> Unit,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("SNePS Workbench", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.width(16.dp))
        OutlinedButton(onClick = onLoadLms) { Text("LMS demo") }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = onResetEmpty) { Text("New / Reset") }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = onExportJson) { Text("Export JSON") }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = onExportOutNet) { Text("Export outnet") }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = onExportDot) { Text("Export DOT") }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onBack) { Text("◀ Back") }
    }
}

@Composable
private fun GraphCanvas(
    graph: CanvasGraphDto,
    selectedId: String?,
    onNodeClick: (String) -> Unit,
) {
    var positions by remember(graph) { mutableStateOf(computeLayout(graph)) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var zoom by remember { mutableStateOf(1f) }
    var draggedNodeId by remember { mutableStateOf<String?>(null) }
    var draggedNodeOffset by remember { mutableStateOf(Offset.Zero) }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(graph) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            // Check if we're starting to drag a node
                            val node = graph.nodes.firstOrNull { node ->
                                val pos = positions[node.id] ?: return@firstOrNull false
                                val nodeCenter = pos + pan
                                val distance = sqrt((offset.x - nodeCenter.x).pow(2) + (offset.y - nodeCenter.y).pow(2))
                                distance < 40f // Click radius around node
                            }
                            if (node != null) {
                                draggedNodeId = node.id
                                draggedNodeOffset = offset - (positions[node.id]!! + pan)
                            }
                        },
                        onDrag = { _, dragAmount ->
                            if (draggedNodeId != null) {
                                // Node dragging
                                val currentPos = positions[draggedNodeId]!! + pan
                                val newPos = currentPos + dragAmount
                                positions = positions.toMutableMap().apply {
                                    this[draggedNodeId!!] = newPos - pan
                                }
                            } else {
                                // Canvas panning
                                pan += dragAmount
                            }
                        },
                        onDragEnd = {
                            draggedNodeId = null
                        }
                    )
                }
        ) {
            graph.edges.forEach { edge ->
                val from = positions[edge.from] ?: return@forEach
                val to = positions[edge.to] ?: return@forEach
                
                // Draw the edge line
                drawLine(
                    color = edgeColor(edge),
                    start = from + pan,
                    end = to + pan,
                    strokeWidth = edgeStrokeWidth(edge),
                    cap = edgeStyle(edge)
                )
                
                // Draw arrowhead for directed edges
                drawArrowhead(from + pan, to + pan, edgeColor(edge))
            }
        }
        graph.nodes.forEach { node ->
            val pos = positions[node.id] ?: return@forEach
            NodeChip(
                node = node,
                selected = node.id == selectedId,
                offset = pos + pan,
                onClick = { onNodeClick(node.id) },
                isDragging = node.id == draggedNodeId
            )
        }
        if (graph.nodes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Knowledge base is empty. Click 'LMS demo' on the toolbar.", color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun NodeChip(
    node: CanvasNodeDto,
    selected: Boolean,
    offset: Offset,
    onClick: () -> Unit,
    isDragging: Boolean = false,
) {
    val width = 130.dp
    val height = 36.dp
    
    Box(
        modifier = Modifier
            .absoluteOffset(x = (offset.x.toInt() - 65).dp, y = (offset.y.toInt() - 18).dp)
            .size(width = width, height = height)
            .background(
                if (isDragging) nodeFillColor(node.type).copy(alpha = 0.7f) else nodeFillColor(node.type),
                RoundedCornerShape(if (node.type == "Base") 18.dp else 6.dp)
            )
            .border(
                width = when {
                    isDragging -> 3.dp
                    selected -> 2.5.dp
                    else -> 1.dp
                },
                color = when {
                    isDragging -> MaterialTheme.colorScheme.secondary
                    selected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline
                },
                shape = RoundedCornerShape(if (node.type == "Base") 18.dp else 6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = node.label,
            fontSize = 12.sp,
            color = Color.Black,
            maxLines = 1,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun nodeFillColor(type: String): Color = when (type) {
    "Base" -> Color(0xFFD7E6FA)
    "Variable" -> Color(0xFFFFF1B8)
    "Molecular" -> Color(0xFFD3F0D3)
    "Pattern" -> Color(0xFFEDD8FA)
    "Act" -> Color(0xFFFAD8D8)
    else -> Color(0xFFEEEEEE)
}

private fun edgeColor(edge: CanvasEdgeDto): Color = when (edge.type.lowercase()) {
    "isa", "instance-of" -> Color(0xFF4A6FA5)
    "support" -> Color(0xFFAAAAAA)
    "ant", "antecedent" -> Color(0xFFD32F2F)
    "cq", "consequent" -> Color(0xFF388E3C)
    "arg", "argument" -> Color(0xFFF57C00)
    "member", "element" -> Color(0xFF7B1FA2)
    "forall", "exists" -> Color(0xFF0097A7)
    else -> Color(0xFF7A7A7A)
}

private fun edgeStrokeWidth(edge: CanvasEdgeDto): Float = when (edge.type.lowercase()) {
    "support" -> 1.0f
    "ant", "cq" -> 2.0f
    else -> 1.5f
}

private fun edgeStyle(edge: CanvasEdgeDto): StrokeCap = when (edge.type.lowercase()) {
    "support" -> StrokeCap.Round
    else -> StrokeCap.Butt
}

private fun computeLayout(graph: CanvasGraphDto): Map<String, Offset> {
    if (graph.nodes.isEmpty()) return emptyMap()
    val cx = 480f
    val cy = 320f
    val radius = max(160f, graph.nodes.size * 22f)
    val step = (2 * PI) / graph.nodes.size
    return graph.nodes.mapIndexed { index, node ->
        val angle = index * step
        node.id to Offset(
            x = (cx + radius * cos(angle)).toFloat(),
            y = (cy + radius * sin(angle)).toFloat()
        )
    }.toMap()
}

private fun DrawScope.drawArrowhead(start: Offset, end: Offset, color: Color) {
    val arrowSize = 8f
    val angle = atan2(end.y - start.y, end.x - start.x)
    
    // Calculate arrowhead points
    val arrowPoint1 = Offset(
        end.x - arrowSize * cos(angle - PI / 6),
        end.y - arrowSize * sin(angle - PI / 6)
    )
    val arrowPoint2 = Offset(
        end.x - arrowSize * cos(angle + PI / 6),
        end.y - arrowSize * sin(angle + PI / 6)
    )
    
    // Draw arrowhead
    drawLine(color, end, arrowPoint1, strokeWidth = 1.5f)
    drawLine(color, end, arrowPoint2, strokeWidth = 1.5f)
}

@Composable
private fun NodeInspectorPanel(inspector: NodeInspectorDto?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Inspector", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        if (inspector == null) {
            Text("Select a node on the canvas.", color = MaterialTheme.colorScheme.outline)
            return@Column
        }
        InspectorRow("ID", inspector.id)
        InspectorRow("Label", inspector.label)
        InspectorRow("Kind", inspector.kind)
        InspectorRow("Asserted", inspector.asserted.toString())
        Spacer(Modifier.height(8.dp))
        Text("Outgoing", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        inspector.outgoing.forEach { (rel, targets) ->
            Text("  $rel → ${targets.joinToString(", ")}", fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.height(8.dp))
        Text("Incoming", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        inspector.incoming.forEach { (rel, sources) ->
            Text("  $rel ← ${sources.joinToString(", ")}", fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        if (inspector.supports.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Supports", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            inspector.supports.forEach { Text("  • $it", fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
        }
    }
}

@Composable
private fun InspectorRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text("$label:", modifier = Modifier.width(80.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
        Text(value, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun BottomPanel(
    consoleInput: String,
    onInputChange: (String) -> Unit,
    language: CommandLanguage,
    onLanguageChange: (CommandLanguage) -> Unit,
    output: List<String>,
    journal: List<InferenceJournalEventDto>,
    onRun: () -> Unit,
) {
    var tab by remember { mutableStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Console") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Inference Journal (${journal.size})") })
        }
        when (tab) {
            0 -> ConsoleTab(consoleInput, onInputChange, language, onLanguageChange, output, onRun)
            1 -> JournalTab(journal)
        }
    }
}

@Composable
private fun ConsoleTab(
    input: String,
    onInputChange: (String) -> Unit,
    language: CommandLanguage,
    onLanguageChange: (CommandLanguage) -> Unit,
    output: List<String>,
    onRun: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Language:", fontSize = 12.sp)
                Spacer(Modifier.width(8.dp))
                CommandLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = lang == language,
                        onClick = { onLanguageChange(lang) },
                        label = { Text(lang.name) },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = onRun) { Text("Run ▶") }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                label = { Text("Command source") }
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                .padding(8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Output", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            if (output.isEmpty()) Text("—", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
            output.forEach { line ->
                Text(line, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun JournalTab(events: List<InferenceJournalEventDto>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState())
    ) {
        if (events.isEmpty()) {
            Text("Journal is empty. Run a command in the console.", color = MaterialTheme.colorScheme.outline)
            return@Column
        }
        events.forEachIndexed { index, ev ->
            Text("#${index + 1} [${ev.phase}] ${ev.message}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            ev.payload.forEach { (k, v) ->
                Text("  $k = $v", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SelectionContainerScrollable(text: String) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState()).fillMaxSize()) {
        Text(text, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    }
}
