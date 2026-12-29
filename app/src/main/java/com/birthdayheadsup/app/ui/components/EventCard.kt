package com.birthdayheadsup.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.birthdayheadsup.app.data.model.EventType
import com.birthdayheadsup.app.data.model.EventWithReminders
import java.time.LocalDate

@Composable
fun EventCard(
    item: EventWithReminders,
    today: LocalDate,
    onClick: () -> Unit,
    onQuickWish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val daysLeft = remember(item.event.month, item.event.day, today) { item.daysUntil(today) }
    val yearsLabel = remember(item.event.month, item.event.day, item.event.year, item.event.hideAge, item.event.eventType, today) {
        item.displayYearsLabel(today)
    }
    val meta = remember(item.event.month, item.event.day, item.event.relationship) {
        buildList {
            add(item.shortDateLabel())
            if (item.event.relationship.isNotBlank()) add(item.event.relationship)
        }.joinToString(" • ")
    }
    val accent = if (item.eventType == EventType.ANNIVERSARY) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val tertiary = MaterialTheme.colorScheme.tertiary
    val border = remember(daysLeft, item.event.isFavourite, accent, tertiary, outlineVariant) {
        if (daysLeft == 0L) {
            BorderStroke(1.5.dp, accent.copy(alpha = 0.7f))
        } else if (item.event.isFavourite) {
            BorderStroke(1.dp, tertiary.copy(alpha = 0.45f))
        } else {
            BorderStroke(1.dp, outlineVariant)
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = border,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(
                name = item.event.name,
                photoPath = item.event.photoPath,
                size = 52.dp,
                borderColor = if (daysLeft == 0L) accent else null
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.event.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.event.isFavourite) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Favourite",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (item.eventType == EventType.ANNIVERSARY) {
                            Icons.Rounded.Favorite
                        } else {
                            Icons.Rounded.Cake
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (yearsLabel != null) {
                    Text(
                        text = yearsLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CountdownBadge(
                    daysUntil = daysLeft,
                    eventType = item.eventType
                )
                IconButton(
                    onClick = onQuickWish,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = "Send 1-tap wish",
                        tint = Color(0xFF16A34A),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
