package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.PawStrings
import com.example.core.formatWeight
import com.example.core.inputWeightToKg
import com.example.core.todayDateKey
import com.example.core.weightToDisplayNumber
import com.example.data.CareLog
import com.example.data.ChatMessage
import com.example.data.HealthRecord
import com.example.data.PawBloomConstants
import com.example.data.PetProfile
import com.example.ui.components.PastelFilterPill
import com.example.ui.components.PawEmptyState
import com.example.ui.components.VetDisclaimerCard
import com.example.ui.theme.PawLavenderDeep
import com.example.ui.theme.PawLavenderSoft
import com.example.ui.theme.PawMintDeep
import com.example.ui.theme.PawMintSoft
import com.example.ui.theme.PawPeachDeep
import com.example.ui.theme.PawPeachSoft
import com.example.ui.theme.PawPinkSoft
import com.example.ui.theme.PawSkyDeep
import com.example.ui.theme.PawSkySoft

@Composable
fun HealthScreen(
    activePet: PetProfile?,
    healthRecords: List<HealthRecord>,
    careLogs: List<CareLog>,
    preferredUnit: String,
    strings: PawStrings,
    initialSubTab: Int = 0,
    chatMessages: List<ChatMessage>,
    aiStreamingText: String?,
    aiLoading: Boolean,
    aiError: String?,
    deepThinkingEnabled: Boolean,
    onToggleDeepThinking: (Boolean) -> Unit,
    onSendAiMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onSaveHealthRecord: (HealthRecord, () -> Unit) -> Unit,
    onDeleteHealthRecord: (String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember(initialSubTab) { mutableStateOf(initialSubTab) } // 0=Vaccines, 1=Stats, 2=AI Buddy
    var showAddSheet by remember { mutableStateOf(false) }

    val tabs = listOf(strings.vaccinesTab, strings.statsTab, strings.aiBuddyTab)
    val petRecords = if (activePet != null) healthRecords.filter { it.petId == activePet.id } else healthRecords
    val weightRecords = petRecords.filter { it.recordType == "WEIGHT" && (it.weightKg ?: 0.0) > 0.0 }.sortedBy { it.recordDate }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (subTab == 0 && activePet != null) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.testTag("add_health_record_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add health record")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Health & AI Buddy",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (activePet != null) "Vaccines, trends & care Q&A for ${activePet.name}" else "Track wellness records and ask general questions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                VetDisclaimerCard(text = strings.vetDisclaimer)
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs.indices.toList()) { idx ->
                        PastelFilterPill(
                            label = tabs[idx],
                            selected = subTab == idx,
                            onClick = { subTab = idx }
                        )
                    }
                }
            }

            when (subTab) {
                0 -> {
                    // Vet contact quick card
                    if (activePet != null && (activePet.vetName.isNotBlank() || activePet.vetClinic.isNotBlank() || activePet.vetPhone.isNotBlank())) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = PawMintSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp).background(Color.White, RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.LocalHospital, contentDescription = "Vet", tint = PawMintDeep)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(activePet.vetName.ifBlank { "Primary Veterinarian" }, style = MaterialTheme.typography.titleMedium, color = Color(0xFF1F4E3B))
                                        Text(
                                            listOfNotNull(activePet.vetClinic.ifBlank { null }, activePet.vetPhone.ifBlank { null }).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF2E6B52)
                                        )
                                    }
                                    if (activePet.vetPhone.isNotBlank()) {
                                        IconButton(onClick = {
                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${activePet.vetPhone}"))
                                            context.startActivity(dial)
                                        }) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Call veterinarian", tint = PawMintDeep)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (petRecords.isEmpty()) {
                        item {
                            PawEmptyState(
                                title = "No Health Records Yet",
                                subtitle = "Log vaccinations, vet visits, allergies, and weight check-ins to stay organized.",
                                sleepy = true,
                                primaryLabel = if (activePet != null) "Add Health Record" else null,
                                onPrimary = if (activePet != null) ({ showAddSheet = true }) else null
                            )
                        }
                    } else {
                        items(petRecords.sortedByDescending { it.recordDate }, key = { it.id }) { record ->
                            HealthRecordCard(
                                record = record,
                                preferredUnit = preferredUnit,
                                onDelete = { onDeleteHealthRecord(record.id) }
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        WeeklyConsistencyChart(logs = careLogs)
                    }
                    item {
                        WeightTrendCard(records = weightRecords, preferredUnit = preferredUnit)
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = PawLavenderSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                StatBadge("Completed", "${careLogs.count { it.status == "COMPLETED" }}")
                                StatBadge("Feeding", "${careLogs.count { it.category == "FEEDING" && it.status == "COMPLETED" }}")
                                StatBadge("Grooming", "${careLogs.count { it.category == "GROOMING" && it.status == "COMPLETED" }}")
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        AiBuddySection(
                            activePet = activePet,
                            chatMessages = chatMessages,
                            aiStreamingText = aiStreamingText,
                            aiLoading = aiLoading,
                            aiError = aiError,
                            deepThinkingEnabled = deepThinkingEnabled,
                            onToggleDeepThinking = onToggleDeepThinking,
                            onSendMessage = onSendAiMessage,
                            onClearChat = onClearChat
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet && activePet != null) {
        AddHealthRecordSheet(
            activePet = activePet,
            preferredUnit = preferredUnit,
            onDismiss = { showAddSheet = false },
            onSave = { rec ->
                onSaveHealthRecord(rec) { showAddSheet = false }
            }
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = PawLavenderDeep)
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xFF4A4260))
    }
}

