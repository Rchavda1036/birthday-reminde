package com.birthdayheadsup.app.ui.screens.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.birthdayheadsup.app.data.local.EventEntity
import com.birthdayheadsup.app.data.local.PhotoStorage
import com.birthdayheadsup.app.data.local.ReminderEntity
import com.birthdayheadsup.app.data.model.EventType
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.data.model.RelationshipCatalog
import com.birthdayheadsup.app.data.model.ReminderOffsetType
import com.birthdayheadsup.app.data.model.ReminderPresets
import com.birthdayheadsup.app.domain.DateCalculator
import com.birthdayheadsup.app.domain.WishTemplates
import com.birthdayheadsup.app.ui.components.ProfileAvatar
import com.birthdayheadsup.app.ui.components.SearchableRelationshipPicker
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class DraftReminder(
    val offsetType: ReminderOffsetType,
    val amount: Int,
    val customHour: Int? = null,
    val customMinute: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventEditorScreen(
    existing: EventWithReminders?,
    prefillMonth: Int?,
    prefillDay: Int?,
    savedCustomRelationships: List<String>,
    onSave: (EventEntity, List<ReminderEntity>, previousPhotoPath: String?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }

    val initialEvent = existing?.event
    val originalPhotoPath = remember(existing?.event?.id) { initialEvent?.photoPath }

    var name by remember(existing?.event?.id) { mutableStateOf(initialEvent?.name.orEmpty()) }
    var eventType by remember(existing?.event?.id) {
        mutableStateOf(EventType.fromStorage(initialEvent?.eventType))
    }
    var month by remember(existing?.event?.id) {
        mutableIntStateOf(initialEvent?.month ?: prefillMonth ?: today.monthValue)
    }
    var day by remember(existing?.event?.id) {
        mutableIntStateOf(initialEvent?.day ?: prefillDay ?: today.dayOfMonth)
    }
    var yearText by remember(existing?.event?.id) {
        mutableStateOf(initialEvent?.year?.toString().orEmpty())
    }
    var hideAge by remember(existing?.event?.id) { mutableStateOf(initialEvent?.hideAge ?: false) }
    var isFavourite by remember(existing?.event?.id) { mutableStateOf(initialEvent?.isFavourite ?: false) }
    var reminderHour by remember(existing?.event?.id) { mutableStateOf(initialEvent?.reminderHour) }
    var reminderMinute by remember(existing?.event?.id) { mutableStateOf(initialEvent?.reminderMinute) }
    var photoPath by remember(existing?.event?.id) { mutableStateOf(initialEvent?.photoPath) }

    val initialRel = initialEvent?.relationship ?: "Friend"
    val initialIsCustom = remember(existing?.event?.id, savedCustomRelationships) {
        RelationshipCatalog.isCustom(initialRel) &&
            savedCustomRelationships.none { it.equals(initialRel, ignoreCase = true) }
    }
    var selectedRelationship by remember(existing?.event?.id) { mutableStateOf(initialRel) }
    var isCustomRelMode by remember(existing?.event?.id) { mutableStateOf(initialIsCustom) }
    var customRelText by remember(existing?.event?.id) {
        mutableStateOf(if (initialIsCustom) initialRel else "")
    }

    var notes by remember(existing?.event?.id) { mutableStateOf(initialEvent?.notes.orEmpty()) }
    var customMessage by remember(existing?.event?.id) { mutableStateOf(initialEvent?.customMessage.orEmpty()) }
    var default7DayEnabled by remember(existing?.event?.id) {
        mutableStateOf(initialEvent?.default7DayReminderEnabled ?: true)
    }
    var onDayEnabled by remember(existing?.event?.id) {
        mutableStateOf(initialEvent?.onDayReminderEnabled ?: true)
    }

    val customReminders = remember(existing?.event?.id) {
        mutableStateListOf<DraftReminder>().apply {
            existing?.reminders?.forEach { r ->
                val type = runCatching { ReminderOffsetType.valueOf(r.offsetType) }
                    .getOrDefault(ReminderOffsetType.DAYS_BEFORE)
                add(DraftReminder(type, r.offsetAmount, r.customHour, r.customMinute))
            }
        }
    }

    var showMonthDropdown by remember { mutableStateOf(false) }
    var showDayDropdown by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var yearError by remember { mutableStateOf<String?>(null) }
    var isSavingPhoto by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingPhoto = true
            scope.launch {
                val saved = PhotoStorage.savePhotoFromUri(context, uri)
                if (saved != null) photoPath = saved
                isSavingPhoto = false
            }
        }
    }

    val maxDaysInSelectedMonth = remember(month, yearText) {
        val yr = yearText.toIntOrNull()
        DateCalculator.daysInMonth(month, yr)
    }
    if (day > maxDaysInSelectedMonth) day = maxDaysInSelectedMonth

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existing == null) "Add Celebration" else "Edit Profile",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { isFavourite = !isFavourite }) {
                        Icon(
                            imageVector = if (isFavourite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Toggle favourite",
                            tint = if (isFavourite) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Profile Photo section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    ProfileAvatar(
                        name = name.ifBlank { "?" },
                        photoPath = photoPath,
                        size = 92.dp,
                        modifier = Modifier.clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = "Pick photo",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSavingPhoto
                    ) {
                        Text(if (photoPath == null) "Add Photo" else "Change Photo")
                    }
                    if (photoPath != null) {
                        TextButton(onClick = { photoPath = null }) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Event Type segmented button
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                EventType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = eventType == type,
                        onClick = { eventType = type },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = EventType.entries.size),
                        icon = {
                            Icon(
                                imageVector = if (type == EventType.BIRTHDAY) Icons.Rounded.Cake else Icons.Rounded.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    ) {
                        Text(type.label)
                    }
                }
            }

            // Name (required)
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text("Name *") },
                placeholder = {
                    Text(if (eventType == EventType.BIRTHDAY) "e.g. Aarav Sharma" else "e.g. Mom & Dad")
                },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Date row: Month + Day (required) + Year (optional)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Date",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Month picker
                    Box(modifier = Modifier.weight(1.4f)) {
                        OutlinedTextField(
                            value = DateCalculator.monthName(month),
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Month *") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showMonthDropdown = true }
                        )
                        DropdownMenu(
                            expanded = showMonthDropdown,
                            onDismissRequest = { showMonthDropdown = false }
                        ) {
                            for (m in 1..12) {
                                DropdownMenuItem(
                                    text = { Text(DateCalculator.monthName(m)) },
                                    onClick = {
                                        month = m
                                        showMonthDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Day picker
                    Box(modifier = Modifier.weight(0.9f)) {
                        OutlinedTextField(
                            value = day.toString(),
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Day *") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showDayDropdown = true }
                        )
                        DropdownMenu(
                            expanded = showDayDropdown,
                            onDismissRequest = { showDayDropdown = false }
                        ) {
                            for (d in 1..maxDaysInSelectedMonth) {
                                DropdownMenuItem(
                                    text = { Text(d.toString()) },
                                    onClick = {
                                        day = d
                                        showDayDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Year (optional)
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) {
                                yearText = input
                                yearError = null
                            }
                        },
                        label = { Text("Year") },
                        placeholder = { Text("Opt.") },
                        isError = yearError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (yearError != null) {
                    Text(
                        text = yearError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Hide Age toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (eventType == EventType.BIRTHDAY) "Hide Age" else "Hide Years Count",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Keep year saved privately without showing calculated age",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = hideAge, onCheckedChange = { hideAge = it })
                }
            }

            // Searchable Relationship Dropdown (Custom pinned at top!)
            SearchableRelationshipPicker(
                selectedRelationship = selectedRelationship,
                isCustomMode = isCustomRelMode,
                customRelationshipText = customRelText,
                savedCustomCategories = savedCustomRelationships,
                onSelectPredefined = { label ->
                    selectedRelationship = label
                    isCustomRelMode = false
                    customRelText = ""
                },
                onSelectCustomMode = {
                    isCustomRelMode = true
                },
                onCustomTextChange = { customRelText = it }
            )

            // Favourite / Priority toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Favourite / Priority", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Pin and highlight this person in your upcoming list",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = isFavourite, onCheckedChange = { isFavourite = it })
                }
            }

            // Reminder Time & Smart Reminders Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Smart Reminders",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Reminder time (optional; defaults to 9:00 AM)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reminder Time", style = MaterialTheme.typography.bodyMedium)
                            val timeDisplay = if (reminderHour != null && reminderMinute != null) {
                                ReminderPresets.formatTime(reminderHour!!, reminderMinute!!)
                            } else {
                                "9:00 AM (default)"
                            }
                            Text(
                                text = timeDisplay,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (reminderHour != null) {
                            TextButton(onClick = {
                                reminderHour = null
                                reminderMinute = null
                            }) {
                                Text("Reset")
                            }
                        }
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Set Time")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("7 days before (default)", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Automatic early heads-up alert",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = default7DayEnabled, onCheckedChange = { default7DayEnabled = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("On the day", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Celebration day alert at reminder time",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = onDayEnabled, onCheckedChange = { onDayEnabled = it })
                    }

                    // Custom reminders list
                    if (customReminders.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Custom Reminders",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        customReminders.forEachIndexed { idx, draft ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ReminderPresets.formatLabel(
                                        draft.offsetType,
                                        draft.amount,
                                        draft.customHour,
                                        draft.customMinute
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { customReminders.removeAt(idx) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Remove reminder",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showAddReminderDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AddAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Custom Reminder")
                    }
                }
            }

            // Personal Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Personal Notes") },
                placeholder = { Text("Gift ideas, preferences, favourite cake, etc.") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Custom Birthday / Anniversary Message
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = customMessage,
                    onValueChange = { customMessage = it },
                    label = { Text("Custom ${eventType.label} Message") },
                    placeholder = { Text("Saved for 1-tap WhatsApp, SMS & Share wishes") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                AssistChip(
                    onClick = {
                        val yr = yearText.toIntOrNull()
                        val years = if (yr != null && !hideAge) {
                            DateCalculator.nextOccurrence(month, day, today).year - yr
                        } else null
                        customMessage = WishTemplates.defaultWish(
                            name = name.ifBlank { "friend" },
                            eventType = eventType,
                            customMessage = "",
                            years = years?.takeIf { it > 0 }
                        )
                    },
                    label = { Text("Use Wish Template") },
                    leadingIcon = {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
            }

            // Save button
            Button(
                enabled = !isSaving && !isSavingPhoto,
                onClick = {
                    if (isSaving) return@Button
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        nameError = "Name is required"
                        return@Button
                    }
                    val parsedYear = yearText.trim().takeIf { it.isNotEmpty() }?.let { txt ->
                        val yr = txt.toIntOrNull()
                        if (yr == null || yr !in 1900..today.year + 1) {
                            yearError = "Enter a valid year (1900–${today.year + 1})"
                            return@Button
                        }
                        yr
                    }
                    val finalRelationship = if (isCustomRelMode) {
                        customRelText.trim().ifBlank { "Friend" }
                    } else {
                        selectedRelationship.trim().ifBlank { "Friend" }
                    }

                    val entity = EventEntity(
                        id = initialEvent?.id ?: 0L,
                        name = trimmedName,
                        eventType = eventType.name,
                        day = day,
                        month = month,
                        year = parsedYear,
                        hideAge = hideAge,
                        reminderHour = reminderHour,
                        reminderMinute = reminderMinute,
                        photoPath = photoPath,
                        relationship = finalRelationship,
                        isFavourite = isFavourite,
                        notes = notes.trim(),
                        customMessage = customMessage.trim(),
                        default7DayReminderEnabled = default7DayEnabled,
                        onDayReminderEnabled = onDayEnabled,
                        createdAt = initialEvent?.createdAt ?: System.currentTimeMillis()
                    )
                    val reminderEntities = customReminders.map { d ->
                        ReminderEntity(
                            eventId = entity.id,
                            offsetType = d.offsetType.name,
                            offsetAmount = d.amount,
                            customHour = d.customHour,
                            customMinute = d.customMinute,
                            enabled = true
                        )
                    }
                    isSaving = true
                    onSave(entity, reminderEntities, originalPhotoPath)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (isSaving) "Saving..." else if (existing == null) "Save Celebration" else "Save Changes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            }
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = reminderHour ?: 9,
            initialMinute = reminderMinute ?: 0,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Reminder Time") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    reminderHour = pickerState.hour
                    reminderMinute = pickerState.minute
                    showTimePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddReminderDialog) {
        var selectedType by remember { mutableStateOf(ReminderOffsetType.DAYS_BEFORE) }
        var amountText by remember { mutableStateOf("3") }
        var customTimeHour by remember { mutableStateOf<Int?>(null) }
        var customTimeMinute by remember { mutableStateOf<Int?>(null) }
        var showSubTimePicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddReminderDialog = false },
            title = { Text("Add Custom Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Quick presets", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("3 days before", ReminderOffsetType.DAYS_BEFORE, 3),
                            Triple("1 day before", ReminderOffsetType.DAYS_BEFORE, 1),
                            Triple("2 hours before", ReminderOffsetType.HOURS_BEFORE, 2),
                            Triple("Exact day", ReminderOffsetType.ON_DAY, 0)
                        ).forEach { (label, t, a) ->
                            AssistChip(
                                onClick = {
                                    customReminders.add(DraftReminder(t, a))
                                    showAddReminderDialog = false
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    HorizontalDivider()
                    Text("Or build your own", style = MaterialTheme.typography.labelMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReminderOffsetType.entries.forEach { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = { selectedType = t },
                                label = {
                                    Text(
                                        when (t) {
                                            ReminderOffsetType.DAYS_BEFORE -> "Days"
                                            ReminderOffsetType.HOURS_BEFORE -> "Hours"
                                            ReminderOffsetType.ON_DAY -> "On day"
                                        }
                                    )
                                }
                            )
                        }
                    }

                    if (selectedType != ReminderOffsetType.ON_DAY) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 3) amountText = it },
                            label = {
                                Text(
                                    if (selectedType == ReminderOffsetType.DAYS_BEFORE) "Days before event"
                                    else "Hours before event"
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (selectedType != ReminderOffsetType.HOURS_BEFORE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (customTimeHour != null && customTimeMinute != null) {
                                    "At ${ReminderPresets.formatTime(customTimeHour!!, customTimeMinute!!)}"
                                } else {
                                    "Uses profile reminder time"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showSubTimePicker = true }) {
                                Text("Set time")
                            }
                            if (customTimeHour != null) {
                                IconButton(onClick = {
                                    customTimeHour = null
                                    customTimeMinute = null
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear time", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = if (selectedType == ReminderOffsetType.ON_DAY) {
                        0
                    } else {
                        amountText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    }
                    customReminders.add(DraftReminder(selectedType, amt, customTimeHour, customTimeMinute))
                    showAddReminderDialog = false
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddReminderDialog = false }) {
                    Text("Cancel")
                }
            }
        )

        if (showSubTimePicker) {
            val subState = rememberTimePickerState(
                initialHour = customTimeHour ?: reminderHour ?: 9,
                initialMinute = customTimeMinute ?: reminderMinute ?: 0,
                is24Hour = false
            )
            AlertDialog(
                onDismissRequest = { showSubTimePicker = false },
                title = { Text("Reminder Time") },
                text = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TimePicker(state = subState)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        customTimeHour = subState.hour
                        customTimeMinute = subState.minute
                        showSubTimePicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showSubTimePicker = false }) { Text("Cancel") }
                }
            )
        }
    }
}
