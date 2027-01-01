package com.kazemieh.cart.payment_completed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.InfoCard
import com.kazemieh.designsystem.component.PrimaryButton
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PaymentCompleted(
    success: Boolean,
    error: String?,
    navigateToOrders: () -> Unit,
    navigateBack: () -> Unit,
) {
    val viewModel = koinViewModel<PaymentViewModel>()
    PaymentCompletedContent(success, error, navigateToOrders, navigateBack, viewModel.effect, viewModel::handleIntent)
}

@Composable
fun PaymentCompletedContent(
    success: Boolean,
    error: String?,
    navigateToOrders: () -> Unit,
    navigateBack: () -> Unit,
    effects: kotlinx.coroutines.flow.Flow<PaymentEffect>,
    onIntent: (PaymentIntent) -> Unit,
) {
    LaunchedEffect(Unit) {
        effects.collect { effect ->
            when (effect) {
                is PaymentEffect.NavigateBack -> navigateBack()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
            if (success) {
                InfoCard(
                    title = stringResource(Resources.String.Success),
                    subtitle = stringResource(Resources.String.PurchaseOnTheWay),
                    image = Resources.Image.Checkmark,
                )
            } else {
                StatusMessage(error ?: stringResource(Resources.String.PendingPaymentCheck))
            }
        }
        PrimaryButton(text = stringResource(Resources.String.MoreMyOrders), onClick = navigateToOrders)
        TextButton(onClick = { onIntent(PaymentIntent.OnBackClick) }) {
            Text(stringResource(Resources.String.GoBack))
        }
    }
}
