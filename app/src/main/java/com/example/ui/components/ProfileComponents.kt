package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Label
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Circular Onyx profile avatar: shows the user's saved local photo when present, or the
 * first-letter display badge on Onyx's elevated obsidian surface.
 */
@Composable
fun OnyxProfileAvatar(
    displayName: String,
    defaultName: String,
    avatarPath: String?,
    avatarVersion: Int,
    size: Dp = 54.dp,
    badgeFontSize: TextUnit = 24.sp,
    ringBrush: Brush? = null,
    ringWidth: Dp = 2.5.dp,
    shadowElevation: Dp = 0.dp,
    shadowColor: Color = OnyxAccent.copy(alpha = 0.35f),
    modifier: Modifier = Modifier
) {
    val effectiveName = displayName.trim().ifBlank { defaultName }
    val initial = effectiveName.firstOrNull()?.uppercaseChar()?.toString() ?: "O"

    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = avatarPath, key2 = avatarVersion) {
        value = if (avatarPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                val file = File(avatarPath)
                if (file.exists() && file.length() > 0L) {
                    BitmapFactory.decodeFile(file.absolutePath)
                } else null
            }
        }
    }

    val ringModifier = when {
        ringBrush != null -> Modifier.border(ringWidth, ringBrush, CircleShape)
        bitmap != null -> Modifier.border(1.5.dp, OnyxAccent.copy(alpha = 0.6f), CircleShape)
        else -> Modifier
    }
    val shadowModifier = if (shadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = shadowElevation,
            shape = CircleShape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(shadowModifier)
            .clip(CircleShape)
            .background(TertiarySystemBackground, CircleShape)
            .then(ringModifier),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = effectiveName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                fontFamily = ThmanyahSerifDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = badgeFontSize,
                color = Label
            )
        }
    }
}

/** Human-readable relative/absolute formatter for real `.ox` backup timestamps. */
fun formatBackupTimestamp(context: Context, timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return ""
    val diffMs = (nowMs - timestampMs).coerceAtLeast(0L)
    val minutes = (diffMs / 60_000L).toInt()
    val hours = (diffMs / 3_600_000L).toInt()
    return when {
        minutes < 1 -> context.getString(R.string.backup_time_just_now)
        minutes < 60 -> context.getString(R.string.backup_time_minutes_ago, minutes)
        hours < 24 -> context.getString(R.string.backup_time_hours_ago, hours)
        else -> {
            val locale = Locale.getDefault()
            val pattern = if (locale.language == "ar") "d MMM yyyy" else "MMM d, yyyy"
            SimpleDateFormat(pattern, locale).format(Date(timestampMs))
        }
    }
}
