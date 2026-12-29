package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatWeight
import com.example.core.inputWeightToKg
import com.example.core.weightToDisplayNumber
import com.example.data.PawBloomConstants
import com.example.data.PetProfile
import com.example.ui.components.PastelFilterPill
import com.example.ui.components.PawEmptyState
import com.example.ui.components.PetAvatarImage
import com.example.ui.theme.PawLavenderSoft
import com.example.ui.theme.PawMintSoft
import com.example.ui.theme.PawPeachDeep
import com.example.ui.theme.PawPeachSoft
import com.example.ui.theme.PawPinkSoft

@Composable
fun PetsScreen(
    pets: List<PetProfile>,
    preferredUnit: String,
    activePetId: String?,
    onSelectPet: (String) -> Unit,
    onSavePet: (PetProfile, () -> Unit) -> Unit,
    onDeletePet: (PetProfile) -> Unit,
    onToggleFavorite: (PetProfile) -> Unit,
    onSeedStarterPets: () -> Unit
) {
    var editingPet by remember { mutableStateOf<PetProfile?>(null) }
    var showFormSheet by remember { mutableStateOf(false) }
    var petPendingDelete by remember { mutableStateOf<PetProfile?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingPet = null
                    showFormSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("add_pet_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Pet")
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
                        text = "My Pets",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Manage profiles, vet contacts, allergies, and photos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (pets.isEmpty()) {
                item {
                    PawEmptyState(
                        title = "No Pets Added Yet",
                        subtitle = "Create profiles for your cats, dogs, rabbits, birds, or hamsters — or start quickly with Luna & Milo.",
                        sleepy = false,
                        primaryLabel = "Add First Pet",
                        onPrimary = {
                            editingPet = null
                            showFormSheet = true
                        },
                        secondaryLabel = "Try Sample Pets",
                        onSecondary = onSeedStarterPets
                    )
                }
            } else {
                items(pets, key = { it.id }) { pet ->
                    val isSelected = activePetId == pet.id
                    PetProfileCard(
                        pet = pet,
                        preferredUnit = preferredUnit,
                        selected = isSelected,
                        onSelect = { onSelectPet(pet.id) },
                        onFavorite = { onToggleFavorite(pet) },
                        onEdit = {
                            editingPet = pet
                            showFormSheet = true
                        },
                        onDelete = { petPendingDelete = pet }
                    )
                }
            }
        }
    }

    if (showFormSheet) {
        PetEditorBottomSheet(
            initial = editingPet,
            preferredUnit = preferredUnit,
            onDismiss = { showFormSheet = false },
            onSave = { updated ->
                onSavePet(updated) { showFormSheet = false }
            }
        )
    }

    petPendingDelete?.let { pet ->
        AlertDialog(
            onDismissRequest = { petPendingDelete = null },
            title = { Text("Remove ${pet.name}?") },
            text = { Text("This deletes ${pet.name}'s profile from your account. This action cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    onDeletePet(pet)
                    petPendingDelete = null
                }) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { petPendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PetProfileCard(
    pet: PetProfile,
    preferredUnit: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tint = when (pet.species) {
        "Cat" -> PawLavenderSoft
        "Dog" -> PawPeachSoft
        "Rabbit" -> PawPinkSoft
        else -> PawMintSoft
    }
    val border = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, border, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onSelect)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PetAvatarImage(
                    photoUri = pet.photoUri,
                    avatarKey = pet.avatarKey,
                    contentDescription = pet.name,
                    size = 72.dp
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pet.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(50), color = tint) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${pet.species} • ${pet.breed.ifBlank { "Sweet Companion" }} • ${pet.gender}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoMiniChip(Icons.Rounded.MonitorWeight, formatWeight(pet.weightKg, preferredUnit))
                        if (pet.birthDate.isNotBlank()) {
                            InfoMiniChip(null, "DOB ${pet.birthDate}")
                        }
                    }
                }
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (pet.favorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Favorite pet",
                        tint = if (pet.favorite) PawPeachDeep else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (pet.allergies.isNotBlank() || pet.vetClinic.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pet.allergies.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PawPinkSoft,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = "Allergy",
                                    tint = Color(0xFFB5486A),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = pet.allergies,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5D2638),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (pet.vetClinic.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PawMintSoft,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.LocalHospital,
                                    contentDescription = "Vet Clinic",
                                    tint = Color(0xFF2B6F54),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = pet.vetClinic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF1F4E3B),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${pet.name}")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete ${pet.name}", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun InfoMiniChip(icon: androidx.compose.ui.graphics.vector.ImageVector?, text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(4.dp))
            }
            Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PetEditorBottomSheet(
    initial: PetProfile?,
    preferredUnit: String,
    onDismiss: () -> Unit,
    onSave: (PetProfile) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var species by remember { mutableStateOf(initial?.species ?: "Cat") }
    var breed by remember { mutableStateOf(initial?.breed ?: "") }
    var gender by remember { mutableStateOf(initial?.gender ?: "Female") }
    var birthDate by remember { mutableStateOf(initial?.birthDate ?: "") }
    var weightInput by remember {
        mutableStateOf(
            if (initial != null && initial.weightKg > 0.0) {
                String.format("%.1f", weightToDisplayNumber(initial.weightKg, preferredUnit))
            } else ""
        )
    }
    var color by remember { mutableStateOf(initial?.color ?: "") }
    var microchip by remember { mutableStateOf(initial?.microchip ?: "") }
    var allergies by remember { mutableStateOf(initial?.allergies ?: "") }
    var medicalConditions by remember { mutableStateOf(initial?.medicalConditions ?: "") }
    var vetName by remember { mutableStateOf(initial?.vetName ?: "") }
    var vetPhone by remember { mutableStateOf(initial?.vetPhone ?: "") }
    var vetClinic by remember { mutableStateOf(initial?.vetClinic ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var photoUri by remember { mutableStateOf(initial?.photoUri ?: "") }
    var avatarKey by remember { mutableStateOf(initial?.avatarKey ?: "cat_british") }
    var formError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Play Store compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) photoUri = uri.toString() }
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Add New Pet" else "Edit ${initial.name}",
                style = MaterialTheme.typography.headlineMedium
            )

            // Photo picker preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PetAvatarImage(
                    photoUri = photoUri,
                    avatarKey = avatarKey,
                    contentDescription = "Pet photo preview",
                    size = 72.dp
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("pick_pet_photo_button")
                ) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Choose Photo")
                }
            }

            // Preset avatar keys
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PawBloomConstants.AVATAR_KEYS) { key ->
                    val label = when (key) {
                        "cat_british" -> "Kitten"
                        "dog_golden" -> "Puppy"
                        "mascot_happy" -> "Happy Mascot"
                        else -> "Sleepy Mascot"
                    }
                    PastelFilterPill(
                        label = label,
                        selected = avatarKey == key,
                        onClick = { avatarKey = key }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; formError = null },
                label = { Text("Pet Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_name_input")
            )

            Text("Species", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PawBloomConstants.SPECIES_LIST) { sp ->
                    PastelFilterPill(label = sp, selected = species == sp, onClick = {
                        species = sp
                        if (sp == "Dog" && avatarKey == "cat_british") avatarKey = "dog_golden"
                    })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = breed,
                    onValueChange = { breed = it },
                    label = { Text("Breed") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text(if (preferredUnit == "imperial") "Weight (lb)" else "Weight (kg)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Gender", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PawBloomConstants.GENDER_LIST.forEach { g ->
                    PastelFilterPill(label = g, selected = gender == g, onClick = { gender = g })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text("Birth Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    label = { Text("Coat Color") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = microchip,
                onValueChange = { microchip = it },
                label = { Text("Microchip # (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = allergies,
                onValueChange = { allergies = it },
                label = { Text("Allergies") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = medicalConditions,
                onValueChange = { medicalConditions = it },
                label = { Text("Medical Conditions") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = vetName,
                    onValueChange = { vetName = it },
                    label = { Text("Vet Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = vetPhone,
                    onValueChange = { vetPhone = it },
                    label = { Text("Vet Phone") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = vetClinic,
                onValueChange = { vetClinic = it },
                label = { Text("Vet Clinic") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!formError.isNullOrBlank()) {
                Text(formError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (name.trim().isEmpty()) {
                            formError = "Please enter your pet's name."
                            return@Button
                        }
                        val parsedWeight = weightInput.toDoubleOrNull()?.let { inputWeightToKg(it, preferredUnit) } ?: 0.0
                        onSave(
                            PetProfile(
                                id = initial?.id ?: "",
                                userId = initial?.userId ?: "",
                                name = name.trim(),
                                species = species,
                                breed = breed.trim(),
                                gender = gender,
                                birthDate = birthDate.trim(),
                                weightKg = parsedWeight.coerceIn(0.0, 300.0),
                                color = color.trim(),
                                microchip = microchip.trim(),
                                allergies = allergies.trim(),
                                medicalConditions = medicalConditions.trim(),
                                vetName = vetName.trim(),
                                vetPhone = vetPhone.trim(),
                                vetClinic = vetClinic.trim(),
                                notes = notes.trim(),
                                photoUri = photoUri,
                                avatarKey = avatarKey,
                                favorite = initial?.favorite ?: false
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_pet_button")
                ) {
                    Text("Save Pet", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
