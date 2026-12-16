package com.gamelauncher.hub.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamelauncher.hub.Game
import com.gamelauncher.hub.R
import com.gamelauncher.hub.ui.theme.ArcadeBg
import com.gamelauncher.hub.ui.theme.ArcadeBorder
import com.gamelauncher.hub.ui.theme.ArcadeCard
import com.gamelauncher.hub.ui.theme.ArcadeCardElevated
import com.gamelauncher.hub.ui.theme.ArcadeCyan
import com.gamelauncher.hub.ui.theme.ArcadeEmerald
import com.gamelauncher.hub.ui.theme.ArcadeGold
import com.gamelauncher.hub.ui.theme.ArcadeIndigo
import com.gamelauncher.hub.ui.theme.ArcadeRose
import com.gamelauncher.hub.ui.theme.ArcadeSurface
import com.gamelauncher.hub.ui.theme.ArcadeTextPrimary
import com.gamelauncher.hub.ui.theme.ArcadeTextSecondary
import com.gamelauncher.hub.ui.theme.SpaceGroteskFontFamily
import java.util.Locale
import kotlin.math.abs

@Composable
fun NetworkStatusPill(
    isOnline: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = if (isOnline) ArcadeEmerald else ArcadeGold,
        label = "net_dot"
    )
    val bgColor = if (isOnline) Color(0xFF102A24) else Color(0xFF2B2210)
    val borderColor = if (isOnline) Color(0xFF1F5A4A) else Color(0xFF5A4518)

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("network_status_pill"),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(if (isOnline) R.string.status_online else R.string.status_offline),
                style = MaterialTheme.typography.labelMedium,
                color = dotColor
            )
        }
    }
}

@Composable
fun HeroSpotlightCard(
    game: Game,
    isContinue: Boolean,
    thumbnail: ImageBitmap?,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onPlayClick),
        shape = RoundedCornerShape(24.dp),
        color = ArcadeCard,
        border = BorderStroke(1.dp, ArcadeBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 176.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_arcade_hero),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEB0B0D14),
                                Color(0xBF0F1524),
                                Color(0x660B0D14)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ArcadeCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = stringResource(
                                if (isContinue) R.string.continue_playing else R.string.featured_label
                            ).uppercase(Locale.ROOT),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArcadeTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPlayClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcadeCyan,
                                contentColor = Color(0xFF041724)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hero_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.play_now),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OrientationBadge(orientation = game.orientation)
                    }
                }

                GameArtworkBox(
                    game = game,
                    thumbnail = thumbnail,
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, ArcadeCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                )
            }
        }
    }
}