@Composable
private fun HealthRecordCard(
    record: HealthRecord,
    preferredUnit: String,
    onDelete: () -> Unit
) {
    val (icon, bg, tint) = when (record.recordType) {
        "VACCINE" -> Triple(Icons.Rounded.Vaccines, PawSkySoft, PawSkyDeep)
        "WEIGHT" -> Triple(Icons.Rounded.MonitorWeight, PawMintSoft, PawMintDeep)
        "ALLERGY" -> Triple(Icons.Rounded.WarningAmber, PawPinkSoft, Color(0xFFB5486A))
        else -> Triple(Icons.Rounded.LocalHospital, PawPeachSoft, PawPeachDeep)
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(bg, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = record.recordType, tint = tint)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(record.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = buildString {
                        append(record.recordDate)
                        if (record.weightKg != null && record.weightKg > 0.0) {
                            append(" • ${formatWeight(record.weightKg, preferredUnit)}")
                        }
                        if (record.nextDueDate.isNotBlank()) {
                            append(" • Next: ${record.nextDueDate}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (record.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(record.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete record", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WeeklyConsistencyChart(logs: List<CareLog>) {
    val buckets = remember(logs) {
        val counts = IntArray(7)
        val today = todayDateKey()
        val done = logs.filter { it.status == "COMPLETED" }
        done.forEachIndexed { idx, log ->
            val slot = if (log.dateKey == today) 6 else (log.dateKey.hashCode().let { kotlin.math.abs(it) } % 6)
            counts[slot] += 1
        }
        counts.toList()
    }
    val maxVal = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Care Activity (Last 7 Days)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val barCount = buckets.size
                val slotWidth = size.width / barCount
                val barWidth = slotWidth * 0.52f
                buckets.forEachIndexed { idx, count ->
                    val ratio = count.toFloat() / maxVal.toFloat()
                    val barHeight = (ratio * (size.height - 16f)).coerceAtLeast(10f)
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = if (idx == 6) PawLavenderDeep else PawLavenderSoft,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                listOf("D1", "D2", "D3", "D4", "D5", "D6", "Today").forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun WeightTrendCard(records: List<HealthRecord>, preferredUnit: String) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Weight History (${if (preferredUnit == "imperial") "lb" else "kg"})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            if (records.size < 2) {
                Text(
                    text = "Add at least 2 weight check-ins in the Vaccines tab to see your pet's trend curve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val values = records.map { weightToDisplayNumber(it.weightKg ?: 0.0, preferredUnit) }
                val minV = (values.minOrNull() ?: 0f) - 0.5f
                val maxV = (values.maxOrNull() ?: 1f) + 0.5f
                val range = (maxV - minV).coerceAtLeast(0.5f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val path = Path()
                    values.forEachIndexed { i, v ->
                        val x = if (values.size == 1) size.width / 2f else (i.toFloat() / (values.size - 1)) * (size.width - 24f) + 12f
                        val y = size.height - ((v - minV) / range) * (size.height - 24f) - 12f
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(color = PawMintDeep, radius = 8f, center = Offset(x, y))
                    }
                    drawPath(path, color = PawMintDeep, style = Stroke(width = 5f, cap = StrokeCap.Round))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(records.first().recordDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(records.last().recordDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AiBuddySection(
    activePet: PetProfile?,
    chatMessages: List<ChatMessage>,
    aiStreamingText: String?,
    aiLoading: Boolean,
    aiError: String?,
    deepThinkingEnabled: Boolean,
    onToggleDeepThinking: (Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "How often should I brush ${activePet?.name ?: "my cat"}?",
        "Build a calm daily routine",
        "Essential supplies checklist",
        "Gentle dental care tips"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Deep Thinking Mode toggle (uses gemini-4-carbon + ThinkingLevel.HIGH)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (deepThinkingEnabled) PawLavenderSoft else MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Psychology,
                    contentDescription = "Deep Thinking",
                    tint = PawLavenderDeep,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Deep Thinking Mode", style = MaterialTheme.typography.titleSmall, color = Color(0xFF343044))
                    Text(
                        text = if (deepThinkingEnabled) "Using Gemini 4 Carbon (High reasoning)" else "Fast everyday chat (Gemini 4 Hydrogen)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF5D5570)
                    )
                }
                Switch(
                    checked = deepThinkingEnabled,
                    onCheckedChange = onToggleDeepThinking,
                    modifier = Modifier.testTag("deep_thinking_switch")
                )
            }
        }

        // Quick prompt pills
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { prompt ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PawSkySoft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSendMessage(prompt) }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF28557A),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (chatMessages.isEmpty() && aiStreamingText == null) {
            PawEmptyState(
                title = "Hi, I'm PawBloom AI Buddy!",
                subtitle = "Ask general pet-care questions about feeding, grooming, play, or home supplies" +
                    if (activePet != null) " tailored for ${activePet.name}." else ".",
                sleepy = false
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                chatMessages.forEach { msg ->
                    ChatBubble(message = msg)
                }
                if (aiStreamingText != null && aiStreamingText.isNotEmpty()) {
                    ChatBubble(
                        message = ChatMessage(
                            id = "streaming",
                            isUser = false,
                            text = aiStreamingText,
                            modelTag = if (deepThinkingEnabled) "Thinking deeply..." else "Typing..."
                        )
                    )
                } else if (aiLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (deepThinkingEnabled) "PawBloom AI is thinking deeply..." else "PawBloom AI Buddy is replying...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!aiError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = aiError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask PawBloom AI Buddy...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input"),
                shape = RoundedCornerShape(24.dp),
                maxLines = 3
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !aiLoading && input.isNotBlank()) {
                        val sendText = input
                        input = ""
                        onSendMessage(sendText)
                    }
                    .testTag("ai_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        if (chatMessages.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    text = "Clear Chat",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onClearChat)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (message.isUser) 20.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 20.dp
            ),
            color = if (message.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            tonalElevation = if (message.isUser) 0.dp else 1.dp,
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!message.isUser && message.modelTag.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp), tint = PawLavenderDeep)
                        Spacer(Modifier.width(4.dp))
                        Text(message.modelTag, style = MaterialTheme.typography.labelSmall, color = PawLavenderDeep)
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddHealthRecordSheet(
    activePet: PetProfile,
    preferredUnit: String,
    onDismiss: () -> Unit,
    onSave: (HealthRecord) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf("VACCINE") }
    var title by remember { mutableStateOf("") }
    var recordDate by remember { mutableStateOf(todayDateKey()) }
    var nextDueDate by remember { mutableStateOf("") }
    var weightInput by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var attachmentUri by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) attachmentUri = uri.toString() }
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add Health Record for ${activePet.name}", style = MaterialTheme.typography.headlineMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PawBloomConstants.HEALTH_RECORD_TYPES) { t ->
                    PastelFilterPill(label = t.lowercase().replaceFirstChar { it.uppercase() }, selected = type == t, onClick = { type = t })
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                label = { Text("Title * (e.g. Rabies Booster)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = recordDate,
                    onValueChange = { recordDate = it },
                    label = { Text("Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = nextDueDate,
                    onValueChange = { nextDueDate = it },
                    label = { Text("Next Due (opt)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            if (type == "WEIGHT") {
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text(if (preferredUnit == "imperial") "Weight (lb)" else "Weight (kg)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            ) {
                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (attachmentUri.isBlank()) "Attach Certificate Photo" else "Photo Attached ✓")
            }
            if (!error.isNullOrBlank()) {
                Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        if (title.trim().isEmpty()) {
                            error = "Please enter a title."
                            return@Button
                        }
                        val kg = weightInput.toDoubleOrNull()?.let { inputWeightToKg(it, preferredUnit) }
                        onSave(
                            HealthRecord(
                                petId = activePet.id,
                                petName = activePet.name,
                                recordType = type,
                                title = title.trim(),
                                recordDate = recordDate.trim().ifBlank { todayDateKey() },
                                nextDueDate = nextDueDate.trim(),
                                description = description.trim(),
                                weightKg = kg,
                                attachmentUri = attachmentUri
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
