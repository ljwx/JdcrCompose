package com.jdcr.jdcrcompose.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.jdcr.jdcrcompose.R
import com.jdcr.jdcrcompose.data.*

private val art = intArrayOf(
    R.drawable.goods_1, R.drawable.goods_2, R.drawable.goods_3, R.drawable.goods_4,
    R.drawable.goods_5, R.drawable.goods_6, R.drawable.goods_7, R.drawable.goods_8,
    R.drawable.goods_9, R.drawable.goods_10, R.drawable.goods_11, R.drawable.goods_12,
    R.drawable.goods_13, R.drawable.goods_14, R.drawable.goods_15, R.drawable.goods_16,
    R.drawable.goods_17, R.drawable.goods_18, R.drawable.goods_19, R.drawable.goods_20,
)

@Composable
internal fun Artwork(product: Product, modifier: Modifier) {
    Image(painterResource(art.getOrNull(product.id.toInt() - 1) ?: R.drawable.ic_bag), null, modifier)
}

internal val Product.price get() = "¥${priceInCents / 100}"
internal val Product.note get() = when (availability) {
    Availability.SoldOut -> "暂时缺货"
    Availability.Ended -> "已下架"
    Availability.Available -> "★ $rating"
}

@Composable
internal fun Feature(product: Product, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(
        Brush.linearGradient(listOf(colors.primaryContainer, colors.surfaceVariant))
    ).clickable(onClick = onClick).padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1.1f).padding(vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("本周推荐", color = colors.primary, style = MaterialTheme.typography.labelMedium)
            Text(product.name, style = MaterialTheme.typography.titleLarge)
            Hint(product.summary)
            Text("${product.price}    查看详情  ›", Modifier.padding(top = 6.dp),
                color = colors.primary, style = MaterialTheme.typography.titleSmall)
        }
        Artwork(product, Modifier.weight(1f).heightIn(max = 200.dp).aspectRatio(1f))
    }
}

@Composable
internal fun ProductTile(product: Product, onClick: () -> Unit) {
    Group {
        Column(Modifier.clickable(onClick = onClick)) {
            Artwork(product, Modifier.fillMaxWidth().aspectRatio(1.3f)
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(5.dp))
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(product.name, style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(product.price, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Hint(product.note)
                }
            }
        }
    }
}

@Composable
internal fun ProductRow(product: Product, onClick: () -> Unit) {
    Group {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Artwork(product, Modifier.size(86.dp).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(product.name, style = MaterialTheme.typography.titleSmall)
                Hint(product.summary)
                Text("${product.price}    ${product.note}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
