package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalPlay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.draw.scale
import com.example.data.model.GameSave
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.CheatsDialog
import com.example.ui.components.DpadControls
import com.example.ui.components.GameCanvas
import com.example.ui.components.UpgradesDialog
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.ItemType
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(darkTheme = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFFDF8F7) // Bold Typography Light Cream Background
                ) {
                    MainGameApp()
                }
            }
        }
    }
}

enum class Screen {
    SPLASH, GAMEPLAY
}

@Composable
fun MainGameApp() {
    var currentScreen by remember { mutableStateOf(Screen.SPLASH) }
    val viewModel: GameViewModel = viewModel()
    val gameSave by viewModel.gameSave.collectAsState()

    var showUpgrades by remember { mutableStateOf(false) }
    var showCheats by remember { mutableStateOf(false) }

    when (currentScreen) {
        Screen.SPLASH -> {
            GameSplashScreen(
                gameSave = gameSave,
                onStartGame = { currentScreen = Screen.GAMEPLAY }
            )
        }
        Screen.GAMEPLAY -> {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                val maxW = maxWidth
                val maxH = maxHeight

                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. Top bar stats
                    TopGameStatsBar(
                        viewModel = viewModel,
                        gameSave = gameSave,
                        onOpenCheats = { showCheats = true },
                        onOpenUpgrades = { showUpgrades = true }
                    )

                    // 2. Playable canvas sandbox (Scales to fill remaining screen height)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    // Smooth drag/swipe navigation directly on canvas!
                                    viewModel.movePlayer(dragAmount.x * 0.045f, dragAmount.y * 0.045f)
                                }
                            }
                    ) {
                        GameCanvas(
                            viewModel = viewModel,
                            gameSave = gameSave,
                            modifier = Modifier.fillMaxSize()
                        )

                        // mathematically precise scale mapping overlays for floating texts
                        viewModel.floatingTexts.forEach { text ->
                            val drawX = maxW * (text.x / 1000f)
                            val drawY = (maxH - 180.dp) * (text.y / 1000f) // adjusted for bars
                            
                            Box(
                                modifier = Modifier
                                    .offset(x = drawX, y = drawY)
                                    .align(Alignment.TopStart)
                            ) {
                                Text(
                                    text = text.text,
                                    color = Color(android.graphics.Color.parseColor(text.colorHex)),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .shadow(3.dp, CircleShape)
                                        .background(Color(0xE012121A), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Drag guidance hint label overlaying bottom right of canvas
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .background(Color(0xB31B1B22), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0x3FFFFFFF), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "💡 Керуйте джойстиком або слайдьте по екрану!",
                                color = Color.LightGray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // 3. Footer containing virtual Dpad & helpful quick-action cheat keys
                    BottomGameControls(viewModel = viewModel, gameSave = gameSave)
                }

                // Upgrades store dialog
                if (showUpgrades) {
                    UpgradesDialog(
                        viewModel = viewModel,
                        gameSave = gameSave,
                        onDismissRequest = { showUpgrades = false }
                    )
                }

                // Cheats "All privileges" panel
                if (showCheats) {
                    CheatsDialog(
                        viewModel = viewModel,
                        gameSave = gameSave,
                        onDismissRequest = { showCheats = false }
                    )
                }
            }
        }
    }
}

@Composable
fun GameSplashScreen(
    gameSave: GameSave,
    onStartGame: () -> Unit
) {
    // Elegant pulsing animation for the "Start" action button
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF8F7))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Welcome and logo header in Bold Typography style
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Initial Letter circle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0xFF8F4C38), CircleShape)
                ) {
                    Text(
                        text = "М",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }

                // Subtitle + Title
                Column {
                    Text(
                        text = "КЕРУВАННЯ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF231917).copy(alpha = 0.6f),
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = "МІЙ МАРКЕТ",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF231917),
                        letterSpacing = (-0.5).sp
                    )
                }
            }

            // Crown Premium Gold badge box
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color(0xFFFFD9D3), RoundedCornerShape(16.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = "Crown Premium",
                    tint = Color(0xFF3E0A01),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Stunning generated main-menu splash image display card with rounded-[32px]
        Card(
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 20.dp)
                .shadow(6.dp, RoundedCornerShape(32.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFEBE0DF))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_market_splash_1783178430277),
                    contentDescription = "Market Main Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Warm-toned vignette gradient overlay at bottom matching the theme palette
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xCC231917))
                            )
                        )
                )

                // Sandbox summary on the card
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(24.dp)
                ) {
                    Text(
                        text = "Створіть супермаркет мрії!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Вирощуйте помідори, наймайте працьовитих помічників, обслуговуйте купу покупців або просто розблокуйте Всемогутність та грайте без лімітів!",
                        fontSize = 12.sp,
                        color = Color(0xFFFDF8F7).copy(alpha = 0.85f),
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Action controls matching the bold typography design button
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onStartGame,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF8F4C38) // Theme solid red-brown accent
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .scale(pulseScale)
                    .testTag("start_game_btn")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ВІДКРИТИ МАРКЕТ 🎮",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Повністю автономна гра. Прогрес зберігається автоматично.",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF231917).copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
