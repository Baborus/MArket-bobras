package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.GameViewModel

@Composable
fun DpadControls(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    // Elegant Cross-Shaped Dpad layout
    Column(
        modifier = modifier
            .width(150.dp)
            .height(150.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // UP arrow
        IconButton(
            onClick = { viewModel.movePlayer(0f, -1.2f) },
            modifier = Modifier
                .size(44.dp)
                .testTag("dpad_up")
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF231917))
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = "Move Up",
                tint = Color.White
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT arrow
            IconButton(
                onClick = { viewModel.movePlayer(-1.2f, 0f) },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("dpad_left")
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF231917))
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowLeft,
                    contentDescription = "Move Left",
                    tint = Color.White
                )
            }

            // Central decoration core circle
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF8F4C38))
            )

            // RIGHT arrow
            IconButton(
                onClick = { viewModel.movePlayer(1.2f, 0f) },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("dpad_right")
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF231917))
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "Move Right",
                    tint = Color.White
                )
            }
        }

        // DOWN arrow
        IconButton(
            onClick = { viewModel.movePlayer(0f, 1.2f) },
            modifier = Modifier
                .size(44.dp)
                .testTag("dpad_down")
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF231917))
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Move Down",
                tint = Color.White
            )
        }
    }
}
