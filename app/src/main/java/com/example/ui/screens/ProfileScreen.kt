package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.PawStrings
import com.example.data.UserProfile
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.PastelFilterPill
import com.example.ui.theme.PawLavenderSoft
import com.example.ui.theme.PawMintSoft
import com.example.ui.theme.PawPeachDeep
import com.example.ui.theme.PawPeachSoft
import kotlinx.coroutines.launch
import java.util.TimeZone

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    userEmail: String?,
    strings: PawStrings,
    petCount: Int,
    taskCount: Int,
    onUpdatePreference: (Map<String, Any>) -> Unit,
    onExportData: suspend () -> Result<String>,
    onSignOut: () -> Unit,
    onDeleteAccount: suspend () -> Result<Unit>,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val currentLang = profile?.preferredLanguage ?: "en"
    val currentUnit = profile?.preferredUnit ?: "metric"
    val currentTheme = profile?.themeMode ?: "system"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Profile summary card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = PawLavenderSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandLogoMark(size = 60.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: "Pet Parent",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF343044)
                        )
                        Text(
                            text = userEmail ?: profile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF5D5570)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(50), color = PawPeachSoft) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = PawPeachDeep, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${profile?.streakDays ?: 0} day streak", style = MaterialTheme.typography.labelSmall, color = PawPeachDeep)
                                }
                            }
                            Text("$petCount pets • $taskCount tasks", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4F4863))
                        }
                    }
                }
            }
        }

        // Language selector
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Language", style = MaterialTheme.typography.titleMedium)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { lang ->
                            PastelFilterPill(
                                label = lang.label,
                                selected = currentLang == lang.code,
                                onClick = { onUpdatePreference(mapOf("preferredLanguage" to lang.code)) }
                            )
                        }
                    }
                    Text(
                        text = "Timezone: ${TimeZone.getDefault().id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Units & Theme
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Weight Units", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PastelFilterPill(
                            label = "Metric (kg)",
                            selected = currentUnit == "metric",
                            onClick = { onUpdatePreference(mapOf("preferredUnit" to "metric")) }
                        )
                        PastelFilterPill(
                            label = "Imperial (lb)",
                            selected = currentUnit == "imperial",
                            onClick = { onUpdatePreference(mapOf("preferredUnit" to "imperial")) }
                        )
                    }
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (key, label) ->
                            PastelFilterPill(
                                label = label,
                                selected = currentTheme == key,
                                onClick = { onUpdatePreference(mapOf("themeMode" to key)) }
                            )
                        }
                    }
                }
            }
        }

        // Data & Legal actions (Play Store compliant export, privacy, delete account)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Download,
                        title = "Export My Pet Data (JSON)",
                        subtitle = "Share or back up your records",
                        onClick = {
                            scope.launch {
                                onExportData()
                                    .onSuccess { json ->
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "PawBloom Pet Care Data Export")
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Export PawBloom Data"))
                                    }
                                    .onFailure { onToast(it.localizedMessage ?: "Export failed.") }
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Policy,
                        title = "Privacy Policy & Terms",
                        subtitle = "How PawBloom protects your data",
                        onClick = { showPrivacyDialog = true }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Info,
                        title = "About PawBloom",
                        subtitle = "Version 1.0 • Every Paw Deserves Love.",
                        onClick = { showAboutDialog = true }
                    )
                }
            }
        }

        // Sign Out & Account Deletion
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete Account & Cloud Data")
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy & Terms") },
            text = {
                Text(
                    "• Your pet profiles, schedules, health logs, and supply lists are stored privately under your Google-authenticated account.\n" +
                        "• Photos are chosen with the zero-permission Android Photo Picker — PawBloom never requests broad gallery access.\n" +
                        "• PawBloom AI Buddy provides general educational pet-care info only and never diagnoses medical conditions.\n" +
                        "• You may export or permanently delete all your data at any time from Settings."
                )
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) { Text("Got It") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About PawBloom") },
            text = {
                Text(
                    "PawBloom v1.0\nEvery Paw Deserves Love.\n\nA serene pet care & wellness companion crafted for cat, dog, rabbit, bird, and small-pet families worldwide."
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account & Data?") },
            text = { Text("This permanently deletes all pet profiles, schedules, health records, and supplies saved in your PawBloom cloud account.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            onDeleteAccount()
                                .onSuccess { onToast("Account data deleted.") }
                                .onFailure { onToast(it.localizedMessage ?: "Couldn't delete data.") }
                        }
                    }
                ) { Text("Delete Forever") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(PawMintSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
