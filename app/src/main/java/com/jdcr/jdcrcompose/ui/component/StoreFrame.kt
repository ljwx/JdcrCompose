package com.jdcr.jdcrcompose.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jdcr.jdcrcompose.R
import com.jdcr.jdcrcompose.navigation.DemoRoute
import com.jdcr.navigation.LocalAppNavigator

private val destinations = listOf(
    Triple(DemoRoute.Home, "精选", R.drawable.ic_bag),
    Triple(DemoRoute.Saved, "收藏", R.drawable.ic_heart),
    Triple(DemoRoute.Guide, "体验指南", R.drawable.ic_guide),
)

@Composable
internal fun StoreFrame(
    title: String,
    tab: DemoRoute? = null,
    back: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val navigator = LocalAppNavigator.current
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.background) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max = 840.dp).fillMaxWidth().heightIn(min = 58.dp)
                .padding(start = if (tab != null) 16.dp else 4.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (tab == null) StoreAction(R.drawable.ic_back, "返回", back ?: navigator::back)
                Text(title, Modifier.weight(1f), style = if (tab == null)
                    MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium)
                actions()
            }
            Column(Modifier.weight(1f).widthIn(max = 840.dp).fillMaxWidth(), content = content)
            if (tab != null) {
                Surface(color = colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.wrapContentWidth().widthIn(max = 640.dp).fillMaxWidth().selectableGroup()) {
                        destinations.forEach { (route, label, icon) ->
                            val selected = tab == route
                            val color = if (selected) colors.primary else colors.onSurfaceVariant
                            Column(Modifier.weight(1f).selectable(selected, role = Role.Tab) {
                                if (!selected) when {
                                    route == DemoRoute.Home -> navigator.popTo(DemoRoute.Home)
                                    tab == DemoRoute.Home -> navigator.navigate(route)
                                    else -> navigator.replace(route)
                                }
                            }.heightIn(min = 54.dp).padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Icon(painterResource(icon), null, Modifier.size(20.dp), tint = color)
                                Text(label, color = color, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StoreAction(icon: Int, label: String, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(icon), label, Modifier.size(20.dp)) }
}

@Composable
internal fun Primary(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = RoundedCornerShape(12.dp)) {
        Text(label)
    }
}

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun LinkRow(title: String, hint: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp, 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Hint(hint)
        }
        Icon(painterResource(R.drawable.ic_next), null, Modifier.size(16.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface),
        content = content)
}
