package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.PawStrings
import com.example.data.CareTask
import com.example.data.GeneratedRoutineItem
import com.example.data.PawBloomConstants
import com.example.data.PetProfile
import com.example.data.PetSupply
import com.example.notifications.CareReminderScheduler
import com.example.ui.components.PastelFilterPill
import com.example.ui.components.PawEmptyState
import com.example.ui.theme.PawLavenderDeep
import com.example.ui.theme.PawLavenderSoft
import com.example.ui.theme.PawMintDeep
import com.example.ui.theme.PawMintSoft
import com.example.ui.theme.PawPeachDeep
import com.example.ui.theme.PawPeachSoft
import com.example.ui.theme.PawPinkSoft
import com.example.ui.theme.PawSkySoft
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CareScreen(
    pets: List<PetProfile>,
    activePet: PetProfile?,
    tasks: List<CareTask>,
    supplies: List<PetSupply>,
    strings: PawStrings,
    generatedRoutine: List<GeneratedRoutineItem>,
    routineLoading: Boolean,
    onSaveTask: (CareTask, () -> Unit) -> Unit,
    onTaskAction: (CareTask, String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSaveSupply: (PetSupply, () -> Unit) -> Unit,
    onToggleSupplyShopping: (PetSupply) -> Unit,
    onDeleteSupply: (String) -> Unit,
    onGenerateSmartRoutine: (PetProfile) -> Unit,
    onApplyGeneratedRoutine: (PetProfile) -> Unit,
    onDismissGeneratedRoutine: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0=Feeding, 1=Grooming, 2=Calendar, 3=Supplies
    var showTaskDialog by remember { mutableStateOf(false) }
    var showSupplyDialog by remember { mutableStateOf(false) }
    var hasNotifPerm by remember { mutableStateOf(CareReminderScheduler.hasNotificationPermission(context)) }
    var shoppingFilterOnly by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasNotifPerm = granted
            onToast(if (granted) "Reminders enabled!" else "Notifications disabled. Enable them in Android Settings anytime.")
        }
    )

    val tabs = listOf(strings.feedingTab, strings.groomingTab, strings.calendarTab, strings.suppliesTab)

    val petFilteredTasks = if (activePet != null) tasks.filter { it.petId == activePet.id } else tasks
    val feedingTasks = petFilteredTasks.filter { it.category == "FEEDING" }.sortedBy { it.scheduledTime }
    val groomingTasks = petFilteredTasks.filter { it.category == "GROOMING" }.sortedBy { it.scheduledTime }
    val visibleSupplies = if (shoppingFilterOnly) supplies.filter { it.shoppingNeeded } else supplies

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (pets.isNotEmpty() || subTab == 3) {
                FloatingActionButton(
                    onClick = {
                        if (subTab == 3) showSupplyDialog = true else showTaskDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.testTag("care_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add care item")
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
                        text = "Care Center",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (activePet != null) "Daily care & supplies for ${activePet.name}" else "Feeding, grooming, reminders & supplies",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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

            // AI Smart Routine Card on Feeding & Grooming
            if ((subTab == 0 || subTab == 1) && activePet != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = PawLavenderSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PawLavenderDeep)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Smart Routine Builder",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFF343044)
                                )
                                Text(
                                    text = "Generate feeding & grooming tasks for ${activePet.name} with Gemini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5D5570)
                                )
                            }
                            if (routineLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else {
                                TextButton(
                                    onClick = { onGenerateSmartRoutine(activePet) },
                                    modifier = Modifier.testTag("generate_routine_button")
                                ) {
                                    Text("Generate", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (generatedRoutine.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = PawMintSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Suggested Routine for ${activePet.name}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF214A3B))
                                generatedRoutine.forEach { item ->
                                    Text(
                                        text = "• ${item.scheduledTime} — ${item.title} (${item.repeatLabel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF214A3B)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onApplyGeneratedRoutine(activePet) }) {
                                        Text("Add All Tasks")
                                    }
                                    TextButton(onClick = onDismissGeneratedRoutine) { Text("Dismiss") }
                                }
                            }
                        }
                    }
                }
            }

            when (subTab) {
                0 -> {
                    if (feedingTasks.isEmpty()) {
                        item {
                            PawEmptyState(
                                title = "No Feeding Times Yet",
                                subtitle = "Add breakfast, lunch, dinner, treats, or fresh water refills.",
                                sleepy = false,
                                primaryLabel = if (pets.isNotEmpty()) "Add Feeding Schedule" else null,
                                onPrimary = if (pets.isNotEmpty()) ({ showTaskDialog = true }) else null
                            )
                        }
                    } else {
                        items(feedingTasks, key = { it.id }) { task ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                DashboardTaskCard(
                                    task = task,
                                    strings = strings,
                                    onComplete = { onTaskAction(task, "COMPLETED") },
                                    onSnooze = { onTaskAction(task, "SNOOZED") },
                                    onSkip = { onTaskAction(task, "SKIPPED") }
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    IconButton(onClick = { onDeleteTask(task.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete ${task.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (groomingTasks.isEmpty()) {
                        item {
                            PawEmptyState(
                                title = "Grooming Calendar is Cozy",
                                subtitle = "Track brushing, bathing, nail trims, ear & dental care schedules.",
                                sleepy = true,
                                primaryLabel = if (pets.isNotEmpty()) "Add Grooming Task" else null,
                                onPrimary = if (pets.isNotEmpty()) ({ showTaskDialog = true }) else null
                            )
                        }
                    } else {
                        items(groomingTasks, key = { it.id }) { task ->
                            Column {
                                DashboardTaskCard(
                                    task = task,
                                    strings = strings,
                                    onComplete = { onTaskAction(task, "COMPLETED") },
                                    onSnooze = { onTaskAction(task, "SNOOZED") },
                                    onSkip = { onTaskAction(task, "SKIPPED") }
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    IconButton(onClick = { onDeleteTask(task.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete ${task.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Notification Permission Status Card (honest, never promises alerts when disabled!)
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (hasNotifPerm) PawMintSoft else PawPeachSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (hasNotifPerm) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = "Notification status",
                                    tint = if (hasNotifPerm) PawMintDeep else PawPeachDeep
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (hasNotifPerm) "Local Reminders Active" else "Notifications Are Off",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFF343044)
                                    )
                                    Text(
                                        text = if (hasNotifPerm) "Reminders respect your device timezone."
                                        else "Allow notification permission to receive scheduled feeding & care alerts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF5D5570)
                                    )
                                }
                                if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                        Text("Enable", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 7-day strip
                    item {
                        WeekCalendarStrip(taskCount = petFilteredTasks.size)
                    }

                    items(petFilteredTasks.sortedBy { it.scheduledTime }, key = { it.id }) { task ->
                        DashboardTaskCard(
                            task = task,
                            strings = strings,
                            onComplete = { onTaskAction(task, "COMPLETED") },
                            onSnooze = { onTaskAction(task, "SNOOZED") },
                            onSkip = { onTaskAction(task, "SKIPPED") }
                        )
                    }
                }
                3 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PastelFilterPill(
                                label = "All (${supplies.size})",
                                selected = !shoppingFilterOnly,
                                onClick = { shoppingFilterOnly = false }
                            )
                            PastelFilterPill(
                                label = "Shopping List (${supplies.count { it.shoppingNeeded }})",
                                selected = shoppingFilterOnly,
                                onClick = { shoppingFilterOnly = true }
                            )
                        }
                    }

                    if (visibleSupplies.isEmpty()) {
                        item {
                            PawEmptyState(
                                title = if (shoppingFilterOnly) "Shopping List is Empty!" else "Track Your Pet Supplies",
                                subtitle = "Keep tabs on food bags, litter, treats, filters, and replacement dates.",
                                sleepy = true,
                                primaryLabel = "Add Supply",
                                onPrimary = { showSupplyDialog = true }
                            )
                        }
                    } else {
                        items(visibleSupplies, key = { it.id }) { supply ->
                            SupplyItemCard(
                                supply = supply,
                                onToggleShopping = { onToggleSupplyShopping(supply) },
                                onDelete = { onDeleteSupply(supply.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog && activePet != null) {
        val defaultCategory = if (subTab == 1) "GROOMING" else "FEEDING"
        AddCareTaskSheet(
            activePet = activePet,
            defaultCategory = defaultCategory,
            onDismiss = { showTaskDialog = false },
            onSave = { task ->
                onSaveTask(task) {
                    if (hasNotifPerm) {
                        CareReminderScheduler.scheduleDailyReminder(
                            context = context,
                            notifId = task.title.hashCode(),
                            timeHHmm = task.scheduledTime,
                            title = if (task.category == "FEEDING") "Time to Feed ${task.petName}!" else "${task.title} for ${task.petName}",
                            body = task.detail.ifBlank { "${task.scheduledTime} • PawBloom reminder" }
                        )
                    }
                    showTaskDialog = false
                }
            }
        )
    }

    if (showSupplyDialog) {
        AddSupplySheet(
            onDismiss = { showSupplyDialog = false },
            onSave = { supply ->
                onSaveSupply(supply) { showSupplyDialog = false }
            }
        )
    }
}

@Composable
private fun WeekCalendarStrip(taskCount: Int) {
    val days = remember {
        val cal = Calendar.getInstance()
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val numFmt = SimpleDateFormat("d", Locale.getDefault())
        List(7) { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset - 2)
            Triple(dayFmt.format(c.time), numFmt.format(c.time), offset == 2)
        }
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { (dow, dom, isToday) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = dow,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = dom,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isToday -> MaterialTheme.colorScheme.onPrimary
                                    taskCount > 0 -> PawLavenderDeep.copy(alpha = 0.5f)
                                    else -> Color.Transparent
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun SupplyItemCard(
    supply: PetSupply,
    onToggleShopping: () -> Unit,
    onDelete: () -> Unit
) {
    val percent = supply.remainingPercent.coerceIn(0L, 100L)
    val low = percent <= 30L
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(if (low) PawPinkSoft else PawSkySoft, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Inventory2,
                        contentDescription = supply.category,
                        tint = if (low) Color(0xFFC24A6B) else Color(0xFF3E7CAE)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(supply.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${supply.category} • ${supply.quantityLabel}" +
                            if (supply.replacementDate.isNotBlank()) " • Replace ${supply.replacementDate}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (low) MaterialTheme.colorScheme.error else PawMintDeep
                )
            }
            LinearProgressIndicator(
                progress = { percent / 100f },
                color = if (low) Color(0xFFD16083) else PawMintDeep,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (supply.shoppingNeeded) PawPeachSoft else PawMintSoft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleShopping)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (supply.shoppingNeeded) Icons.Rounded.CheckCircle else Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = if (supply.shoppingNeeded) PawPeachDeep else PawMintDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (supply.shoppingNeeded) "Mark Restocked (100%)" else "Add to Shopping List",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (supply.shoppingNeeded) PawPeachDeep else PawMintDeep
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete ${supply.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCareTaskSheet(
    activePet: PetProfile,
    defaultCategory: String,
    onDismiss: () -> Unit,
    onSave: (CareTask) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(defaultCategory) }
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var foodType by remember { mutableStateOf("Wet Food") }
    var quantity by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("08:30") }
    var repeatLabel by remember { mutableStateOf("Daily") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("New Care Task for ${activePet.name}", style = MaterialTheme.typography.headlineMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("FEEDING" to "Feeding", "GROOMING" to "Grooming").forEach { (key, label) ->
                    PastelFilterPill(label = label, selected = category == key, onClick = { category = key })
                }
            }

            if (category == "GROOMING") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PawBloomConstants.GROOMING_TYPES) { gType ->
                        PastelFilterPill(label = gType, selected = title == gType, onClick = { title = gType })
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PawBloomConstants.FOOD_TYPES) { fType ->
                        PastelFilterPill(label = fType, selected = foodType == fType, onClick = { foodType = fType })
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                label = { Text("Task Title * (e.g. Morning Breakfast)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("task_title_input")
            )
            OutlinedTextField(
                value = detail,
                onValueChange = { detail = it },
                label = { Text("Details / Brand / Notes") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Time (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text(if (category == "FEEDING") "Amount (e.g. 85 g)" else "Duration") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Repeat", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PawBloomConstants.REPEAT_LIST) { r ->
                    PastelFilterPill(label = r, selected = repeatLabel == r, onClick = { repeatLabel = r })
                }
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
                        onSave(
                            CareTask(
                                petId = activePet.id,
                                petName = activePet.name,
                                category = category,
                                title = title.trim(),
                                detail = detail.trim(),
                                foodType = if (category == "FEEDING") foodType else "",
                                quantityLabel = quantity.trim(),
                                scheduledTime = time.trim().ifBlank { "08:00" },
                                repeatLabel = repeatLabel,
                                status = "PENDING"
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("save_task_button")
                ) { Text("Save Task") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSupplySheet(
    onDismiss: () -> Unit,
    onSave: (PetSupply) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Cat Food") }
    var quantityLabel by remember { mutableStateOf("1 bag") }
    var remaining by remember { mutableFloatStateOf(100f) }
    var replacementDate by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add Pet Supply", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("Product Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("supply_name_input")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PawBloomConstants.SUPPLY_CATEGORIES) { cat ->
                    PastelFilterPill(label = cat, selected = category == cat, onClick = { category = cat })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quantityLabel,
                    onValueChange = { quantityLabel = it },
                    label = { Text("Pack Size") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = replacementDate,
                    onValueChange = { replacementDate = it },
                    label = { Text("Replace By") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Estimated Remaining: ${remaining.toInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(value = remaining, onValueChange = { remaining = it }, valueRange = 0f..100f)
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
                        if (name.trim().isEmpty()) {
                            error = "Please enter a product name."
                            return@Button
                        }
                        onSave(
                            PetSupply(
                                name = name.trim(),
                                category = category,
                                quantityLabel = quantityLabel.trim().ifBlank { "1 unit" },
                                remainingPercent = remaining.toLong().coerceIn(0L, 100L),
                                replacementDate = replacementDate.trim(),
                                shoppingNeeded = remaining <= 30f
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("save_supply_button")
                ) { Text("Save Supply") }
            }
        }
    }
}