@Composable
fun RecentGameChip(
    game: Game,
    thumbnail: ImageBitmap?,
    onLoadThumbnail: () -> Unit,
    onClick: () -> Unit
) {
    LaunchedEffect(game.id) { onLoadThumbnail() }

    Surface(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("recent_${game.id}"),
        shape = RoundedCornerShape(16.dp),
        color = ArcadeCard,
        border = BorderStroke(1.dp, ArcadeBorder)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameArtworkBox(
                game = game,
                thumbnail = thumbnail,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArcadeTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = orientationLabel(game.orientation),
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeTextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun GameGridCard(
    game: Game,
    thumbnail: ImageBitmap?,
    isFavorite: Boolean,
    onLoadThumbnail: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(game.id) { onLoadThumbnail() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("game_card_${game.id}"),
        shape = RoundedCornerShape(20.dp),
        color = ArcadeCard,
        border = BorderStroke(1.dp, ArcadeBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.12f)
            ) {
                GameArtworkBox(
                    game = game,
                    thumbnail = thumbnail,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x4D0B0D14),
                                    Color.Transparent,
                                    Color(0xB30B0D14)
                                )
                            )
                        )
                )

                OrientationBadge(
                    orientation = game.orientation,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("fav_${game.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x990B0D14)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite ${game.title}",
                            tint = if (isFavorite) ArcadeRose else ArcadeTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(ArcadeCardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = ArcadeCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GameArtworkBox(
    game: Game,
    thumbnail: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    if (thumbnail != null) {
        Image(
            bitmap = thumbnail,
            contentDescription = game.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val palette = remember(game.id) { paletteForGame(game.id) }
        val monogram = remember(game.title) { monogramFor(game.title) }
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(palette.first, palette.second)
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.82f, size.height * 0.22f)
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.18f),
                    radius = size.minDimension * 0.34f,
                    center = Offset(size.width * 0.18f, size.height * 0.85f)
                )
            }
            Text(
                text = monogram,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = Color.White,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun OrientationBadge(
    orientation: String,
    modifier: Modifier = Modifier
) {
    val icon = when (orientation) {
        "portrait" -> Icons.Rounded.StayCurrentPortrait
        "landscape" -> Icons.Rounded.StayCurrentLandscape
        else -> Icons.Rounded.ScreenRotation
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color(0xA60B0D14),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ArcadeTextSecondary,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = orientationLabel(orientation),
                style = MaterialTheme.typography.labelSmall,
                color = ArcadeTextPrimary
            )
        }
    }
}

@Composable
fun OpenWebGameDialog(
    isOnline: Boolean,
    recentUrls: List<String>,
    onDismiss: () -> Unit,
    onLaunchUrl: (String) -> Unit
) {
    var input by remember { mutableStateOf(recentUrls.firstOrNull() ?: "https://") }

    fun submit() {
        val raw = input.trim()
        if (raw.isEmpty() || raw == "https://" || raw == "http://") return
        val normalized = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) {
            raw
        } else {
            "https://$raw"
        }
        onLaunchUrl(normalized)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArcadeSurface,
        titleContentColor = ArcadeTextPrimary,
        textContentColor = ArcadeTextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = ArcadeCyan
            )
        },
        title = {
            Text(
                text = stringResource(R.string.web_game_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isOnline) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF2B2210),
                        border = BorderStroke(1.dp, Color(0xFF5A4518))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = ArcadeGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.offline_error_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArcadeGold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(stringResource(R.string.web_game_url_label)) },
                    placeholder = { Text(stringResource(R.string.web_game_url_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcadeCyan,
                        unfocusedBorderColor = ArcadeBorder,
                        focusedTextColor = ArcadeTextPrimary,
                        unfocusedTextColor = ArcadeTextPrimary,
                        cursorColor = ArcadeCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("web_url_input")
                )

                if (recentUrls.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recentUrls.take(3).forEach { url ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        input = url
                                        onLaunchUrl(url)
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = ArcadeCard,
                                border = BorderStroke(1.dp, ArcadeBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = ArcadeCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = url,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ArcadeTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcadeCyan,
                    contentColor = Color(0xFF041724)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("launch_web_url_button")
            ) {
                Text(stringResource(R.string.launch_url))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.cancel), color = ArcadeTextSecondary)
            }
        }
    )
}

private fun orientationLabel(orientation: String): String = when (orientation) {
    "portrait" -> "Portrait"
    "landscape" -> "Landscape"
    else -> "Auto"
}

private fun monogramFor(title: String): String {
    val words = title.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.size >= 2 -> "${words[0].first()}${words[1].first()}"
        title.length >= 2 -> title.substring(0, 2)
        else -> title
    }.uppercase(Locale.ROOT)
}

private fun paletteForGame(id: String): Pair<Color, Color> {
    val pairs = listOf(
        Color(0xFF0EA5E9) to Color(0xFF312E81),
        Color(0xFF6366F1) to Color(0xFF1E1B4B),
        Color(0xFF10B981) to Color(0xFF064E3B),
        Color(0xFFF59E0B) to Color(0xFF78350F),
        Color(0xFFEC4899) to Color(0xFF831843),
        Color(0xFF06B6D4) to Color(0xFF164E63),
        Color(0xFF8B5CF6) to Color(0xFF4C1D95),
        Color(0xFFF43F5E) to Color(0xFF881337)
    )
    return pairs[abs(id.hashCode()) % pairs.size]
}
