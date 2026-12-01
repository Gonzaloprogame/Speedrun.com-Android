package com.speedrunmobile.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.speedrunmobile.core.designsystem.component.FitText
import com.speedrunmobile.core.designsystem.theme.Brand
import androidx.compose.ui.unit.sp
import com.speedrunmobile.core.designsystem.theme.glassBorder

data class NavItem(val label: String, val icon: ImageVector, val selectedIcon: ImageVector, val selected: Boolean, val onClick: () -> Unit)

/** Floating pill navigation bar with an animated gradient indicator behind the selected icon. */
@Composable
fun FloatingNavBar(items: List<NavItem>, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(30.dp)
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().height(70.dp)
                .shadow(18.dp, shape, ambientColor = Brand.Violet, spotColor = Brand.Violet.copy(alpha = 0.5f))
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f))
                .border(1.dp, glassBorder(), shape)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item -> NavCell(item, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun NavCell(item: NavItem, modifier: Modifier) {
    val width by animateDpAsState(if (item.selected) 52.dp else 32.dp, spring(dampingRatio = 0.6f, stiffness = 500f), label = "pill")
    val labelColor by animateColorAsState(if (item.selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, label = "label")
    Column(
        modifier.fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .clickable(remember { MutableInteractionSource() }, androidx.compose.material3.ripple(bounded = true), role = Role.Tab, onClick = item.onClick)
            .semantics { selected = item.selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Box(
            Modifier.height(30.dp).width(width).clip(RoundedCornerShape(15.dp))
                .background(if (item.selected) Brand.primaryGradient else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (item.selected) item.selectedIcon else item.icon, contentDescription = null,
                tint = if (item.selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        FitText(item.label, style = MaterialTheme.typography.labelSmall, color = labelColor, minFontSize = 7.sp, modifier = Modifier.padding(horizontal = 2.dp))
    }
}
