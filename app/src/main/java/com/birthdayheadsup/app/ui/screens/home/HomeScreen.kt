package com.birthdayheadsup.app.ui.screens.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.birthdayheadsup.app.data.model.EventType
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.data.model.FilterState
import com.birthdayheadsup.app.data.model.RelationshipCatalog
import com.birthdayheadsup.app.data.model.SortOption
import com.birthdayheadsup.app.ui.components.EventCard
import com.birthdayheadsup.app.ui.components.PermissionBanner
import com.birthdayheadsup.app.ui.components.WishBottomSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class HomeComputedData(
    val filtered: List<EventWithReminders>,
    val todayCount: Int,
    val nextWeekCount: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    events: List<EventWithReminders>,
    customRelationshipLabels: List<String>,
    needsNotificationPermission: Boolean,
    needsExactAlarmPermission: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarms: () -> Unit,
    onEventClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    var filter by remember { mutableStateOf(FilterState()) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showRelationshipSheet by remember { mutableStateOf(false) }
    var wishTarget by remember { mutableStateOf<EventWithReminders?>(null) }

    // Keep scroll states hoisted outside conditional branches so filtering never resets scroll
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    val availableRelationships by produceState(
        initialValue = RelationshipCatalog.filterCategories(customRelationshipLabels, emptyList()),
        key1 = customRelationshipLabels,
        key2 = events
    ) {
        value = withContext(Dispatchers.Default) {
            RelationshipCatalog.filterCategories(
                savedCustomCategories = customRelationshipLabels,
                existingEventRelationships = events.map { it.event.relationship }
            )
        }
    }

    // Offload search, filtering, sorting, and countdown stats off the main UI thread
    val computed by produceState(
        initialValue = HomeComputedData(events, 0, 0),
        key1 = events,
        key2 = filter,
        key3 = today
    ) {
        value = withContext(Dispatchers.Default) {
            val query = filter.searchQuery.trim().lowercase()
            val matched = events.filter { item ->
                val e = item.event
                if (filter.favouritesOnly && !e.isFavourite) return@filter false
                if (filter.eventTypeFilter != null && item.eventType != filter.eventTypeFilter) return@filter false
                if (filter.relationshipFilter != null && !e.relationship.equals(filter.relationshipFilter, ignoreCase = true)) {
                    return@filter false
                }
                if (query.isNotEmpty()) {
                    val hay = "${e.name} ${e.relationship} ${e.notes} ${e.eventType}".lowercase()
                    if (!hay.contains(query)) return@filter false
                }
                true
            }
            val sorted = when (filter.sortOption) {
                SortOption.UPCOMING -> matched.sortedWith(
                    compareBy<EventWithReminders> { it.daysUntil(today) }
                        .thenBy { it.event.name.lowercase() }
                )
                SortOption.NAME -> matched.sortedBy { it.event.name.lowercase() }
                SortOption.FAVOURITES_FIRST -> matched.sortedWith(
                    compareByDescending<EventWithReminders> { it.event.isFavourite }
                        .thenBy { it.daysUntil(today) }
                        .thenBy { it.event.name.lowercase() }
                )
            }
            val tCount = events.count { it.daysUntil(today) == 0L }
            val wCount = events.count { it.daysUntil(today) in 0L..7L }
            HomeComputedData(sorted, tCount, wCount)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        val useTwoColumns = maxWidth >= 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(10.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Birthday Heads-Up",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val subtitle = when {
                        events.isEmpty() -> "Private, offline birthday & anniversary tracker"
                        computed.todayCount > 0 -> "${computed.todayCount} celebrating today • ${computed.nextWeekCount} in next 7 days"
                        computed.nextWeekCount > 0 -> "${computed.nextWeekCount} upcoming in the next 7 days"
                        else -> "${events.size} saved celebration${if (events.size == 1) "" else "s"}"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Rounded.Sort, contentDescription = "Sort events")
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (filter.sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                        color = if (filter.sortOption == option) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    filter = filter.copy(sortOption = option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Permission banner (direct conditional rendering avoids layout-reflow jank)
            if (needsNotificationPermission || needsExactAlarmPermission) {
                PermissionBanner(
                    needsNotificationPermission = needsNotificationPermission,
                    needsExactAlarmPermission = needsExactAlarmPermission,
                    onRequestNotifications = onRequestNotifications,
                    onRequestExactAlarms = onRequestExactAlarms,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            // Quick Search bar
            OutlinedTextField(
                value = filter.searchQuery,
                onValueChange = { filter = filter.copy(searchQuery = it) },
                placeholder = { Text("Search name, relationship, notes...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { filter = filter.copy(searchQuery = "") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Filter Chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = filter.favouritesOnly,
                    onClick = { filter = filter.copy(favouritesOnly = !filter.favouritesOnly) },
                    label = { Text("Favourites") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                FilterChip(
                    selected = filter.eventTypeFilter == EventType.BIRTHDAY,
                    onClick = {
                        filter = filter.copy(
                            eventTypeFilter = if (filter.eventTypeFilter == EventType.BIRTHDAY) null else EventType.BIRTHDAY
                        )
                    },
                    label = { Text("Birthdays") }
                )
                FilterChip(
                    selected = filter.eventTypeFilter == EventType.ANNIVERSARY,
                    onClick = {
                        filter = filter.copy(
                            eventTypeFilter = if (filter.eventTypeFilter == EventType.ANNIVERSARY) null else EventType.ANNIVERSARY
                        )
                    },
                    label = { Text("Anniversaries") }
                )
                FilterChip(
                    selected = filter.relationshipFilter != null,
                    onClick = { showRelationshipSheet = true },
                    label = { Text(filter.relationshipFilter ?: "Relationship") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                if (filter.favouritesOnly || filter.eventTypeFilter != null || filter.relationshipFilter != null || filter.searchQuery.isNotBlank()) {
                    TextButton(onClick = { filter = FilterState(sortOption = filter.sortOption) }) {
                        Text("Reset")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (computed.filtered.isEmpty()) {
                EmptyHomeState(
                    hasAnyEvents = events.isNotEmpty(),
                    onAddClick = onAddClick,
                    onClearFilters = { filter = FilterState() }
                )
            } else if (useTwoColumns) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    gridItems(
                        items = computed.filtered,
                        key = { it.event.id },
                        contentType = { "event_card" }
                    ) { item ->
                        EventCard(
                            item = item,
                            today = today,
                            onClick = { onEventClick(item.event.id) },
                            onQuickWish = { wishTarget = item },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = computed.filtered,
                        key = { it.event.id },
                        contentType = { "event_card" }
                    ) { item ->
                        EventCard(
                            item = item,
                            today = today,
                            onClick = { onEventClick(item.event.id) },
                            onQuickWish = { wishTarget = item },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    if (showRelationshipSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var relQuery by remember { mutableStateOf("") }
        val filteredRels = remember(relQuery, availableRelationships) {
            if (relQuery.isBlank()) availableRelationships
            else availableRelationships.filter { it.lowercase().contains(relQuery.trim().lowercase()) }
        }
        ModalBottomSheet(
            onDismissRequest = { showRelationshipSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Filter by Relationship",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = relQuery,
                    onValueChange = { relQuery = it },
                    placeholder = { Text("Search category...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    item {
                        TextButton(
                            onClick = {
                                filter = filter.copy(relationshipFilter = null)
                                showRelationshipSheet = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "All Relationships",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                    items(filteredRels) { rel ->
                        TextButton(
                            onClick = {
                                filter = filter.copy(relationshipFilter = rel)
                                showRelationshipSheet = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rel,
                                fontWeight = if (filter.relationshipFilter.equals(rel, ignoreCase = true)) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }
            }
        }
    }

    wishTarget?.let { target ->
        WishBottomSheet(
            item = target,
            onDismiss = { wishTarget = null }
        )
    }
}

@Composable
private fun EmptyHomeState(
    hasAnyEvents: Boolean,
    onAddClick: () -> Unit,
    onClearFilters: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Celebration,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = if (hasAnyEvents) "No matching events" else "No celebrations yet",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (hasAnyEvents) {
                        "Try clearing your search or filters to view all saved celebrations."
                    } else {
                        "Add birthdays, anniversaries, and milestones manually. Everything stays encrypted on your device — zero login, zero contacts access."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = if (hasAnyEvents) onClearFilters else onAddClick,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (!hasAnyEvents) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(if (hasAnyEvents) "Clear Filters" else "Add First Celebration")
                }
            }
        }
    }
}
