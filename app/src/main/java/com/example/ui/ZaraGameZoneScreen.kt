package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.CustomGameEntry
import com.example.data.parseCustomGames
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

private enum class BuiltInGame(
    val shortLabel: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val gradientColors: List<Color>,
    val accent: Color
) {
    LUDO(
        shortLabel = "Ludo",
        title = "Ludo",
        subtitle = "Roll 6 & race Brsti!",
        icon = Icons.Rounded.Casino,
        gradientColors = listOf(Color(0xFFEF4444), Color(0xFFF97316)),
        accent = Color(0xFFFFB703)
    ),
    CHESS(
        shortLabel = "Chess",
        title = "Chess",
        subtitle = "Tactical duel vs Brsti",
        icon = Icons.Rounded.Extension,
        gradientColors = listOf(Color(0xFF6366F1), Color(0xFF9333EA)),
        accent = Color(0xFFC4B5FD)
    ),
    SNAKE_LADDER(
        shortLabel = "Saanp",
        title = "Snake & Ladder",
        subtitle = "Climb ladders, dodge snakes",
        icon = Icons.Rounded.GridOn,
        gradientColors = listOf(Color(0xFF10B981), Color(0xFF0D9488)),
        accent = Color(0xFF6EE7B7)
    ),
    CARROM(
        shortLabel = "Carrom",
        title = "Carrom",
        subtitle = "Strike Queen & win!",
        icon = Icons.Rounded.RadioButtonChecked,
        gradientColors = listOf(Color(0xFFD97706), Color(0xFFEAB308)),
        accent = Color(0xFFFDE047)
    )
}

