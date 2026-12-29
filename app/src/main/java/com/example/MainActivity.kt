package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.data.AiBuddyRepository
import com.example.data.PawBloomRepository
import com.example.data.UiState
import com.example.ui.PawBloomViewModel
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.screens.CareScreen
import com.example.ui.screens.HealthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingAuthScreen
import com.example.ui.screens.PetsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.PawBloomTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private enum class PawDestination(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    PETS(Icons.Rounded.Pets, Icons.Outlined.Pets, "nav_pets"),
    CARE(Icons.Rounded.Spa, Icons.Outlined.Spa, "nav_care"),
    HEALTH(Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_health"),
    PROFILE(Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Mandatory App Check init with launch intent before Compose UI or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            PawBloomRoot()
        }
    }
}

@Composable
private fun PawBloomRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        PawBloomTheme {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                OnboardingAuthScreen(onAuthSuccess = {})
            }
        }
    } else {
        key(user.uid) {
            AuthenticatedPawBloomApp(user = user)
        }
    }
}

@Composable
private fun AuthenticatedPawBloomApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: PawBloomViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                PawBloomViewModel(
                    repository = PawBloomRepository(db),
                    aiRepository = AiBuddyRepository(),
                    currentUserId = user.uid,
                    userDisplayName = user.displayName,
                    userEmail = user.email
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val petsState by vm.petsState.collectAsStateWithLifecycle()
    val tasksState by vm.tasksState.collectAsStateWithLifecycle()
    val healthState by vm.healthState.collectAsStateWithLifecycle()
    val suppliesState by vm.suppliesState.collectAsStateWithLifecycle()
    val logsState by vm.logsState.collectAsStateWithLifecycle()
    val selectedPetId by vm.selectedPetId.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val confettiTrigger by vm.confettiTrigger.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val aiStreamingText by vm.aiStreamingText.collectAsStateWithLifecycle()
    val aiLoading by vm.aiLoading.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val deepThinkingEnabled by vm.deepThinkingEnabled.collectAsStateWithLifecycle()
    val generatedRoutine by vm.generatedRoutine.collectAsStateWithLifecycle()
    val routineLoading by vm.routineLoading.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val pets = (petsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val healthRecords = (healthState as? UiState.Success)?.data.orEmpty()
    val supplies = (suppliesState as? UiState.Success)?.data.orEmpty()
    val careLogs = (logsState as? UiState.Success)?.data.orEmpty()

    val activePet = remember(pets, selectedPetId, profile?.favoritePetId) {
        pets.firstOrNull { it.id == selectedPetId }
            ?: pets.firstOrNull { it.id == profile?.favoritePetId }
            ?: pets.firstOrNull { it.favorite }
            ?: pets.firstOrNull()
    }

    val langCode = profile?.preferredLanguage ?: "en"
    val preferredUnit = profile?.preferredUnit ?: "metric"
    val themeMode = profile?.themeMode ?: "system"
    val strings = remember(langCode) { stringsFor(langCode) }

    var currentTab by remember { mutableIntStateOf(0) }
    var healthInitialSubTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    // Surface Firestore errors cleanly
    val dataError = listOfNotNull(
        (petsState as? UiState.Error)?.message,
        (tasksState as? UiState.Error)?.message,
        (healthState as? UiState.Error)?.message,
        (suppliesState as? UiState.Error)?.message
    ).firstOrNull()
    LaunchedEffect(dataError) {
        if (!dataError.isNullOrBlank()) {
            snackbarHostState.showSnackbar("Sync notice: $dataError")
        }
    }

    if (currentTab != 0) {
        BackHandler { currentTab = 0 }
    }

    val labels = listOf(strings.navHome, strings.navPets, strings.navCare, strings.navHealth, strings.navProfile)

    PawBloomTheme(themeMode = themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            PawDestination.entries.forEachIndexed { idx, dest ->
                                val selected = currentTab == idx
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (idx == 3) healthInitialSubTab = 0
                                        currentTab = idx
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = labels[idx]
                                        )
                                    },
                                    label = { Text(labels[idx], maxLines = 1) },
                                    modifier = Modifier.testTag(dest.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            PawDestination.entries.forEachIndexed { idx, dest ->
                                val selected = currentTab == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (idx == 3) healthInitialSubTab = 0
                                        currentTab = idx
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = labels[idx]
                                        )
                                    },
                                    label = { Text(labels[idx], maxLines = 1) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            0 -> HomeScreen(
                                profile = profile,
                                pets = pets,
                                activePet = activePet,
                                tasks = tasks,
                                healthRecords = healthRecords,
                                supplies = supplies,
                                strings = strings,
                                langCode = langCode,
                                isBusy = isBusy,
                                onSelectPet = vm::selectPet,
                                onTaskAction = { task, status ->
                                    vm.updateTaskStatus(task, status, profile?.streakDays ?: 0L)
                                },
                                onSeedStarterPets = vm::seedStarterPets,
                                onGoToPets = { currentTab = 1 },
                                onGoToCare = { currentTab = 2 },
                                onGoToHealth = {
                                    healthInitialSubTab = 0
                                    currentTab = 3
                                },
                                onGoToAiBuddy = {
                                    healthInitialSubTab = 2
                                    currentTab = 3
                                }
                            )
                            1 -> PetsScreen(
                                pets = pets,
                                preferredUnit = preferredUnit,
                                activePetId = activePet?.id,
                                onSelectPet = {
                                    vm.selectPet(it)
                                    currentTab = 0
                                },
                                onSavePet = vm::savePet,
                                onDeletePet = vm::deletePet,
                                onToggleFavorite = vm::toggleFavoritePet,
                                onSeedStarterPets = vm::seedStarterPets
                            )
                            2 -> CareScreen(
                                pets = pets,
                                activePet = activePet,
                                tasks = tasks,
                                supplies = supplies,
                                strings = strings,
                                generatedRoutine = generatedRoutine,
                                routineLoading = routineLoading,
                                onSaveTask = vm::saveCareTask,
                                onTaskAction = { task, status ->
                                    vm.updateTaskStatus(task, status, profile?.streakDays ?: 0L)
                                },
                                onDeleteTask = vm::deleteCareTask,
                                onSaveSupply = vm::saveSupply,
                                onToggleSupplyShopping = vm::toggleSupplyShopping,
                                onDeleteSupply = vm::deleteSupply,
                                onGenerateSmartRoutine = { pet -> vm.generateSmartRoutine(pet, langCode) },
                                onApplyGeneratedRoutine = vm::applyGeneratedRoutine,
                                onDismissGeneratedRoutine = vm::dismissGeneratedRoutine,
                                onToast = vm::postToast
                            )
                            3 -> HealthScreen(
                                activePet = activePet,
                                healthRecords = healthRecords,
                                careLogs = careLogs,
                                preferredUnit = preferredUnit,
                                strings = strings,
                                initialSubTab = healthInitialSubTab,
                                chatMessages = chatMessages,
                                aiStreamingText = aiStreamingText,
                                aiLoading = aiLoading,
                                aiError = aiError,
                                deepThinkingEnabled = deepThinkingEnabled,
                                onToggleDeepThinking = vm::toggleDeepThinking,
                                onSendAiMessage = { msg -> vm.sendAiMessage(msg, activePet, langCode) },
                                onClearChat = vm::clearChat,
                                onSaveHealthRecord = vm::saveHealthRecord,
                                onDeleteHealthRecord = vm::deleteHealthRecord
                            )
                            4 -> ProfileScreen(
                                profile = profile,
                                userEmail = user.email,
                                strings = strings,
                                petCount = pets.size,
                                taskCount = tasks.size,
                                onUpdatePreference = vm::updatePreferences,
                                onExportData = vm::exportDataJson,
                                onSignOut = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                },
                                onDeleteAccount = {
                                    val res = vm.deleteAccountData()
                                    if (res.isSuccess) {
                                        try {
                                            user.delete().await()
                                        } catch (_: Exception) {
                                            // If recent re-auth is required, sign out cleanly after wiping Firestore docs
                                        }
                                        signOutUser(credentialManager = credentialManager, scope = scope)
                                    }
                                    res
                                },
                                onToast = vm::postToast
                            )
                        }
                        ConfettiBurstOverlay(trigger = confettiTrigger)
                    }
                }
            }
        }
    }
}
