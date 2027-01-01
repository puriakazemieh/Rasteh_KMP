package com.kazemieh.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.heightIn
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.Spacing
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.Alpha
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Radius
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.util.anyToString
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrimaryButton(
    modifier: Modifier = Modifier,
    text: Any,
    icon: DrawableResource? = null,
    imageVector: ImageVector? = null,
    enabled: Boolean = true,
    secondary: Boolean = false,
    onClick: () -> Unit,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Button(
        modifier = modifier.fillMaxWidth().heightIn(min = Spacing.actionHeight),
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(size = Radius.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (secondary) AppTheme.colors.palette.light else AppTheme.colors.palette.action,
            contentColor = if (secondary) AppTheme.colors.palette.brand else AppTheme.colors.palette.onAction,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = Alpha.DISABLED)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            val shouldMirror = icon == Resources.Icon.BackArrow || icon == Resources.Icon.RightArrow
            Icon(
                modifier = Modifier
                    .size(14.dp)
                    .then(
                        if (shouldMirror) Modifier.graphicsLayer { rotationY = if (isRtl) 180f else 0f }
                        else Modifier
                    ),
                painter = painterResource(icon),
                contentDescription = stringResource(Resources.String.ButtonIconDesc),
                tint = if (icon == Resources.Image.ZarinpalLogo) Color.Unspecified
                else if (secondary) AppTheme.colors.palette.brand
                else AppTheme.colors.palette.onAction
            )
        } else if (imageVector != null) {
            Icon(
                modifier = Modifier.size(14.dp),
                imageVector = imageVector,
                contentDescription = stringResource(Resources.String.ButtonIconDesc),
                tint = if (secondary) AppTheme.colors.palette.brand
                else AppTheme.colors.palette.onAction
            )
        }
        Spacer(modifier = Modifier.width(if (icon != null || imageVector != null) 12.dp else 0.dp))
        Text(
            text = anyToString(text),
            style = MaterialTheme.typography.labelLarge
        )
    }
}
