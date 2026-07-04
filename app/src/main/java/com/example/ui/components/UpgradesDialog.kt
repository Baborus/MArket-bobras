package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.GameSave
import com.example.ui.viewmodel.GameViewModel

@Composable
fun UpgradesDialog(
    viewModel: GameViewModel,
    gameSave: GameSave,
    onDismissRequest: () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFDF8F7)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .wrapContentHeight(),
            border = BorderStroke(1.5.dp, Color(0xFF231917))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header in Bold Typography style
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🛠️ МАГАЗИН ПОКРАЩЕНЬ",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF231917),
                        letterSpacing = (-0.5).sp
                    )
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("dismiss_upgrades_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF231917))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                HorizontalDivider(color = Color(0xFFEBE0DF), thickness = 1.dp)

                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable Upgrades list
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        UpgradeItem(
                            title = "Швидкість Менеджера",
                            description = "Покращити швидкість пересування гравця",
                            level = "Lvl ${gameSave.playerSpeedLevel}",
                            cost = viewModel.getUpgradeCost("player_speed", gameSave),
                            icon = Icons.Default.DirectionsRun,
                            color = Color(0xFF8F4C38),
                            money = gameSave.money,
                            isCheatActive = gameSave.cheatInfiniteCash,
                            onUpgrade = { viewModel.buyUpgrade("player_speed") }
                        )
                    }

                    item {
                        UpgradeItem(
                            title = "Місткість Рюкзака",
                            description = "Можливість нести більше коробок з товарами",
                            level = "Lvl ${gameSave.bagCapacityLevel}",
                            cost = viewModel.getUpgradeCost("bag_capacity", gameSave),
                            icon = Icons.Default.ShoppingBag,
                            color = Color(0xFF2196F3),
                            money = gameSave.money,
                            isCheatActive = gameSave.cheatInfiniteCash,
                            onUpgrade = { viewModel.buyUpgrade("bag_capacity") }
                        )
                    }

                    item {
                        UpgradeItem(
                            title = "Найняти Помічника",
                            description = "Автоматичний вантажник, що заповнює полиці",
                            level = "${gameSave.stockersCount}/3",
                            cost = viewModel.getUpgradeCost("hire_stocker", gameSave),
                            icon = Icons.Default.Badge,
                            color = Color(0xFF4CAF50),
                            money = gameSave.money,
                            isCheatActive = gameSave.cheatInfiniteCash,
                            onUpgrade = { viewModel.buyUpgrade("hire_stocker") }
                        )
                    }

                    item {
                        UpgradeItem(
                            title = "Швидкість Помічників",
                            description = "Покращити працездатність та швидкість вантажників",
                            level = "Lvl ${gameSave.stockerSpeedLevel}",
                            cost = viewModel.getUpgradeCost("stocker_speed", gameSave),
                            icon = Icons.Default.Speed,
                            color = Color(0xFF9C27B0),
                            money = gameSave.money,
                            isCheatActive = gameSave.cheatInfiniteCash,
                            onUpgrade = { viewModel.buyUpgrade("stocker_speed") }
                        )
                    }

                    // Shell unlocks
                    if (!gameSave.unlockedEggShelf) {
                        item {
                            UpgradeItem(
                                title = "Розблокувати Яйця 🥚",
                                description = "Купити курятник та полицю для свіжих яєць",
                                level = "Locked",
                                cost = viewModel.getUpgradeCost("unlock_eggs", gameSave),
                                icon = Icons.Default.Agriculture,
                                color = Color(0xFF8F4C38),
                                money = gameSave.money,
                                isCheatActive = gameSave.cheatInfiniteCash,
                                onUpgrade = { viewModel.buyUpgrade("unlock_eggs") }
                            )
                        }
                    }

                    if (gameSave.unlockedEggShelf && !gameSave.unlockedMilkShelf) {
                        item {
                            UpgradeItem(
                                title = "Розблокувати Молоко 🥛",
                                description = "Купити ферму корів та полицю для молока",
                                level = "Locked",
                                cost = viewModel.getUpgradeCost("unlock_milk", gameSave),
                                icon = Icons.Default.LocalDrink,
                                color = Color(0xFF40C4FF),
                                money = gameSave.money,
                                isCheatActive = gameSave.cheatInfiniteCash,
                                onUpgrade = { viewModel.buyUpgrade("unlock_milk") }
                            )
                        }
                    }

                    if (gameSave.unlockedMilkShelf && !gameSave.unlockedBreadShelf) {
                        item {
                            UpgradeItem(
                                title = "Розблокувати Хліб 🍞",
                                description = "Купити хлібопіч та полицю для запашного хліба",
                                level = "Locked",
                                cost = viewModel.getUpgradeCost("unlock_bread", gameSave),
                                icon = Icons.Default.BakeryDining,
                                color = Color(0xFFFFB74D),
                                money = gameSave.money,
                                isCheatActive = gameSave.cheatInfiniteCash,
                                onUpgrade = { viewModel.buyUpgrade("unlock_bread") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpgradeItem(
    title: String,
    description: String,
    level: String,
    cost: Int,
    icon: ImageVector,
    color: Color,
    money: Int,
    isCheatActive: Boolean,
    onUpgrade: () -> Unit
) {
    val canAfford = isCheatActive || money >= cost

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Color(0xFFEBE0DF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle Icon in lavender or thematic background
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color(0xFFE8DEF8), RoundedCornerShape(12.dp))
            ) {
                Icon(icon, contentDescription = title, tint = Color(0xFF21005D), modifier = Modifier.size(22.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Text info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF231917)
                    )
                    Text(
                        text = level,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF3E0A01),
                        modifier = Modifier
                            .background(Color(0xFFFFD9D3), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = Color(0xFF231917).copy(alpha = 0.6f),
                    lineHeight = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Buy button in Bold Typography style
            Button(
                onClick = onUpgrade,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) Color(0xFF8F4C38) else Color(0xFFEBE0DF)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(38.dp)
                    .testTag("buy_upgrade_${title.replace(" ", "_")}")
            ) {
                Text(
                    text = if (isCheatActive) "БЕЗКОШТ." else "$$cost",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = if (canAfford) Color.White else Color(0xFF231917).copy(alpha = 0.5f)
                )
            }
        }
    }
}
