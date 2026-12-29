package com.example.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PawStrings
import com.example.core.friendlyTodayLabel
import com.example.core.greetingPrefix
import com.example.core.todayDateKey
import com.example.data.CareTask
import com.example.data.HealthRecord
import com.example.data.PetProfile
import com.example.data.PetSupply
import com.example.data.UserProfile
import com.example.ui.components.AnimatedMascotImage
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.DailyProgressRing
import com.example.ui.components.PastelFilterPill
import com.example.ui.components.PawEmptyState
import com.example.ui.components.PetAvatarImage
import com.example.ui.components.SectionHeader
import com.example.ui.theme.PawLavenderDeep
import com.example.ui.theme.PawLavenderSoft
import com.example.ui.theme.PawMintDeep
import com.example.ui.theme.PawMintSoft
import com.example.ui.theme.PawPeachDeep
import com.example.ui.theme.PawPeachSoft
import com.example.ui.theme.PawPinkDeep
import com.example.ui.theme.PawPinkSoft
import com.example.ui.theme.PawSkyDeep
import com.example.ui.theme.PawSkySoft

@Composable
fun HomeScreen(
    profile: UserProfile?,
    pets: List<PetProfile>,
    activePet: PetProfile?,
    tasks: List<CareTask>,
    healthRecords: List<HealthRecord>,
    supplies: List<PetSupply>,
    strings: PawStrings,
    langCode: String,
    isBusy: Boolean,
    onSelectPet: (String?) -> Unit,
    onTaskAction: (CareTask, String) -> Unit,
    onSeedStarterPets: () -> Unit,
    onGoToPets: () -> Unit,
    onGoToCare: () -> Unit,
    onGoToHealth: () -> Unit,
    onGoToAiBuddy: () -> Unit
) {
    val todayKey = todayDateKey()
    val petTasks = if (activePet != null) tasks.filter { it.petId == activePet.id } else tasks
    val sortedTasks = petTasks.sortedWith(compareBy({ it.status == "COMPLETED" }, { it.scheduledTime }))
    val completedCount = petTasks.count { it.status == "COMPLETED" && (it.lastCompletedDate == todayKey || it.lastCompletedDate.isBlank()) }
    val totalCount = petTasks.size
    val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val allDone = totalCount > 0 && completedCount == totalCount

    val lowSuppliesCount = supplies.count { it.remainingPercent <= 30 || it.shoppingNeeded }
    val upcomingVaccinesCount = healthRecords.count { it.recordType == "VACCINE" && it.nextDueDate.isNotBlank() }
    val displayName = profile?.displayName?.split(" ")?.firstOrNull()?.ifBlank { "Friend" } ?: "Friend"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = friendlyTodayLabel(langCode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${greetingPrefix(strings)}, $displayName!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PawPeachSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Care streak",
                                tint = PawPeachDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${profile?.streakDays ?: 0}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = PawPeachDeep
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    BrandLogoMark(size = 40.dp)
                }
            }
        }

        // Pet selector strip
        if (pets.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(pets, key = { it.id }) { pet ->
                        val isSelected = activePet?.id == pet.id
                        PastelFilterPill(
                            label = pet.name,
                            selected = isSelected,
                            onClick = { onSelectPet(pet.id) }
                        )
                    }
                }
            }
        }

        // Hero Mascot + Daily Progress Card
        item {
            val heroBrush = Brush.linearGradient(
                colors = if (allDone) {
                    listOf(PawMintSoft, PawSkySoft)
                } else {
                    listOf(PawLavenderSoft, PawPinkSoft)
                }
            )
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBrush, RoundedCornerShape(30.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (activePet != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PetAvatarImage(
                                    photoUri = activePet.photoUri,
                                    avatarKey = activePet.avatarKey,
                                    contentDescription = activePet.name,
                                    size = 32.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${activePet.name} • ${activePet.breed.ifBlank { activePet.species }}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PawLavenderDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        Text(
                            text = if (allDone) strings.allDoneMsg
                            else if (activePet != null) "${activePet.name} is having a wonderful day!"
                            else "Welcome to PawBloom!",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF343044)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (totalCount == 0) "Add a pet or schedule to brighten today."
                            else "$completedCount of $totalCount tasks done • ${strings.encourageMsg}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF5D5570)
                        )
                        Spacer(Modifier.height(14.dp))
                        DailyProgressRing(progress = progress, size = 84.dp, strokeWidth = 9.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    AnimatedMascotImage(
                        sleepy = allDone || totalCount == 0,
                        contentDescription = "PawBloom kitten mascot",
                        size = 118.dp
                    )
                }
            }
        }

        // Empty pets onboarding card
        if (pets.isEmpty()) {
            item {
                PawEmptyState(
                    title = "Meet Your First Companion",
                    subtitle = "Add your cat, dog, bunny, or bird profile to unlock personalized care reminders, health records, and AI routines.",
                    sleepy = false,
                    primaryLabel = strings.addPet,
                    onPrimary = onGoToPets,
                    secondaryLabel = if (isBusy) "Adding Luna & Milo..." else "Try Sample Pets (Luna & Milo)",
                    onSecondary = { if (!isBusy) onSeedStarterPets() }
                )
            }
        } else {
            // Quick summary cards grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickSummaryTile(
                        title = "Feeding",
                        value = "${petTasks.count { it.category == "FEEDING" && it.status != "COMPLETED" }} left",
                        icon = Icons.Rounded.Restaurant,
                        containerColor = PawPeachSoft,
                        iconTint = PawPeachDeep,
                        onClick = onGoToCare,
                        modifier = Modifier.weight(1f)
                    )
                    QuickSummaryTile(
                        title = "Vaccines",
                        value = "$upcomingVaccinesCount due",
                        icon = Icons.Rounded.MedicalServices,
                        containerColor = PawSkySoft,
                        iconTint = PawSkyDeep,
                        onClick = onGoToHealth,
                        modifier = Modifier.weight(1f)
                    )
                    QuickSummaryTile(
                        title = "Supplies",
                        value = "$lowSuppliesCount low",
                        icon = Icons.Rounded.Inventory2,
                        containerColor = PawMintSoft,
                        iconTint = PawMintDeep,
                        onClick = onGoToCare,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // PawBloom AI Buddy CTA card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onGoToAiBuddy)
                        .testTag("home_ai_buddy_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(PawLavenderSoft, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "AI Buddy",
                                tint = PawLavenderDeep,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PawBloom AI Buddy",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ask about ${activePet?.name ?: "your pet"}'s routine, brushing, or deep planning.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Chat",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Today's Tasks section
            item {
                SectionHeader(
                    title = strings.todaysTasks,
                    actionLabel = "See All",
                    onAction = onGoToCare
                )
            }

            if (sortedTasks.isEmpty()) {
                item {
                    PawEmptyState(
                        title = "All Clear for Today",
                        subtitle = "No care tasks scheduled yet. Add feeding or grooming reminders in the Care tab.",
                        sleepy = true,
                        primaryLabel = "Open Care Center",
                        onPrimary = onGoToCare
                    )
                }
            } else {
                items(sortedTasks.take(6), key = { it.id }) { task ->
                    DashboardTaskCard(
                        task = task,
                        strings = strings,
                        onComplete = { onTaskAction(task, "COMPLETED") },
                        onSnooze = { onTaskAction(task, "SNOOZED") },
                        onSkip = { onTaskAction(task, "SKIPPED") }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickSummaryTile(
    title: String,
    value: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF343044),
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF665E77),
                maxLines = 1
            )
        }
    }
}

@Composable
fun DashboardTaskCard(
    task: CareTask,
    strings: PawStrings,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit
) {
    val isDone = task.status == "COMPLETED"
    val (catIcon, catBg, catTint) = when (task.category) {
        "FEEDING" -> Triple(Icons.Rounded.Restaurant, PawPeachSoft, PawPeachDeep)
        "GROOMING" -> Triple(Icons.Rounded.ContentCut, PawPinkSoft, PawPinkDeep)
        "MEDICATION" -> Triple(Icons.Rounded.MedicalServices, PawSkySoft, PawSkyDeep)
        else -> Triple(Icons.Rounded.Pets, PawLavenderSoft, PawLavenderDeep)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDone) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isDone) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(catBg, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(catIcon, contentDescription = task.category, tint = catTint, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            task.petName.ifBlank { null },
                            task.quantityLabel.ifBlank { null },
                            task.foodType.ifBlank { null },
                            task.detail.ifBlank { null }
                        ).joinToString(" • ").ifBlank { task.repeatLabel },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            task.scheduledTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (!isDone) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onComplete)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (task.category == "FEEDING") strings.markFed else strings.markDone,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    TextButton(onClick = onSnooze) {
                        Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.snooze, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = onSkip) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.skip, style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Completed",
                        tint = PawMintDeep,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (task.category == "FEEDING") "Time to celebrate — fed!" else "Completed today",
                        style = MaterialTheme.typography.labelMedium,
                        color = PawMintDeep
                    )
                }
            }
        }
    }
}
