package com.kiki.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kiki.app.data.model.TaskCategory
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.ui.theme.LocalKikiColors

@Composable
fun KikiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalKikiColors.current.creamCard,
    borderColor: Color = LocalKikiColors.current.subtleBorder,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val kiki = LocalKikiColors.current
    val elevation = CardDefaults.cardElevation(
        defaultElevation = if (kiki.isDark) 0.dp else 3.dp
    )
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
            elevation = elevation,
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
            elevation = elevation,
            content = content
        )
    }
}

@Composable
fun KikiPastelBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val kiki = LocalKikiColors.current
    val brush = if (kiki.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.background,
                kiki.lavenderSoft.copy(alpha = 0.25f),
                MaterialTheme.colorScheme.background
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.background,
                kiki.blushSoft.copy(alpha = 0.42f),
                kiki.lavenderSoft.copy(alpha = 0.35f),
                kiki.babyBlueSoft.copy(alpha = 0.28f)
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush)
    ) {
        content()
    }
}

@Composable
fun KikiGradientBanner(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val kiki = LocalKikiColors.current
    val brush = Brush.linearGradient(
        colors = listOf(
            kiki.blushSoft,
            kiki.lavenderSoft,
            kiki.babyBlueSoft
        )
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, kiki.subtleBorder),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
                .padding(20.dp),
            content = content
        )
    }
}

@Composable
fun KikiTagChip(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun categoryColors(category: TaskCategory): Pair<Color, Color> {
    val kiki = LocalKikiColors.current
    return when (category) {
        TaskCategory.STUDY -> kiki.lavenderSoft to kiki.lavenderOn
        TaskCategory.WORK -> kiki.babyBlueSoft to kiki.babyBlueOn
        TaskCategory.PERSONAL -> kiki.blushSoft to kiki.blushOn
        TaskCategory.WELLNESS -> kiki.sageSoft to kiki.sageOn
        TaskCategory.CREATIVE -> kiki.blushSoft to kiki.blush
        TaskCategory.CHORES -> kiki.sageSoft to kiki.sage
    }
}

@Composable
fun priorityColors(priority: TaskPriority): Pair<Color, Color> {
    val kiki = LocalKikiColors.current
    return when (priority) {
        TaskPriority.HIGH -> kiki.blushSoft to kiki.blush
        TaskPriority.MEDIUM -> kiki.lavenderSoft to kiki.lavender
        TaskPriority.LOW -> kiki.sageSoft to kiki.sage
    }
}

@Composable
fun KikiEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val kiki = LocalKikiColors.current
    KikiCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = kiki.creamCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(kiki.blushSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = kiki.blush,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}

@Composable
fun KikiLoadingScreen(
    message: String = "Preparing your calm workspace…"
) {
    val kiki = LocalKikiColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "kiki_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        kiki.blushSoft.copy(alpha = 0.55f),
                        kiki.lavenderSoft.copy(alpha = 0.55f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .scale(scale)
                    .background(
                        Brush.linearGradient(listOf(kiki.blush, kiki.lavender)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Kiki",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Kiki",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun HandwrittenCheckbox(
    checked: Boolean,
    inkColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = modifier.size(34.dp)
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.2.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
            val boxPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.14f, h * 0.18f)
                quadraticTo(w * 0.50f, h * 0.10f, w * 0.84f, h * 0.16f)
                quadraticTo(w * 0.90f, h * 0.50f, w * 0.84f, h * 0.85f)
                quadraticTo(w * 0.50f, h * 0.90f, w * 0.15f, h * 0.84f)
                quadraticTo(w * 0.10f, h * 0.50f, w * 0.14f, h * 0.18f)
            }
            drawPath(path = boxPath, color = inkColor, style = stroke)

            if (checked) {
                val tickPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.22f, h * 0.52f)
                    quadraticTo(w * 0.38f, h * 0.72f, w * 0.46f, h * 0.78f)
                    quadraticTo(w * 0.70f, h * 0.40f, w * 1.05f, h * 0.10f)
                }
                drawPath(
                    path = tickPath,
                    color = inkColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 2.6.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                    )
                )
            }
        }
    }
}

