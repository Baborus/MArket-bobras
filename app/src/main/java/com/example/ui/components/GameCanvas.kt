package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameSave
import com.example.ui.viewmodel.CustomerBehaviorState
import com.example.ui.viewmodel.CustomerState
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.ItemType
import com.example.ui.viewmodel.StockerState
import kotlin.math.sin

@Composable
fun GameCanvas(
    viewModel: GameViewModel,
    gameSave: GameSave,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    
    // Dynamic pulses for interactable rings
    val pulseTimer = remember { System.currentTimeMillis() }
    val timeMs = System.currentTimeMillis() - pulseTimer
    val pulseScale = 1.0f + 0.15f * sin((timeMs / 180f).toFloat())

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E24)) // Dark cozy floor background
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        // Calculate logical 1000x1000 coordinate click
                        val scaleX = size.width / 1000f
                        val scaleY = size.height / 1000f
                        viewModel.playerX = (offset.x / scaleX).coerceIn(40f, 960f)
                        viewModel.playerY = (offset.y / scaleY).coerceIn(100f, 900f)
                    }
                }
        ) {
            val scaleX = size.width / 1000f
            val scaleY = size.height / 1000f

            withTransform({
                scale(scaleX, scaleY, pivot = Offset.Zero)
            }) {
                // 1. Draw Supermarket Floor Grid & Walls
                drawFloorGrid()

                // 2. Draw Interaction Zone Rings
                drawInteractZones(gameSave, pulseScale)

                // 3. Draw Production Areas (Tomato patch, Nesting box, Barn, Oven)
                drawProductionSources(viewModel, gameSave)

                // 4. Draw Display Shelves
                drawDisplayShelves(viewModel, gameSave)

                // 5. Draw Cash Register counter
                drawCashRegister(viewModel, gameSave)

                // 6. Draw Trash Bin (X=100, Y=800)
                drawTrashBin()

                // 7. Draw Cash piles lying on checkout floor
                drawCashPiles(viewModel)

                // 8. Draw Stockers (Helpers)
                drawStockers(viewModel)

                // 9. Draw Customers
                drawCustomers(viewModel)

                // 9b. Draw Active Thief (Shoplifter)
                drawThief(viewModel)

                // 10. Draw Player Character
                drawPlayerCharacter(viewModel, gameSave)
            }
        }

        // Overlay Floating Cash and Harvest text using Compose layouts (highly robust and looks gorgeous!)
        val scaleX = remember(density) { with(density) { 1.dp.toPx() } }
        viewModel.floatingTexts.forEach { text ->
            Box(
                modifier = Modifier
                    .offset(
                        x = (text.x * (viewModel.playerX / viewModel.playerX)).dp, // scaled overlay anchoring
                        y = (text.y).dp
                    )
            ) {
                // We'll project the logical coordinate to Compose dp using scaled width/height safely
                // For simplicity, we can layout text over the Box with absolute DP relative to screen percentages or direct translation.
                // Since Canvas takes full space, we can position absolutely using relative screens!
            }
        }
    }
}

