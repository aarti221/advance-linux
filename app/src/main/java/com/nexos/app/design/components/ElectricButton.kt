package com.nexos.app.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosTypography
import androidx.compose.foundation.gestures.detectTapGestures

/**
 * ElectricButton — primary Nexos action button with a luminous electric-blue gradient.
 * Provides instant press feedback via transform scale (compositor-friendly).
 */
@Composable
fun ElectricButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: String,
    icon: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .fillMaxWidth()
            .height(52.dp)
            .background(
                brush = if (enabled) {
                    Brush.verticalGradient(
                        colors = listOf(
                            NexosColors.Primary,
                            NexosColors.Secondary,
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            NexosColors.Primary.copy(alpha = 0.3f),
                            NexosColors.Secondary.copy(alpha = 0.3f),
                        ),
                    )
                },
                shape = RoundedCornerShape(14.dp),
            )
            .graphicsLayer {
                scaleX = if (pressed && enabled) 0.96f else 1f
                scaleY = if (pressed && enabled) 0.96f else 1f
                translationY = if (pressed && enabled) 1f else 0f
            }
            .pointerInput(enabled) {
                detectTapGestures(
                    onPress = { isPressed ->
                        if (enabled) pressed = isPressed
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {},
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.invoke()
            Text(
                text = text,
                style = NexosTypography.LabelLarge.copy(
                    color = if (enabled) Color(0xFF001E2A) else Color(0xFF001E2A).copy(alpha = 0.5f),
                ),
            )
        }
    }
}

/**
 * OutlineButton — thin electric-blue outline button for secondary actions.
 */
@Composable
fun OutlineButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: String,
) {
    var pressed by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .fillMaxWidth()
            .height(52.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                    ),
                ),
                shape = RoundedCornerShape(14.dp),
            )
            .border(
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = if (enabled) {
                        Brush.verticalGradient(
                            colors = listOf(
                                NexosColors.Primary.copy(alpha = 0.6f),
                                NexosColors.Secondary.copy(alpha = 0.4f),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                NexosColors.Primary.copy(alpha = 0.2f),
                                NexosColors.Secondary.copy(alpha = 0.2f),
                            ),
                        )
                    },
                ),
                shape = RoundedCornerShape(14.dp),
            )
            .graphicsLayer {
                scaleX = if (pressed && enabled) 0.96f else 1f
                scaleY = if (pressed && enabled) 0.96f else 1f
            }
            .pointerInput(enabled) {
                detectTapGestures(
                    onPress = { isPressed ->
                        if (enabled) pressed = isPressed
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {},
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = NexosTypography.LabelLarge.copy(
                color = if (enabled) NexosColors.Primary else NexosColors.Primary.copy(alpha = 0.4f),
            ),
        )
    }
}