@Composable
fun ZaraGameZoneScreen(
    appConfig: AppConfig,
    isPremiumOrAdmin: Boolean,
    customCharacterPath: String?,
    girlfriendMode: Boolean = false,
    languageCode: String = "hi",
    onSpeakCommentary: (String) -> Unit,
    onOpenFeatureLocked: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedRandomGame by remember { mutableStateOf(BuiltInGame.LUDO) }
    var activeGame by remember { mutableStateOf<BuiltInGame?>(null) }
    val customGames = remember(appConfig.customGamesJson) { parseCustomGames(appConfig.customGamesJson) }

    BackHandler {
        if (activeGame != null) {
            activeGame = null
        } else {
            onBack()
        }
    }

    val darkGameBg = Brush.verticalGradient(
        listOf(Color(0xFF130B29), Color(0xFF1D103D), Color(0xFF0E0820))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(darkGameBg)
    ) {
        if (activeGame != null) {
            PlayableMiniGameOverlay(
                game = activeGame!!,
                customCharacterPath = customCharacterPath,
                girlfriendMode = girlfriendMode,
                languageCode = languageCode,
                onSpeakCommentary = onSpeakCommentary,
                onClose = { activeGame = null }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp)
            ) {
                // Header: ← Games with Zara + GAME ZONE pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = Color(0xFF2B1C54),
                            border = BorderStroke(1.dp, Color(0xFF5B3FA8)),
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("game_zone_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Games with Brsti",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = Color.White
                            )
                            Text(
                                text = "GAME ZONE",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 1.6.sp,
                                color = Color(0xFFFACC15)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF332066),
                        border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isPremiumOrAdmin) "PRO" else "FREE",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // RANDOM MATCH Banner Card (matches Screenshot 8)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF241449),
                        border = BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFFEC4899), Color(0xFFFACC15)))
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF22C55E))
                                    )
                                    Text(
                                        text = "RANDOM MATCH",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        letterSpacing = 1.2.sp,
                                        color = Color(0xFFE9D5FF)
                                    )
                                }
                                Text(
                                    text = "Brsti ready hai!",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFFC4B5FD)
                                )
                            }

                            // 4 Quick Game Selector Pills: Ludo | Chess | Saanp | Carrom
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BuiltInGame.entries.forEach { game ->
                                    val selected = game == selectedRandomGame
                                    Surface(
                                        onClick = { selectedRandomGame = game },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("game_pill_${game.name.lowercase()}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) Color(0xFF7C3AED) else Color(0xFF170D33),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color(0xFFFACC15) else Color(0xFF4C338A)
                                        )
                                    ) {
                                        Text(
                                            text = game.shortLabel,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (selected) Color.White else Color(0xFFC4B5FD),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            // Bright Golden Yellow CTA: ▶ PLAY LUDO
                            Button(
                                onClick = {
                                    activeGame = selectedRandomGame
                                    onSpeakCommentary("चलो ${selectedRandomGame.title} खेलते हैं! देखते हैं आज कौन जीतता है!")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .shadow(12.dp, RoundedCornerShape(16.dp), spotColor = Color(0xFFFACC15))
                                    .testTag("game_zone_play_random_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFACC15),
                                    contentColor = Color(0xFF140B29)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "PLAY ${selectedRandomGame.title.uppercase()}",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = "GAMES",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        letterSpacing = 1.4.sp,
                        color = Color(0xFFC4B5FD)
                    )

                    // 2x2 Vibrant Game Grid (matches Screenshot 8 & 9)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GameZoneCard(
                                game = BuiltInGame.LUDO,
                                isPremiumOrAdmin = isPremiumOrAdmin,
                                onPlayVsZara = {
                                    activeGame = BuiltInGame.LUDO
                                    onSpeakCommentary("लूडो शुरू! चलो पासा फेंको!")
                                },
                                onPlayOnline = {
                                    if (isPremiumOrAdmin) {
                                        activeGame = BuiltInGame.LUDO
                                        Toast.makeText(context, "Pro Quick Match started!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        onOpenFeatureLocked("Online Multiplayer Games")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            GameZoneCard(
                                game = BuiltInGame.CHESS,
                                isPremiumOrAdmin = isPremiumOrAdmin,
                                onPlayVsZara = {
                                    activeGame = BuiltInGame.CHESS
                                    onSpeakCommentary("चेस मैच तैयार है! सोच-समझकर चाल चलना!")
                                },
                                onPlayOnline = {
                                    if (isPremiumOrAdmin) {
                                        activeGame = BuiltInGame.CHESS
                                        Toast.makeText(context, "Pro Chess Challenge started!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        onOpenFeatureLocked("Online Multiplayer Games")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GameZoneCard(
                                game = BuiltInGame.SNAKE_LADDER,
                                isPremiumOrAdmin = isPremiumOrAdmin,
                                onPlayVsZara = {
                                    activeGame = BuiltInGame.SNAKE_LADDER
                                    onSpeakCommentary("साँप सीढ़ी में साँप से बचकर रहना!")
                                },
                                onPlayOnline = {
                                    if (isPremiumOrAdmin) {
                                        activeGame = BuiltInGame.SNAKE_LADDER
                                    } else {
                                        onOpenFeatureLocked("Online Multiplayer Games")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            GameZoneCard(
                                game = BuiltInGame.CARROM,
                                isPremiumOrAdmin = isPremiumOrAdmin,
                                onPlayVsZara = {
                                    activeGame = BuiltInGame.CARROM
                                    onSpeakCommentary("कैरम स्ट्राइकर तैयार है! सही निशाना लगाओ!")
                                },
                                onPlayOnline = {
                                    if (isPremiumOrAdmin) {
                                        activeGame = BuiltInGame.CARROM
                                    } else {
                                        onOpenFeatureLocked("Online Multiplayer Games")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Admin-added Extra Web / HTML5 Games Catalog
                    if (customGames.isNotEmpty()) {
                        Text(
                            text = "EXTRA GAMES (BY ADMIN)",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            letterSpacing = 1.4.sp,
                            color = Color(0xFFFACC15)
                        )
                        customGames.forEach { entry ->
                            AdminCustomGameCard(
                                entry = entry,
                                onPlay = { openExternalWebsite(context, entry.url) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun GameZoneCard(
    game: BuiltInGame,
    isPremiumOrAdmin: Boolean,
    onPlayVsZara: () -> Unit,
    onPlayOnline: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF221345),
        border = BorderStroke(1.2.dp, game.gradientColors.first().copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(game.gradientColors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = game.icon,
                    contentDescription = game.title,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = game.title,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = game.subtitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.sp,
                    color = Color(0xFFC4B5FD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onPlayVsZara,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("play_${game.name.lowercase()}_zara"),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF7C3AED)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Brsti",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    onClick = onPlayOnline,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("play_${game.name.lowercase()}_online"),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF170D33),
                    border = BorderStroke(1.dp, Color(0xFF5B3FA8))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (!isPremiumOrAdmin) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Pro",
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = "Online",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = Color(0xFFE9D5FF)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCustomGameCard(
    entry: CustomGameEntry,
    onPlay: () -> Unit
) {
    Surface(
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF24154A),
        border = BorderStroke(1.dp, Color(0xFFEC4899).copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle.ifBlank { "Play HTML5 Web Game" },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = Color(0xFFC4B5FD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFACC15)
            ) {
                Text(
                    text = "PLAY",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = Color(0xFF140B29),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayableMiniGameOverlay(
    game: BuiltInGame,
    customCharacterPath: String?,
    girlfriendMode: Boolean,
    languageCode: String,
    onSpeakCommentary: (String) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mini-game header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZaraCharacterAvatar(
                    size = 44.dp,
                    isSpeaking = false,
                    isListening = false,
                    isThinking = false,
                    customCharacterPath = customCharacterPath
                )
                Column {
                    Text(
                        text = "${game.title} vs Brsti",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Text(
                        text = if (girlfriendMode) "💖 Brsti Ai Companion Match" else "Live Interactive Match",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFFFACC15)
                    )
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2B1C54))
                    .testTag("close_minigame_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close game", tint = Color.White)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (game) {
                BuiltInGame.LUDO -> LudoRaceMiniGame(girlfriendMode, languageCode, onSpeakCommentary)
                BuiltInGame.SNAKE_LADDER -> SnakeAndLadderMiniGame(girlfriendMode, languageCode, onSpeakCommentary)
                BuiltInGame.CARROM -> CarromStrikerMiniGame(onSpeakCommentary)
                BuiltInGame.CHESS -> ChessTacticsMiniGame(onSpeakCommentary)
            }
        }
    }
}

/**
 * Interactive Ludo Dice Race (0 to 30 Finish Home) vs Zara + Autonomous AI Auto-Play Mode!
 */
@Composable
private fun LudoRaceMiniGame(
    girlfriendMode: Boolean,
    languageCode: String,
    onSpeak: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var playerPos by remember { mutableIntStateOf(0) }
    var zaraPos by remember { mutableIntStateOf(0) }
    var lastDice by remember { mutableIntStateOf(1) }
    var isPlayerTurn by remember { mutableStateOf(true) }
    var autoPlay by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Tumhari baari! Dice roll karo ya Brsti Auto-Play on karo.") }
    var winner by remember { mutableStateOf<String?>(null) }

    fun reset() {
        playerPos = 0
        zaraPos = 0
        lastDice = 1
        isPlayerTurn = true
        winner = null
        statusText = "Naya Ludo match! Dice roll karo."
    }

    fun rollDice() {
        if (!isPlayerTurn || winner != null) return
        val roll = Random.nextInt(1, 7)
        lastDice = roll
        val next = (playerPos + roll).coerceAtMost(30)
        playerPos = next
        if (playerPos >= 30) {
            winner = "Tum Jeet Gaye!"
            statusText = "Wah! Tumne Brsti ko Ludo me hara diya!"
            onSpeak("वाह! तुमने मुझे लूडो में हरा दिया, बहुत बढ़िया खेले!")
            return
        }
        if (playerPos == zaraPos && playerPos > 0) {
            zaraPos = 0
            statusText = "BOOM! Tumne Brsti ki goti kaat di! ($roll aaya)"
            onSpeak("अरे! तुमने मेरी गोटी काट दी! अब देखना मैं बदला लूँगी!")
        } else {
            statusText = "Tumhara $roll aaya (Step $playerPos/30). Ab Brsti chalegi..."
        }
        isPlayerTurn = false
        scope.launch {
            delay(750L)
            val zRoll = Random.nextInt(1, 7)
            lastDice = zRoll
            zaraPos = (zaraPos + zRoll).coerceAtMost(30)
            if (zaraPos >= 30) {
                winner = "Brsti Jeet Gayi!"
                statusText = "Hehe! Brsti ne Ludo jeet liya!"
                onSpeak("हेहे! मैं जीत गई! एक और मैच खेलना है?")
            } else if (zaraPos == playerPos && zaraPos > 0) {
                playerPos = 0
                statusText = "Oops! Brsti ne $zRoll laakar tumhari goti kaat di!"
                onSpeak("हहा! मैंने तुम्हारी गोटी काट दी!")
                isPlayerTurn = true
            } else {
                statusText = "Brsti ka $zRoll aaya (Step $zaraPos/30). Ab tumhari baari!"
                isPlayerTurn = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF231447),
            border = BorderStroke(1.2.dp, Color(0xFFF97316).copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Tum (Cyan): $playerPos / 30", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { playerPos / 30f },
                    modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(8.dp)),
                    color = Color(0xFF38BDF8),
                    trackColor = Color(0xFF140B2B)
                )
                Text("Brsti (Pink): $zaraPos / 30", color = Color(0xFFEC4899), fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { zaraPos / 30f },
                    modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(8.dp)),
                    color = Color(0xFFEC4899),
                    trackColor = Color(0xFF140B2B)
                )
            }
        }

        // Animated Dice Box
        Surface(
            modifier = Modifier.size(96.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFACC15),
            shadowElevation = 12.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(targetState = lastDice, label = "ludo_dice") { value ->
                    Text(
                        text = value.toString(),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 44.sp,
                        color = Color(0xFF140B29)
                    )
                }
            }
        }

        Text(
            text = winner ?: statusText,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = if (winner != null) Color(0xFFFACC15) else Color.White,
            textAlign = TextAlign.Center
        )

        LaunchedEffect(autoPlay, isPlayerTurn, winner) {
            if (autoPlay && isPlayerTurn && winner == null) {
                delay(900L)
                rollDice()
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = ::rollDice,
                enabled = isPlayerTurn && winner == null,
                modifier = Modifier.height(52.dp).testTag("ludo_roll_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899))
            ) {
                Icon(Icons.Rounded.Casino, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Roll Dice", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            }
            Button(
                onClick = {
                    autoPlay = !autoPlay
                    if (autoPlay) {
                        val cheer = when {
                            girlfriendMode && languageCode == "bn" -> "সোনা, আমি অটো-প্লে চালু করলাম! দেখো কে জেতে!"
                            girlfriendMode -> "बेबी, मैंने ऑटो-प्ले चालू कर दिया! अब मज़ा आएगा!"
                            else -> "बृष्टि ऑटो-प्ले चालू! अब तेज़ी से मैच चलेगा!"
                        }
                        onSpeak(cheer)
                    }
                },
                modifier = Modifier.height(52.dp).testTag("ludo_autoplay_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (autoPlay) Color(0xFF10B981) else Color(0xFF7C3AED)
                )
            ) {
                Text(if (autoPlay) "Auto ON" else "Auto Play", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Button(
                onClick = {
                    autoPlay = false
                    reset()
                },
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF332066))
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
            }
        }
    }
}

/**
 * Interactive 30-Tile Snake & Ladder Board vs Zara
 */
@Composable
private fun SnakeAndLadderMiniGame(
    girlfriendMode: Boolean,
    languageCode: String,
    onSpeak: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val ladders = remember { mapOf(3 to 11, 8 to 19, 15 to 26) }
    val snakes = remember { mapOf(14 to 5, 22 to 10, 28 to 17) }
    var playerPos by remember { mutableIntStateOf(1) }
    var zaraPos by remember { mutableIntStateOf(1) }
    var dice by remember { mutableIntStateOf(1) }
    var isPlayerTurn by remember { mutableStateOf(true) }
    var autoPlay by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ladders: 3→11, 8→19, 15→26 | Snakes: 14→5, 22→10, 28→17") }
    var winner by remember { mutableStateOf<String?>(null) }

    fun applyBoardRules(pos: Int, who: String): Pair<Int, String> {
        val ladderTarget = ladders[pos]
        if (ladderTarget != null) return ladderTarget to "$who ko Seedhi mili! ($pos → $ladderTarget)"
        val snakeTarget = snakes[pos]
        if (snakeTarget != null) return snakeTarget to "$who ko Saanp ne kaata! ($pos → $snakeTarget)"
        return pos to ""
    }

    fun roll() {
        if (!isPlayerTurn || winner != null) return
        val r = Random.nextInt(1, 7)
        dice = r
        val rawNext = (playerPos + r).coerceAtMost(30)
        val (finalNext, eventMsg) = applyBoardRules(rawNext, "Tum")
        playerPos = finalNext
        if (playerPos >= 30) {
            winner = "Tum Jeet Gaye!"
            status = "Shabash! Tum 30 pe pahunch gaye!"
            onSpeak("बधाई हो! तुम साँप सीढ़ी में जीत गए!")
            return
        }
        status = eventMsg.ifBlank { "Tumhara $r aaya (Box $playerPos). Brsti ki baari..." }
        isPlayerTurn = false
        scope.launch {
            delay(750L)
            val zr = Random.nextInt(1, 7)
            dice = zr
            val zRaw = (zaraPos + zr).coerceAtMost(30)
            val (zFinal, zEvent) = applyBoardRules(zRaw, "Brsti")
            zaraPos = zFinal
            if (zaraPos >= 30) {
                winner = "Brsti Jeet Gayi!"
                status = "Brsti 30 pe pahunch gayi!"
                onSpeak("मैं साँप सीढ़ी जीत गई!")
            } else {
                status = zEvent.ifBlank { "Brsti ka $zr aaya (Box $zaraPos). Tumhari baari!" }
                isPlayerTurn = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 5x6 Visual Board (30 down to 1)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in 5 downTo 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 1..6) {
                        val tile = (row - 1) * 6 + col
                        val bg = when {
                            tile == 30 -> Color(0xFFFACC15)
                            ladders.containsKey(tile) -> Color(0xFF059669)
                            snakes.containsKey(tile) -> Color(0xFFE11D48)
                            else -> Color(0xFF281852)
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tile.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (tile == 30) Color.Black else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.align(Alignment.TopStart).padding(3.dp)
                            )
                            Row(
                                modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (playerPos == tile) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF38BDF8)))
                                }
                                if (zaraPos == tile) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFEC4899)))
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = winner ?: status,
            fontSize = 13.5.sp,
            color = if (winner != null) Color(0xFFFACC15) else Color(0xFFE9D5FF),
            textAlign = TextAlign.Center
        )

        LaunchedEffect(autoPlay, isPlayerTurn, winner) {
            if (autoPlay && isPlayerTurn && winner == null) {
                delay(850L)
                roll()
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = ::roll,
                enabled = isPlayerTurn && winner == null,
                modifier = Modifier.height(48.dp).testTag("snake_roll_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
            ) {
                Text("Roll (Last: $dice)", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    autoPlay = !autoPlay
                    if (autoPlay && girlfriendMode) {
                        onSpeak(if (languageCode == "bn") "সোনা, অটো-প্লে চালু!" else "बेबी, ऑटो-प्ले शुरू!")
                    }
                },
                modifier = Modifier.height(48.dp).testTag("snake_autoplay_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (autoPlay) Color(0xFFEC4899) else Color(0xFF7C3AED)
                )
            ) {
                Text(if (autoPlay) "Auto ON" else "Auto", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    autoPlay = false
                    playerPos = 1
                    zaraPos = 1
                    winner = null
                    isPlayerTurn = true
                    status = "Naya match shuru!"
                },
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF332066))
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
            }
        }
    }
}

/**
 * Interactive Carrom Striker Timing & Target Challenge vs Zara
 * Both You AND Zara take explicit animated turns with moving striker & Hindi voice commentary!
 */
@Composable
private fun CarromStrikerMiniGame(onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var playerScore by remember { mutableIntStateOf(0) }
    var zaraScore by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(1) }
    var isPlayerTurn by remember { mutableStateOf(true) }
    var zaraAimTarget by remember { mutableStateOf(0.5f) }
    var feedback by remember { mutableStateOf("Your Turn! Green/Pink zone me STRIKE dabao — Queen +50!") }

    val infinite = rememberInfiniteTransition(label = "carrom_meter")
    val playerSlider by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "striker_pos"
    )
    val zaraSlider by animateFloatAsState(
        targetValue = zaraAimTarget,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "zara_striker_glide"
    )

    fun strike() {
        if (!isPlayerTurn || round > 5) return
        val distFromCenter = abs(playerSlider - 0.5f)
        val pts = when {
            distFromCenter < 0.08f -> {
                onSpeak("कमाल का शॉट! सीधे क्वीन पॉकेट में गई!")
                50
            }
            distFromCenter < 0.22f -> 20
            else -> 0
        }
        playerScore += pts
        isPlayerTurn = false
        feedback = when (pts) {
            50 -> "QUEEN POCKETED! +50 pts • अब बृष्टि की बारी..."
            20 -> "White coin pocketed! +20 pts • अब बृष्टि की बारी..."
            else -> "Miss! 0 pts • अब बृष्टि निशाना लगा रही है..."
        }

        // Zara actively takes her own animated striker turn!
        scope.launch {
            zaraAimTarget = 0.16f
            delay(350L)
            zaraAimTarget = 0.84f
            delay(420L)
            val zaraTarget = listOf(0.50f, 0.44f, 0.57f, 0.36f, 0.22f).random()
            zaraAimTarget = zaraTarget
            delay(560L)

            val zDist = abs(zaraTarget - 0.5f)
            val zPts = when {
                zDist < 0.08f -> 50
                zDist < 0.22f -> 20
                else -> 10
            }
            zaraScore += zPts
            if (zPts == 50) {
                onSpeak("हाहा! मेरी क्वीन पॉकेट में चली गई! प्लस पचास पॉइंट्स!")
            } else if (zPts >= 20) {
                onSpeak("मेरा स्ट्राइक लगा! बीस पॉइंट्स मिले!")
            }

            round += 1
            if (round > 5) {
                feedback = if (playerScore >= zaraScore) {
                    "MATCH OVER — Tum Jeet Gaye! ($playerScore vs $zaraScore)"
                } else {
                    "MATCH OVER — Brsti Jeet Gayi! ($zaraScore vs $playerScore)"
                }
                delay(350L)
                if (playerScore >= zaraScore) {
                    onSpeak("तुम कैरम चैंपियन बन गए! स्कोर $playerScore!")
                } else {
                    onSpeak("कैरम में मैं जीत गई! फिर से खेलोगे?")
                }
            } else {
                isPlayerTurn = true
                feedback = "Brsti ne +$zPts score kiya! Ab Tumhari Baari (Round $round/5)!"
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Turn Pill
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isPlayerTurn) Color(0xFF0EA5E9).copy(alpha = 0.25f) else Color(0xFFEC4899).copy(alpha = 0.28f),
            border = BorderStroke(1.2.dp, if (isPlayerTurn) Color(0xFF38BDF8) else Color(0xFFEC4899))
        ) {
            Text(
                text = when {
                    round > 5 -> "Match Finished!"
                    isPlayerTurn -> "YOUR TURN • Strike Now"
                    else -> "BRSTI'S TURN • Aiming Striker..."
                },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF2B1B4E),
            border = BorderStroke(2.dp, Color(0xFFF59E0B))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TUM", fontSize = 12.sp, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                    Text("$playerScore", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ROUND", fontSize = 12.sp, color = Color(0xFFFACC15), fontWeight = FontWeight.Bold)
                    Text("${round.coerceAtMost(5)}/5", fontSize = 24.sp, color = Color(0xFFFACC15), fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("BRSTI", fontSize = 12.sp, color = Color(0xFFEC4899), fontWeight = FontWeight.Bold)
                    Text("$zaraScore", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Carrom board sweet-spot visual gauge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1A1033))
                .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(20.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = size.width / 2f
                drawRect(
                    color = Color(0xFF10B981).copy(alpha = 0.35f),
                    topLeft = Offset(center - size.width * 0.22f, 0f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.44f, size.height)
                )
                drawRect(
                    color = Color(0xFFEC4899).copy(alpha = 0.8f),
                    topLeft = Offset(center - size.width * 0.08f, 0f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.16f, size.height)
                )
                val activePos = if (isPlayerTurn) playerSlider else zaraSlider
                drawCircle(
                    color = if (isPlayerTurn) Color(0xFFFACC15) else Color(0xFFEC4899),
                    radius = 20.dp.toPx(),
                    center = Offset(size.width * activePos, size.height / 2f)
                )
            }
        }

        Text(
            text = feedback,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = ::strike,
                enabled = isPlayerTurn && round <= 5,
                modifier = Modifier.height(52.dp).testTag("carrom_strike_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color.Black)
            ) {
                Text(if (isPlayerTurn) "STRIKE!" else "Brsti Playing...", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
            Button(
                onClick = {
                    playerScore = 0
                    zaraScore = 0
                    round = 1
                    isPlayerTurn = true
                    feedback = "Naya Carrom match! Green/Pink zone me strike karo!"
                },
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF332066))
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
            }
        }
    }
}

/**
 * Interactive 3x3 Royal Chess Crown Strategy Match vs Zara
 * Features scoreboard (Tum vs Zara), active turn banner, animated Zara highlight, and Hindi commentary!
 */
@Composable
private fun ChessTacticsMiniGame(onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val board = remember { mutableStateListOf("", "", "", "", "", "", "", "", "") }
    var isPlayerTurn by remember { mutableStateOf(true) }
    var playerWins by remember { mutableIntStateOf(0) }
    var zaraWins by remember { mutableIntStateOf(0) }
    var lastZaraMoveIdx by remember { mutableIntStateOf(-1) }
    var resultText by remember { mutableStateOf("Apna ♔ King line me lagao aur Brsti ki ♛ Queen ko roko!") }
    var gameOver by remember { mutableStateOf(false) }

    fun checkWinner(): String? {
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (line in lines) {
            val a = board[line[0]]
            if (a.isNotEmpty() && a == board[line[1]] && a == board[line[2]]) return a
        }
        return if (board.all { it.isNotEmpty() }) "DRAW" else null
    }

    fun tapCell(idx: Int) {
        if (!isPlayerTurn || gameOver || board[idx].isNotEmpty()) return
        board[idx] = "♔"
        val w1 = checkWinner()
        if (w1 != null) {
            gameOver = true
            if (w1 == "♔") {
                playerWins += 1
                resultText = "CHECKMATE! Tum jeet gaye!"
                onSpeak("चेकमेट! तुम तो शतरंज के मास्टर हो!")
            } else {
                resultText = "Match Draw!"
                onSpeak("मैच ड्रॉ हो गया! बड़ा शानदार खेला!")
            }
            return
        }
        isPlayerTurn = false
        resultText = "Brsti apni ♛ Queen move soch rahi hai..."
        scope.launch {
            delay(650L)
            val emptyCells = board.indices.filter { board[it].isEmpty() }
            val pick = emptyCells.firstOrNull { candidate ->
                board[candidate] = "♛"
                val wins = checkWinner() == "♛"
                board[candidate] = ""
                wins
            } ?: emptyCells.firstOrNull { candidate ->
                board[candidate] = "♔"
                val blocks = checkWinner() == "♔"
                board[candidate] = ""
                blocks
            } ?: if (4 in emptyCells) 4 else emptyCells.randomOrNull()

            if (pick != null) {
                board[pick] = "♛"
                lastZaraMoveIdx = pick
            }
            val w2 = checkWinner()
            if (w2 != null) {
                gameOver = true
                if (w2 == "♛") {
                    zaraWins += 1
                    resultText = "Brsti ka Checkmate! Phir try karo!"
                    onSpeak("चेकमेट! इस बार मैं जीत गई!")
                } else {
                    resultText = "Match Draw!"
                    onSpeak("बराबरी का मुकाबला! चलो फिर खेलें!")
                }
            } else {
                isPlayerTurn = true
                resultText = "Brsti ne chaal chal di! Ab Tumhari baari (♔)."
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Scoreboard + Active Turn Indicator
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF2B1B4E),
            border = BorderStroke(1.2.dp, if (isPlayerTurn) Color(0xFF38BDF8) else Color(0xFFF472B6))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("♔ Tum: $playerWins", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    text = when {
                        gameOver -> "Match Over"
                        isPlayerTurn -> "Your Turn ♔"
                        else -> "Brsti Thinking ♛..."
                    },
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
                Text("♛ Brsti: $zaraWins", color = Color(0xFFF472B6), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val darkSquare = (r + c) % 2 == 0
                        val isZaraLastMove = idx == lastZaraMoveIdx && board[idx] == "♛"
                        Surface(
                            onClick = { tapCell(idx) },
                            modifier = Modifier
                                .size(86.dp)
                                .testTag("chess_cell_$idx"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (isZaraLastMove) Color(0xFF6B21A8) else if (darkSquare) Color(0xFF311E63) else Color(0xFF472C8A),
                            border = BorderStroke(
                                width = if (isZaraLastMove) 2.2.dp else 1.2.dp,
                                color = if (isZaraLastMove) Color(0xFFF472B6) else Color(0xFFA855F7).copy(alpha = 0.5f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = board[idx],
                                    fontSize = 38.sp,
                                    color = if (board[idx] == "♔") Color(0xFF38BDF8) else Color(0xFFF472B6)
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = resultText,
            color = if (gameOver) Color(0xFFFACC15) else Color.White,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Button(
            onClick = {
                for (i in 0..8) board[i] = ""
                gameOver = false
                isPlayerTurn = true
                lastZaraMoveIdx = -1
                resultText = "Naya Chess match! Tumhari baari."
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Naya Match")
        }
    }
}
