package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.GameSave
import com.example.ui.viewmodel.GameViewModel

@Composable
fun CheatsDialog(
    viewModel: GameViewModel,
    gameSave: GameSave,
    onDismissRequest: () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1B22)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // Crown Gold Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = "Privileges",
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Панель Привілеїв",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD700)
                        )
                    }
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("dismiss_cheats_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = "Активуйте божественні права та привілеї для полегшення гри!",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    lineHeight = 15.sp
                )

                Spacer(modifier = Modifier.height(14.dp))
                Divider(color = Color(0xFF2A2A35))
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Infinite Cash Toggle
                    item {
                        CheatToggleItem(
                            title = "Нескінченні Гроші 💰",
                            description = "Встановити баланс грошей на $999,999",
                            checked = gameSave.cheatInfiniteCash,
                            onCheckedChange = { viewModel.togglePrivilege("infinite_cash") }
                        )
                    }

                    // 2. God Speed Toggle
                    item {
                        CheatToggleItem(
                            title = "Божественна Швидкість ⚡",
                            description = "Менеджер та помічники бігають у 3 рази швидше",
                            checked = gameSave.cheatGodSpeed,
                            onCheckedChange = { viewModel.togglePrivilege("god_speed") }
                        )
                    }

                    // 3. Infinite Carrying Capacity
                    item {
                        CheatToggleItem(
                            title = "Нескінченний Рюкзак 📦",
                            description = "Збільшує місткість рюкзака гравця до 99 коробок",
                            checked = gameSave.cheatInfiniteCapacity,
                            onCheckedChange = { viewModel.togglePrivilege("infinite_bag") }
                        )
                    }

                    // 4. Instant Crop Spawn
                    item {
                        CheatToggleItem(
                            title = "Миттєвий Врожай 🌱",
                            description = "Всі товари на фермі ростуть моментально",
                            checked = gameSave.cheatInstantProduction,
                            onCheckedChange = { viewModel.togglePrivilege("instant_production") }
                        )
                    }

                    // 5. Auto Checkout / Cashier
                    item {
                        CheatToggleItem(
                            title = "Авто-Каса 🤖",
                            description = "Покупці розраховуються миттєво і гроші летять прямо у гаманець",
                            checked = gameSave.cheatAutoCheckout,
                            onCheckedChange = { viewModel.togglePrivilege("auto_checkout") }
                        )
                    }

                    // Separator
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Divider(color = Color(0xFF2A2A35))
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // 6. Nuclear Action: Unlock All
                    item {
                        Button(
                            onClick = {
                                viewModel.togglePrivilege("unlock_all")
                                viewModel.showFloatingText("Все розблоковано!", viewModel.playerX, viewModel.playerY - 30f, "#00E5FF")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD700)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("unlock_all_cheat_btn")
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = "Unlock All", tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Розблокувати ВСЕ відразу!", fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }

                    // 7. Danger Action: Reset Game
                    item {
                        OutlinedButton(
                            onClick = { viewModel.resetGame() },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFF44336)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("reset_game_cheat_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Game")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Скинути ігровий прогрес", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CheatToggleItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF262630), RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (checked) Color(0xFFFFD700) else Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                fontSize = 11.sp,
                color = Color.LightGray,
                lineHeight = 14.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color(0xFFFFD700),
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = Color(0xFF32323F)
            ),
            modifier = Modifier.testTag("switch_${title.replace(" ", "_")}")
        )
    }
}
