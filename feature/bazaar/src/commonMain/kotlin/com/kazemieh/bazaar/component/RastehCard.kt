package com.kazemieh.bazaar.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.util.rastehVisual
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.domain.marketplace.Rasteh

@Composable
fun RastehCard(
    rasteh: Rasteh,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visual = rastehVisual(rasteh.iconKey)
    val palette = AppTheme.colors.palette
    val (background, tint) = when (rasteh.iconKey) {
        "bag", "sofa" -> palette.peach to palette.peachInk
        "gold", "toy" -> palette.gold to palette.goldInk
        "mobile", "appliances" -> palette.blue to palette.blueInk
        "book" -> palette.mint to palette.green
        else -> palette.light to palette.brand
    }
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(background),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(visual.icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(23.dp),
            )
        }
        Text(
            text = rasteh.label,
            modifier = Modifier.fillMaxWidth(),
            fontSize = FontSize.SMALL,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            color = palette.ink,
        )
    }
}