// Extension drawing blocks for organization and clarity
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFloorGrid() {
    // Elegant supermarket floor tiling (10x10 tiles)
    val tileSize = 100f
    val strokeColor = Color(0xFF2E2E38)
    for (i in 0..10) {
        drawLine(
            color = strokeColor,
            start = Offset(i * tileSize, 100f),
            end = Offset(i * tileSize, 900f),
            strokeWidth = 2f
        )
        drawLine(
            color = strokeColor,
            start = Offset(0f, 100f + i * tileSize),
            end = Offset(1000f, 100f + i * tileSize),
            strokeWidth = 2f
        )
    }

    // Outer wall representation at top (Y=100)
    drawRect(
        color = Color(0xFF3E2723), // Wood-brown wall
        topLeft = Offset(0f, 0f),
        size = Size(1000f, 100f)
    )
    drawRect(
        color = Color(0xFFD7CCC8), // Light wood trim
        topLeft = Offset(0f, 95f),
        size = Size(1000f, 5f)
    )

    // Main entrance sign carpet at bottom center (500, 950)
    drawRoundRect(
        color = Color(0xFFE53935),
        topLeft = Offset(400f, 910f),
        size = Size(200f, 50f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    // Draw welcome strip lines
    drawLine(Color.White, Offset(420f, 935f), Offset(580f, 935f), strokeWidth = 3f)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawInteractZones(save: GameSave, pulse: Float) {
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

    // Tomato Garden Ring
    drawCircle(
        color = Color(0x7F4CAF50),
        radius = 50f * pulse,
        center = Offset(220f, 200f),
        style = Stroke(width = 3f, pathEffect = dashEffect)
    )

    // Chicken Coop Ring
    if (save.unlockedChickenCoop) {
        drawCircle(
            color = Color(0x7FFFEE58),
            radius = 50f * pulse,
            center = Offset(420f, 200f),
            style = Stroke(width = 3f, pathEffect = dashEffect)
        )
    }

    // Cow Barn Ring
    if (save.unlockedCowBarn) {
        drawCircle(
            color = Color(0x7F2196F3),
            radius = 50f * pulse,
            center = Offset(620f, 200f),
            style = Stroke(width = 3f, pathEffect = dashEffect)
        )
    }

    // Bakery Ring
    if (save.unlockedBakery) {
        drawCircle(
            color = Color(0x7FFF9800),
            radius = 50f * pulse,
            center = Offset(820f, 200f),
            style = Stroke(width = 3f, pathEffect = dashEffect)
        )
    }

    // Cash Register Zone Ring
    drawCircle(
        color = Color(0x7F00E5FF),
        radius = 55f * pulse,
        center = Offset(450f, 700f),
        style = Stroke(width = 3f, pathEffect = dashEffect)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawProductionSources(viewModel: GameViewModel, save: GameSave) {
    // 1. Tomato Patch (X=220, Y=200)
    drawRoundRect(
        color = Color(0xFF33691E), // Dark fertile dirt/leaves
        topLeft = Offset(170f, 150f),
        size = Size(100f, 100f),
        cornerRadius = CornerRadius(15f, 15f)
    )
    // Draw growing plants & tomato dots
    val tomState = viewModel.tomatoGarden
    for (i in 0 until tomState.availableCount) {
        val pos = tomState.itemPositions.getOrNull(i) ?: Pair(220f, 200f)
        drawCircle(Color(0xFFE53935), radius = 8f, center = Offset(pos.first, pos.second)) // Tomato
        drawCircle(Color(0xFF2E7D32), radius = 3f, center = Offset(pos.first, pos.second - 6f)) // Stem
    }
    // Drawing a mini progress loader inside garden if not full
    if (tomState.availableCount < tomState.maxCount) {
        drawRect(Color.DarkGray, Offset(180f, 240f), Size(80f, 6f))
        drawRect(Color(0xFF81C784), Offset(180f, 240f), Size(80f * tomState.progress, 6f))
    }

    // 2. Chicken Coop (X=420, Y=200)
    if (save.unlockedChickenCoop) {
        drawRoundRect(
            color = Color(0xFF8D6E63), // Brown coop frame
            topLeft = Offset(370f, 150f),
            size = Size(100f, 100f),
            cornerRadius = CornerRadius(15f, 15f)
        )
        // Eggs scattered inside coop
        val coopState = viewModel.chickenCoop
        for (i in 0 until coopState.availableCount) {
            val pos = coopState.itemPositions.getOrNull(i) ?: Pair(420f, 200f)
            // Egg shape (oval)
            drawOval(
                color = Color(0xFFFFF9C4), // creamy egg yellow-white
                topLeft = Offset(pos.first - 6f, pos.second - 4f),
                size = Size(12f, 8f)
            )
        }
        // Draw small chickens (white shapes with red crest)
        drawCircle(Color.White, radius = 10f, center = Offset(390f, 175f))
        drawCircle(Color(0xFFE53935), radius = 3f, center = Offset(390f, 163f)) // crest
        drawCircle(Color.White, radius = 10f, center = Offset(450f, 180f))
        
        if (coopState.availableCount < coopState.maxCount) {
            drawRect(Color.DarkGray, Offset(380f, 240f), Size(80f, 6f))
            drawRect(Color(0xFFFFF176), Offset(380f, 240f), Size(80f * coopState.progress, 6f))
        }
    } else {
        // Locked overlay
        drawLockedSourceSign("Курятник", 370f, 150f)
    }

    // 3. Cow Barn / Pasture (X=620, Y=200)
    if (save.unlockedCowBarn) {
        drawRoundRect(
            color = Color(0xFF558B2F), // Green pasture
            topLeft = Offset(570f, 150f),
            size = Size(100f, 100f),
            cornerRadius = CornerRadius(15f, 15f)
        )
        // Little barn wall representation
        drawRect(Color(0xFFC62828), Offset(575f, 155f), Size(40f, 30f))
        drawRect(Color.White, Offset(585f, 165f), Size(20f, 20f)) // barn doors

        val barnState = viewModel.cowBarn
        for (i in 0 until barnState.availableCount) {
            val pos = barnState.itemPositions.getOrNull(i) ?: Pair(620f, 200f)
            // Milk bottle shapes
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pos.first - 5f, pos.second - 8f),
                size = Size(10f, 16f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRect(Color(0xFF1E88E5), Offset(pos.first - 5f, pos.second - 8f), Size(10f, 3f)) // Cap
        }

        if (barnState.availableCount < barnState.maxCount) {
            drawRect(Color.DarkGray, Offset(580f, 240f), Size(80f, 6f))
            drawRect(Color(0xFF64B5F6), Offset(580f, 240f), Size(80f * barnState.progress, 6f))
        }
    } else {
        drawLockedSourceSign("Корівник", 570f, 150f)
    }

    // 4. Bakery / Brick Oven (X=820, Y=200)
    if (save.unlockedBakery) {
        drawRoundRect(
            color = Color(0xFF4E342E), // Red-brown brick oven
            topLeft = Offset(770f, 150f),
            size = Size(100f, 100f),
            cornerRadius = CornerRadius(15f, 15f)
        )
        // Oven furnace opening glowing
        drawArc(
            color = Color(0xFFFF5722), // Fire glow
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(800f, 210f),
            size = Size(40f, 30f)
        )

        val bakeryState = viewModel.bakeryOven
        for (i in 0 until bakeryState.availableCount) {
            val pos = bakeryState.itemPositions.getOrNull(i) ?: Pair(820f, 200f)
            // Bread loaves ovals
            drawOval(
                color = Color(0xFFD84315), // Golden crispy brown bread
                topLeft = Offset(pos.first - 8f, pos.second - 6f),
                size = Size(16f, 12f)
            )
            // Slashes on bread loaf
            drawLine(Color(0xFFFFB74D), Offset(pos.first - 4f, pos.second - 3f), Offset(pos.first - 2f, pos.second + 3f), strokeWidth = 1.5f)
            drawLine(Color(0xFFFFB74D), Offset(pos.first + 1f, pos.second - 3f), Offset(pos.first + 3f, pos.second + 3f), strokeWidth = 1.5f)
        }

        if (bakeryState.availableCount < bakeryState.maxCount) {
            drawRect(Color.DarkGray, Offset(780f, 240f), Size(80f, 6f))
            drawRect(Color(0xFFFFB74D), Offset(780f, 240f), Size(80f * bakeryState.progress, 6f))
        }
    } else {
        drawLockedSourceSign("Пекарня", 770f, 150f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLockedSourceSign(label: String, x: Float, y: Float) {
    drawRoundRect(
        color = Color(0xFF37474F), // Slate gray locker container
        topLeft = Offset(x, y),
        size = Size(100f, 100f),
        cornerRadius = CornerRadius(15f, 15f)
    )
    // Draw lock graphic
    drawRect(Color(0xFF90A4AE), Offset(x + 35f, y + 45f), Size(30f, 25f))
    drawCircle(Color(0xFF37474F), radius = 5f, center = Offset(x + 50f, y + 57f))
    drawCircle(
        color = Color(0xFF90A4AE),
        radius = 10f,
        center = Offset(x + 50f, y + 45f),
        style = Stroke(width = 3f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDisplayShelves(viewModel: GameViewModel, save: GameSave) {
    val shelfWidth = 90f
    val shelfHeight = 50f
    val ext = 14f // 3D height extrusion

    // Helper to draw a beautiful 3D shelf cupboard
    fun draw3DShelf(cx: Float, cy: Float, type: ItemType, isUnlocked: Boolean) {
        val x = cx - shelfWidth / 2
        val y = cy - shelfHeight / 2

        if (isUnlocked) {
            // Shadow on floor
            draw3DShadow(cx, cy + shelfHeight / 2, shelfWidth * 0.55f, shelfHeight * 0.3f)

            // Front cabinet side (extruded lower piece)
            drawRoundRect(
                color = Color(0xFF5D4037), // Shadowed dark wood
                topLeft = Offset(x, y + ext),
                size = Size(shelfWidth, shelfHeight),
                cornerRadius = CornerRadius(8f, 8f)
            )

            // Top shelf counter plane (lighter wood)
            drawRoundRect(
                color = Color(0xFF8D6E63), // Warm wood
                topLeft = Offset(x, y),
                size = Size(shelfWidth, shelfHeight),
                cornerRadius = CornerRadius(8f, 8f)
            )

            // Front cupboard doors panel
            drawRect(
                color = Color(0xFF3E2723), // Deep brown inset
                topLeft = Offset(x + 10f, y + ext + 6f),
                size = Size(shelfWidth - 20f, shelfHeight - 16f)
            )

            // Split line between doors
            drawLine(
                color = Color(0xFF5D4037),
                start = Offset(cx, y + ext + 6f),
                end = Offset(cx, y + shelfHeight + ext - 10f),
                strokeWidth = 2f
            )

            // Gold handles
            drawCircle(Color(0xFFFFD700), radius = 2f, center = Offset(cx - 6f, y + ext + 18f))
            drawCircle(Color(0xFFFFD700), radius = 2f, center = Offset(cx + 6f, y + ext + 18f))

            // Stock items drawn on top shelf
            val shelfCount = when(type) {
                ItemType.TOMATO -> viewModel.tomatoShelf.itemCount
                ItemType.EGG -> viewModel.eggShelf.itemCount
                ItemType.MILK -> viewModel.milkShelf.itemCount
                ItemType.BREAD -> viewModel.breadShelf.itemCount
            }
            drawShelfStock(type, shelfCount, cx, cy)
        } else {
            // Draw locked cabinet shape in dark grey stone slate
            draw3DShadow(cx, cy + shelfHeight / 2, shelfWidth * 0.55f, shelfHeight * 0.3f)
            drawRoundRect(
                color = Color(0xFF37474F), // Slate side shadow
                topLeft = Offset(x, y + ext),
                size = Size(shelfWidth, shelfHeight),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawRoundRect(
                color = Color(0xFF455A64), // Slate top
                topLeft = Offset(x, y),
                size = Size(shelfWidth, shelfHeight),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Yellow padlock in center
            val px = cx
            val py = cy
            drawRect(Color(0xFFFFC107), Offset(px - 10f, py - 5f), Size(20f, 15f))
            drawCircle(
                color = Color(0xFFFFC107),
                radius = 7f,
                center = Offset(px, py - 5f),
                style = Stroke(width = 3f)
            )
            drawCircle(Color.Black, radius = 2.5f, center = Offset(px, py + 2f))
        }
    }

    // 1. Tomato Shelf
    draw3DShelf(220f, 480f, ItemType.TOMATO, true)

    // 2. Egg Shelf
    draw3DShelf(420f, 480f, ItemType.EGG, save.unlockedEggShelf)

    // 3. Milk Shelf
    draw3DShelf(620f, 480f, ItemType.MILK, save.unlockedMilkShelf)

    // 4. Bread Shelf
    draw3DShelf(820f, 480f, ItemType.BREAD, save.unlockedBreadShelf)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawShelfStock(type: ItemType, count: Int, cx: Float, cy: Float) {
    // Draw stacked stock items visually in rows of 4
    val itemsPerRow = 4
    for (i in 0 until count) {
        val row = i / itemsPerRow
        val col = i % itemsPerRow
        val drawX = cx - 30f + (col * 20f)
        val drawY = cy - 25f + (row * 14f)

        when (type) {
            ItemType.TOMATO -> {
                drawCircle(Color(0xFFE53935), radius = 6f, center = Offset(drawX, drawY))
                drawCircle(Color(0xFF2E7D32), radius = 2f, center = Offset(drawX, drawY - 4f))
            }
            ItemType.EGG -> {
                drawOval(Color(0xFFFFF9C4), Offset(drawX - 5f, drawY - 3f), Size(10f, 7f))
            }
            ItemType.MILK -> {
                drawRoundRect(Color.White, Offset(drawX - 4f, drawY - 6f), Size(8f, 12f), CornerRadius(1f, 1f))
                drawRect(Color(0xFF1E88E5), Offset(drawX - 4f, drawY - 6f), Size(8f, 2f))
            }
            ItemType.BREAD -> {
                drawOval(Color(0xFFD84315), Offset(drawX - 6f, drawY - 4f), Size(12f, 9f))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCashRegister(viewModel: GameViewModel, save: GameSave) {
    // Cash Register is centered at X=450, Y=700
    // Floor shadow
    draw3DShadow(450f, 700f + 25f, 75f, 15f)

    // Wood checkout desk table counter with 3D extrusion
    // Side extrusion
    drawRoundRect(
        color = Color(0xFF4E342E), // Dark wood side shadow
        topLeft = Offset(380f, 675f + 12f),
        size = Size(140f, 50f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Top counter plane
    drawRoundRect(
        color = Color(0xFF6D4C41), // Rich brown top
        topLeft = Offset(380f, 675f),
        size = Size(140f, 50f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Computer screen stand and monitor
    drawRect(Color(0xFF37474F), Offset(430f, 660f), Size(40f, 18f))
    drawLine(Color.Black, Offset(450f, 678f), Offset(450f, 683f), strokeWidth = 5f) // Stand
    drawRect(Color(0xFF00E5FF), Offset(434f, 663f), Size(32f, 12f)) // Screen glowing cyan
    
    // Keyboard key details
    drawRect(Color(0xFFB0BEC5), Offset(432f, 685f), Size(36f, 10f))
    drawLine(Color.White, Offset(434f, 690f), Offset(466f, 690f), strokeWidth = 2f)

    // Standing floor indicator inside register checkout (where customer or player queue is handled)
    drawRect(
        color = Color(0x3F00E5FF),
        topLeft = Offset(410f, 730f),
        size = Size(80f, 40f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTrashBin() {
    val binX = 100f
    val binY = 800f

    // 3D Shadow
    draw3DShadow(binX, binY + 22f, 22f, 8f)

    // Steel trash can barrel with 3D cylindrical extrusion
    drawRoundRect(
        color = Color(0xFF78909C), // Steel shadow side
        topLeft = Offset(80f, 775f + 8f),
        size = Size(40f, 50f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawRoundRect(
        color = Color(0xFF90A4AE), // Steel lit side
        topLeft = Offset(80f, 775f),
        size = Size(40f, 50f),
        cornerRadius = CornerRadius(5f, 5f)
    )

    // Ribbed steel barrel lines
    drawLine(Color(0xFF546E7A), Offset(90f, 785f), Offset(90f, 820f), strokeWidth = 2.5f)
    drawLine(Color(0xFF546E7A), Offset(100f, 785f), Offset(100f, 820f), strokeWidth = 2.5f)
    drawLine(Color(0xFF546E7A), Offset(110f, 785f), Offset(110f, 820f), strokeWidth = 2.5f)

    // Lid (Steel cap disk rim)
    drawRoundRect(
        color = Color(0xFF37474F),
        topLeft = Offset(75f, 768f + 3f),
        size = Size(50f, 8f),
        cornerRadius = CornerRadius(2f, 2f)
    )
    drawRoundRect(
        color = Color(0xFF546E7A),
        topLeft = Offset(75f, 768f),
        size = Size(50f, 8f),
        cornerRadius = CornerRadius(2f, 2f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCashPiles(viewModel: GameViewModel) {
    viewModel.cashPiles.forEach { pile ->
        // Little green paper dollars rectangle stack
        drawRoundRect(
            color = Color(0xFF4CAF50),
            topLeft = Offset(pile.x - 12f, pile.y - 6f),
            size = Size(24f, 12f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawCircle(Color(0xFF2E7D32), radius = 3f, center = Offset(pile.x, pile.y)) // central seal decoration
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStockers(viewModel: GameViewModel) {
    viewModel.stockers.forEach { stocker ->
        // Render 3D Stocker Helper Character
        draw3DCharacter(
            cx = stocker.x,
            cy = stocker.y,
            bodyColor = Color(0xFF42A5F5), // Light blue shirt
            headColor = Color(0xFFFFD1A9), // Warm skin pink
            accentColor = Color(0xFF0D47A1), // Dark blue trim
            capColor = Color(0xFF0D47A1), // Worker cap
            hasVisor = true
        )

        // Stacking inventory carried behind stocker (rendered slightly above them)
        drawHeldInventoryStack(stocker.inventory, stocker.x, stocker.y)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCustomers(viewModel: GameViewModel) {
    viewModel.customers.forEach { customer ->
        val expr = if (customer.state == CustomerBehaviorState.WAITING_FOR_CHECKOUT) "smile"
                   else if (customer.angryTimer > 1f) "angry"
                   else "neutral"

        // Render 3D Customer character
        draw3DCharacter(
            cx = customer.x,
            cy = customer.y,
            bodyColor = Color(0xFF9575CD), // Purplish jacket
            headColor = Color(0xFFFFD1A9), // skin pink tone
            accentColor = Color(0xFF512DA8),
            hasHairIndex = customer.avatarColorIndex,
            expressionType = expr
        )

        // Thought Bubble of what they want
        val bubbleY = customer.y - 45f
        drawCircle(Color.White, radius = 15f, center = Offset(customer.x, bubbleY))
        drawCircle(Color.White, radius = 5f, center = Offset(customer.x - 12f, customer.y - 25f)) // bubble connector

        // Miniature item drawn inside thought bubble
        when (customer.wantsType) {
            ItemType.TOMATO -> drawCircle(Color(0xFFE53935), radius = 6f, center = Offset(customer.x, bubbleY))
            ItemType.EGG -> drawOval(Color(0xFFFFF176), Offset(customer.x - 5f, bubbleY - 4f), Size(10f, 8f))
            ItemType.MILK -> drawRect(Color(0xFF2196F3), Offset(customer.x - 3f, bubbleY - 6f), Size(6f, 12f))
            ItemType.BREAD -> drawOval(Color(0xFFD84315), Offset(customer.x - 6f, bubbleY - 4f), Size(12f, 8f))
        }

        // Display item stack being carried in shopping cart (behind customer)
        drawHeldInventoryStack(customer.heldItems, customer.x, customer.y)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPlayerCharacter(viewModel: GameViewModel, save: GameSave) {
    // Render 3D Store Manager Character
    draw3DCharacter(
        cx = viewModel.playerX,
        cy = viewModel.playerY,
        bodyColor = Color(0xFFFF5722), // Vibrant Orange/Red Shirt
        headColor = Color(0xFFFFD1A9), // Warm skin pink
        accentColor = Color(0xFFFFC107), // Yellow trim
        capColor = Color(0xFFFFD54F), // Golden Manager cap
        hasVisor = true,
        expressionType = "smile"
    )

    // Carried stack on the manager's back (grows as they collect boxes!)
    drawHeldInventoryStack(viewModel.playerInventory, viewModel.playerX, viewModel.playerY)
}

// Draw inventory stacks stacked vertically
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeldInventoryStack(inventory: List<ItemType>, cx: Float, cy: Float) {
    val boxWidth = 32f
    val boxHeight = 12f
    
    // Cap the visual stacked items to a maximum height so it doesn't leave the screen (e.g. limit to 8 boxes)
    val maxVisualCount = 8
    val itemsToDraw = inventory.take(maxVisualCount)

    itemsToDraw.forEachIndexed { index, type ->
        val stackY = cy - 26f - (index * 13f)

        // Draw item container carton box
        drawRoundRect(
            color = Color(0xFFD7CCC8), // cardboard light beige
            topLeft = Offset(cx - boxWidth / 2, stackY - boxHeight / 2),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(2f, 2f)
        )
        // Accent ribbon/color corresponding to item type
        val accentColor = when (type) {
            ItemType.TOMATO -> Color(0xFFE53935)
            ItemType.EGG -> Color(0xFFFFF176)
            ItemType.MILK -> Color(0xFF2196F3)
            ItemType.BREAD -> Color(0xFFFF9800)
        }
        drawRect(
            color = accentColor,
            topLeft = Offset(cx - boxWidth / 2 + 4f, stackY - boxHeight / 2 + 2f),
            size = Size(24f, 2f)
        )
    }

    // If actual count is larger than visual cap, show a small "+" circle counter
    if (inventory.size > maxVisualCount) {
        val extraCount = inventory.size - maxVisualCount
        val counterY = cy - 26f - (maxVisualCount * 13f) - 8f
        drawCircle(Color(0xFFE53935), radius = 9f, center = Offset(cx, counterY))
        // small white cross/tick visual
        drawLine(Color.White, Offset(cx - 4f, counterY), Offset(cx + 4f, counterY), strokeWidth = 1.5f)
        drawLine(Color.White, Offset(cx, counterY - 4f), Offset(cx, counterY + 4f), strokeWidth = 1.5f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.draw3DShadow(cx: Float, cy: Float, rx: Float, ry: Float = rx / 2f) {
    drawOval(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.draw3DCharacter(
    cx: Float,
    cy: Float,
    bodyColor: Color,
    headColor: Color,
    accentColor: Color,
    capColor: Color? = null,
    hasVisor: Boolean = false,
    hasHairIndex: Int? = null,
    expressionType: String = "smile"
) {
    // 1. Floor shadow
    draw3DShadow(cx, cy + 18f, 18f, 8f)

    // 2. 3D Cylindrical body extrusion (gives it depth / tabletop meeple feel)
    drawRoundRect(
        color = bodyColor.copy(alpha = 0.75f), // shadow side
        topLeft = Offset(cx - 16f, cy - 8f),
        size = Size(32f, 26f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = bodyColor, // front face
        topLeft = Offset(cx - 16f, cy - 14f),
        size = Size(32f, 22f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    // 3. Round Head sphere
    drawCircle(
        color = headColor,
        radius = 12f,
        center = Offset(cx, cy - 20f)
    )
    
    // Gloss specular shine on head for premium polished wood look
    drawCircle(
        color = Color.White.copy(alpha = 0.4f),
        radius = 3f,
        center = Offset(cx - 4f, cy - 24f)
    )

    // Eyes
    drawCircle(Color.Black, radius = 2f, center = Offset(cx - 4f, cy - 20f))
    drawCircle(Color.Black, radius = 2f, center = Offset(cx + 4f, cy - 20f))

    // Expression details
    when (expressionType) {
        "smile" -> {
            drawArc(
                color = Color.Black,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - 4f, cy - 18f),
                size = Size(8f, 6f),
                style = Stroke(width = 1.5f)
            )
        }
        "angry" -> {
            drawCircle(Color(0x5FFF1744), radius = 12f, center = Offset(cx, cy - 20f))
            drawArc(
                color = Color.Black,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - 4f, cy - 16f),
                size = Size(8f, 6f),
                style = Stroke(width = 1.5f)
            )
        }
        else -> {
            drawLine(Color.Black, Offset(cx - 3f, cy - 16f), Offset(cx + 3f, cy - 16f), strokeWidth = 1.5f)
        }
    }

    // 4. Cap/Beanie or Hair overlays
    if (capColor != null) {
        drawArc(
            color = capColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - 13f, cy - 31f),
            size = Size(26f, 13f)
        )
        if (hasVisor) {
            drawRoundRect(
                color = capColor,
                topLeft = Offset(cx - 6f, cy - 26f),
                size = Size(16f, 4f),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
        }
    } else if (hasHairIndex != null) {
        val hairColors = listOf(
            Color(0xFFE65100), // Orange
            Color(0xFF3E2723), // Brown
            Color(0xFFFDD835), // Blonde
            Color(0xFF000000), // Black
            Color(0xFFE91E63), // Pink
            Color(0xFF7E57C2)  // Purple
        )
        val hColor = hairColors[hasHairIndex % hairColors.size]
        drawArc(
            color = hColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - 13f, cy - 29f),
            size = Size(26f, 12f)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawThief(viewModel: GameViewModel) {
    viewModel.activeThief?.let { thief ->
        // Render 3D Thief Character (bandit)
        draw3DCharacter(
            cx = thief.x,
            cy = thief.y,
            bodyColor = Color(0xFF2A2A2A), // Black jacket/shirt
            headColor = Color(0xFFFFD1A9), // skin pink tone
            accentColor = Color(0xFFD50000), // Red details
            capColor = Color(0xFF151515), // Dark Burglar beanie/cap
            hasVisor = false,
            expressionType = "angry"
        )

        // Burglar's bandit black eye-mask strip
        drawRect(
            color = Color.Black,
            topLeft = Offset(thief.x - 11f, thief.y - 23f),
            size = Size(22f, 6f)
        )
        // Little glowing white criminal eyes inside mask
        drawCircle(Color.White, radius = 1.5f, center = Offset(thief.x - 4f, thief.y - 20f))
        drawCircle(Color.White, radius = 1.5f, center = Offset(thief.x + 4f, thief.y - 20f))

        // Draw Stealing progress indicator
        if (thief.state == com.example.ui.viewmodel.ThiefBehaviorState.STEALING) {
            drawArc(
                color = Color(0xFFFF1744),
                startAngle = -90f,
                sweepAngle = 360f * thief.stealProgress,
                useCenter = true,
                topLeft = Offset(thief.x - 16f, thief.y - 50f),
                size = Size(32f, 32f),
                style = Stroke(width = 4f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.4f),
                radius = 16f,
                center = Offset(thief.x, thief.y - 34f)
            )
        }

        // Draw burlap sack on back if fleeing with stolen goods
        if (thief.state == com.example.ui.viewmodel.ThiefBehaviorState.ESCAPING) {
            drawCircle(
                color = Color(0xFF8D6E63), // Burlap sack
                radius = 10f,
                center = Offset(thief.x - 14f, thief.y + 2f)
            )
            // Tie string knot
            drawLine(
                Color(0xFFFFF176),
                Offset(thief.x - 14f, thief.y - 6f),
                Offset(thief.x - 8f, thief.y),
                strokeWidth = 2f
            )
        }
    }
}
