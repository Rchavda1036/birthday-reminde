package com.birthdayheadsup.app.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.birthdayheadsup.app.backup.ImportExportManager
import com.birthdayheadsup.app.data.local.CustomRelationshipEntity
import com.birthdayheadsup.app.data.model.AccentColor
import com.birthdayheadsup.app.data.model.ThemeMode
import com.birthdayheadsup.app.ui.theme.AccentPalettes
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    accentColor: AccentColor,
    customRelationships: List<CustomRelationshipEntity>,
    importExportManager: ImportExportManager,
    needsNotificationPermission: Boolean,
    needsExactAlarmPermission: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onDeleteCustomRelationship: (Long) -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarms: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var pendingBackupExportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingBackupImportUri by remember { mutableStateOf<Uri?>(null) }
    var busyLabel by remember { mutableStateOf<String?>(null) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    // SAF launchers — works seamlessly with Local Storage AND Google Drive (zero API keys!)
    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) scope.launch {
            busyLabel = "Exporting CSV..."
            importExportManager.exportCsv(uri)
                .onSuccess { count -> toast("Exported $count profile(s) to CSV.") }
                .onFailure { toast("CSV export failed: ${it.message}") }
            busyLabel = null
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            busyLabel = "Importing CSV..."
            importExportManager.importCsv(uri)
                .onSuccess { toast(it.toUserMessage("CSV")) }
                .onFailure { toast("CSV import failed: ${it.message}") }
            busyLabel = null
        }
    }

    val xlsxExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) scope.launch {
            busyLabel = "Exporting Excel..."
            importExportManager.exportXlsx(uri)
                .onSuccess { count -> toast("Exported $count profile(s) to Excel (.xlsx).") }
                .onFailure { toast("Excel export failed: ${it.message}") }
            busyLabel = null
        }
    }

    val xlsxImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            busyLabel = "Importing Excel..."
            importExportManager.importXlsx(uri)
                .onSuccess { toast(it.toUserMessage("Excel")) }
                .onFailure { toast("Excel import failed: ${it.message}") }
            busyLabel = null
        }
    }

    val vcfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/vcard")
    ) { uri ->
        if (uri != null) scope.launch {
            busyLabel = "Exporting vCard..."
            importExportManager.exportVCard(uri)
                .onSuccess { count -> toast("Exported $count profile(s) to vCard (.vcf).") }
                .onFailure { toast("vCard export failed: ${it.message}") }
            busyLabel = null
        }
    }

    val vcfImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            busyLabel = "Importing vCard..."
            importExportManager.importVCard(uri)
                .onSuccess { toast(it.toUserMessage("vCard")) }
                .onFailure { toast("vCard import failed: ${it.message}") }
            busyLabel = null
        }
    }

    val encryptedBackupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) pendingBackupExportUri = uri
    }

    val encryptedBackupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingBackupImportUri = uri
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item(key = "header") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (busyLabel != null) {
            item(key = "busy") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = busyLabel!!,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // 1. Appearance: Theme Mode + Accent Color selector
        item(key = "appearance") {
            SettingsSectionCard(
                icon = Icons.Rounded.Palette,
                title = "Appearance"
            ) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onThemeModeChange(mode) }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (mode) {
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                ThemeMode.SYSTEM -> Icons.Rounded.SettingsSuggest
                            },
                            contentDescription = null,
                            tint = if (themeMode == mode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = mode.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RadioButton(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Accent Color",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = accentColor.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentColor.entries.forEach { option ->
                        val palette = AccentPalettes.getValue(option)
                        val isSelected = accentColor == option
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "swatch_scale"
                        )
                        val ringColor by animateColorAsState(
                            targetValue = if (isSelected) palette.swatch else Color.Transparent,
                            animationSpec = tween(160),
                            label = "swatch_ring"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAccentColorChange(option) }
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .border(
                                        width = 2.5.dp,
                                        color = ringColor,
                                        shape = CircleShape
                                    )
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(palette.swatch)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "${option.label} selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. Notification & Alarm Permissions
        item(key = "alerts") {
            SettingsSectionCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "Alerts & Reliability"
            ) {
                PermissionRow(
                    label = "Notifications",
                    granted = !needsNotificationPermission,
                    onAction = onRequestNotifications
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PermissionRow(
                    label = "Exact Alarms (Doze-safe)",
                    granted = !needsExactAlarmPermission,
                    onAction = onRequestExactAlarms
                )
                Text(
                    text = "Alarms use Android AlarmManager with BOOT_COMPLETED recovery so reminders survive reboots completely offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. Custom Relationship Categories manager
        item(key = "custom_relationships") {
            SettingsSectionCard(
                icon = Icons.Rounded.Label,
                title = "Custom Relationship Categories"
            ) {
                if (customRelationships.isEmpty()) {
                    Text(
                        text = "No custom categories saved yet. Choose \"Custom\" in the relationship dropdown when adding a profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    customRelationships.forEachIndexed { idx, rel ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rel.label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteCustomRelationship(rel.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete ${rel.label}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < customRelationships.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }

        // 4. Encrypted Full Backup (Local Storage & Google Drive via SAF)
        item(key = "encrypted_backup") {
            SettingsSectionCard(
                icon = Icons.Rounded.CloudUpload,
                title = "Encrypted Backup (Local & Google Drive)"
            ) {
                Text(
                    text = "Uses Android's Storage Access Framework to save or restore an AES-256-GCM encrypted backup file (.bhu) containing all profiles, reminders, notes, custom categories, settings, and optional photos. Works with Local Storage or Google Drive with zero API keys.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { encryptedBackupExportLauncher.launch("birthday_heads_up_backup.bhu") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup")
                    }
                    OutlinedButton(
                        onClick = { encryptedBackupImportLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // 5. Multi-Format Import & Export (CSV, XLSX, vCard file-only)
        item(key = "import_export") {
            SettingsSectionCard(
                icon = Icons.Rounded.FileUpload,
                title = "Import & Export Files"
            ) {
                Text(
                    text = "Duplicates are automatically skipped on import and all alarms reschedule automatically. vCard works strictly with files (no phone contacts access).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FormatRow(
                    label = "CSV (.csv)",
                    enabled = busyLabel == null,
                    onExport = { csvExportLauncher.launch("birthdays.csv") },
                    onImport = { csvImportLauncher.launch(arrayOf("text/*", "text/csv", "application/csv", "*/*")) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FormatRow(
                    label = "Excel (.xlsx)",
                    enabled = busyLabel == null,
                    onExport = { xlsxExportLauncher.launch("birthdays.xlsx") },
                    onImport = {
                        xlsxImportLauncher.launch(
                            arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*")
                        )
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FormatRow(
                    label = "vCard (.vcf)",
                    enabled = busyLabel == null,
                    onExport = { vcfExportLauncher.launch("birthdays.vcf") },
                    onImport = { vcfImportLauncher.launch(arrayOf("text/vcard", "text/x-vcard", "*/*")) }
                )
            }
        }

        // 6. Privacy guarantee card
        item(key = "privacy") {
            SettingsSectionCard(
                icon = Icons.Rounded.Security,
                title = "Privacy & Encryption"
            ) {
                Text(
                    text = "• Database encrypted at rest with SQLCipher (AES-256) and a random key protected by Android Keystore.\n" +
                        "• Zero internet permission, zero trackers, zero login.\n" +
                        "• Strictly NO phone contacts integration or READ_CONTACTS permission.\n" +
                        "• Profile photos stay inside app-private internal storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        }
    }

    // Encrypted backup export passphrase dialog
    pendingBackupExportUri?.let { uri ->
        var passphrase by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var includePhotos by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { pendingBackupExportUri = null },
            title = { Text("Encrypt Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose a passphrase to encrypt this backup with AES-256-GCM. You will need it to restore.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it; error = null },
                        label = { Text("Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it; error = null },
                        label = { Text("Confirm Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includePhotos, onCheckedChange = { includePhotos = it })
                        Text("Include profile photos", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (passphrase.length < 4) {
                        error = "Use at least 4 characters."
                        return@TextButton
                    }
                    if (passphrase != confirm) {
                        error = "Passphrases do not match."
                        return@TextButton
                    }
                    pendingBackupExportUri = null
                    scope.launch {
                        busyLabel = "Encrypting backup..."
                        importExportManager.exportEncryptedBackup(uri, passphrase, includePhotos)
                            .onSuccess { count -> toast("Encrypted backup saved ($count profile(s)).") }
                            .onFailure { toast("Backup failed: ${it.message}") }
                        busyLabel = null
                    }
                }) { Text("Save Backup") }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackupExportUri = null }) { Text("Cancel") }
            }
        )
    }

    // Encrypted backup restore passphrase dialog
    pendingBackupImportUri?.let { uri ->
        var passphrase by remember { mutableStateOf("") }
        var replaceExisting by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { pendingBackupImportUri = null },
            title = { Text("Restore Encrypted Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it; error = null },
                        label = { Text("Backup Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = replaceExisting, onCheckedChange = { replaceExisting = it })
                        Text("Replace existing profiles", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (passphrase.isEmpty()) {
                        error = "Enter the backup passphrase."
                        return@TextButton
                    }
                    pendingBackupImportUri = null
                    scope.launch {
                        busyLabel = "Decrypting backup..."
                        importExportManager.importEncryptedBackup(uri, passphrase, replaceExisting)
                            .onSuccess { toast(it.toUserMessage("Encrypted Backup")) }
                            .onFailure { toast("Restore failed: ${it.message}") }
                        busyLabel = null
                    }
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackupImportUri = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Allowed",
                tint = Color(0xFF16A34A),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Allowed",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF16A34A)
            )
        } else {
            TextButton(onClick = onAction) {
                Text("Enable")
            }
        }
    }
}

@Composable
private fun FormatRow(
    label: String,
    enabled: Boolean = true,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(onClick = onExport, enabled = enabled, shape = RoundedCornerShape(10.dp)) {
            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Export")
        }
        OutlinedButton(onClick = onImport, enabled = enabled, shape = RoundedCornerShape(10.dp)) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Import")
        }
    }
}
