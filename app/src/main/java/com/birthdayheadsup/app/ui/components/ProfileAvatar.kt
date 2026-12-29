package com.birthdayheadsup.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.birthdayheadsup.app.ui.theme.AvatarPalette
import java.io.File
import kotlin.math.abs

@Composable
fun ProfileAvatar(
    name: String,
    photoPath: String?,
    size: Dp = 50.dp,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bgColor = remember(name) {
        AvatarPalette[abs(name.trim().lowercase().hashCode()) % AvatarPalette.size]
    }
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "?" }
    }

    // Avoid synchronous File.exists() disk I/O on the main thread during composition;
    // Coil checks/decodes off the main thread and triggers onError if missing.
    var loadFailed by remember(photoPath) { mutableStateOf(false) }
    val imageRequest = remember(photoPath, context) {
        photoPath?.takeIf { it.isNotBlank() }?.let { path ->
            ImageRequest.Builder(context)
                .data(File(path))
                .crossfade(160)
                .build()
        }
    }

    val borderMod = if (borderColor != null) {
        modifier.border(2.dp, borderColor, CircleShape)
    } else {
        modifier
    }

    Box(
        modifier = borderMod
            .size(size)
            .clip(CircleShape)
            .background(bgColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.Bold
            ),
            color = bgColor
        )
        if (imageRequest != null && !loadFailed) {
            AsyncImage(
                model = imageRequest,
                contentDescription = "$name photo",
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        }
    }
}