fun TopGameStatsBar(
    viewModel: GameViewModel,
    gameSave: GameSave,
    onOpenCheats: () -> Unit,
    onOpenUpgrades: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDF8F7)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)),
        border = BorderStroke(1.dp, Color(0xFFEBE0DF))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row (Avatar, Title, and Action buttons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0xFF8F4C38), CircleShape)
                    ) {
                        Text(
                            text = "М",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = "КЕРУВАННЯ 📈",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF231917).copy(alpha = 0.6f),
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "МІЙ МАРКЕТ",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF231917),
                            letterSpacing = (-0.5).sp
                        )
                    }
                }

                // Upgrades & Cheats Controls
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Upgrades Store Button
                    IconButton(
                        onClick = onOpenUpgrades,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xFF8F4C38)),
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("open_upgrades_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Upgrades Store",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Cheats "Privileges" Crown Button
                    IconButton(
                        onClick = onOpenCheats,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xFFFFD9D3)),
                        modifier = Modifier
                            .size(42.dp)
                            .border(1.5.dp, Color(0xFF3E0A01), RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("open_cheats_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = "Cheats Menu",
                            tint = Color(0xFF3E0A01),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Beautiful Coral Balance Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFD9D3)),
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.5.dp, Color(0xFF3E0A01))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "ПОТОЧНИЙ БАЛАНС 💳",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF3E0A01).copy(alpha = 0.7f),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (gameSave.cheatInfiniteCash) "INFINITE" else "$${gameSave.money}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF3E0A01),
                        letterSpacing = (-1).sp
                    )
                }
            }

            // Bag Capacity / Backpack Load Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFEBE0DF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Shopping Bag icon in a nice light purple/lavender circle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0xFFE8DEF8), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = "Backpack Load",
                            tint = Color(0xFF21005D),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Progress info and linear progress bar
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ВАНТАЖ РЮКЗАКА",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF231917).copy(alpha = 0.6f)
                            )
                            Text(
                                text = "${viewModel.playerInventory.size}/${viewModel.getPlayerCapacity(gameSave)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (viewModel.playerInventory.size >= viewModel.getPlayerCapacity(gameSave)) Color(0xFF8F4C38) else Color(0xFF231917)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = {
                                val cap = viewModel.getPlayerCapacity(gameSave).toFloat()
                                if (cap > 0) (viewModel.playerInventory.size / cap).coerceIn(0f, 1f) else 0f
                            },
                            color = if (viewModel.playerInventory.size >= viewModel.getPlayerCapacity(gameSave)) Color(0xFF8F4C38) else Color(0xFF8F4C38),
                            trackColor = Color(0xFFEBE0DF),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BottomGameControls(
    viewModel: GameViewModel,
    gameSave: GameSave
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFDF8F7))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left - Dpad tactile joystick
        DpadControls(viewModel = viewModel)

        // Right - Quick View or Cheat Shortcut summaries
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .weight(1f)
                .height(135.dp)
                .padding(start = 16.dp),
            border = BorderStroke(1.dp, Color(0xFFEBE0DF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "📊 СТАТИСТИКА РИНКУ",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF231917).copy(alpha = 0.6f),
                    letterSpacing = 1.sp
                )

                // Quick counts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Помічники:", fontSize = 9.sp, color = Color(0xFF231917).copy(alpha = 0.6f))
                        Text("${gameSave.stockersCount}/3", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF8F4C38))
                    }
                    Column {
                        Text("Швидкість:", fontSize = 9.sp, color = Color(0xFF231917).copy(alpha = 0.6f))
                        Text("${gameSave.playerSpeedLevel} Lvl", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF231917))
                    }
                    Column {
                        Text("Покупці:", fontSize = 9.sp, color = Color(0xFF231917).copy(alpha = 0.6f))
                        Text("${viewModel.customers.size} осіб", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF231917))
                    }
                }

                HorizontalDivider(color = Color(0xFFEBE0DF), thickness = 1.dp)

                // Active privileges label
                val privilegesCount = listOf(
                    gameSave.cheatInfiniteCash,
                    gameSave.cheatGodSpeed,
                    gameSave.cheatInfiniteCapacity,
                    gameSave.cheatInstantProduction,
                    gameSave.cheatAutoCheckout
                ).count { it }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = "Active privileges",
                            tint = Color(0xFF8F4C38),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Привілеїв:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF231917).copy(alpha = 0.6f))
                    }
                    Text(
                        text = "$privilegesCount / 5",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = if (privilegesCount > 0) Color(0xFF8F4C38) else Color(0xFF231917).copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
