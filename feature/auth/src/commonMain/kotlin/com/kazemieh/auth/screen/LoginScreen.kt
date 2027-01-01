package com.kazemieh.auth.screen


import com.kazemieh.common.util.toFaDigits
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.auth.component.AuthButton
import com.kazemieh.auth.component.AuthTextField
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.messagebar.ContentWithMessageBar
import com.kazemieh.designsystem.messagebar.rememberMessageBarState
import com.kazemieh.designsystem.util.anyToString
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LoginScreen(
    viewModel: AuthViewModel = koinViewModel(),
    onNavigateRegister: () -> Unit,
    onNavigateForgot: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    LoginContent(onNavigateRegister, onNavigateForgot, onNavigateBack, state, viewModel.effect, viewModel::handleIntent)
}

@Composable
fun LoginContent(
    onNavigateRegister: () -> Unit,
    onNavigateForgot: () -> Unit,
    onNavigateBack: () -> Unit,
    state: AuthState,
    effects: kotlinx.coroutines.flow.Flow<AuthEffect>,
    onIntent: (AuthIntent) -> Unit,
) {
    val messageBarState = rememberMessageBarState()
    
    val emailHint = stringResource(Resources.String.EmailHint)
    val mobileHint = stringResource(Resources.String.PhoneNumberPlaceholder)
    val otpHint = stringResource(Resources.String.EnterOtpCode)

    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is AuthEffect.NavigateBack -> onNavigateBack()
                is AuthEffect.NavigateToHome -> {} // Handle if needed
                is AuthEffect.NavigateToLogin -> {}
                is AuthEffect.ShowError -> {
                    val message = when (effect.message) {
                        "MOBILE_ALREADY_EXISTS" -> Resources.String.MobileAlreadyExists
                        "INVALID_OTP" -> Resources.String.InvalidOtp
                        "USER_NOT_FOUND" -> Resources.String.UserNotFound
                        else -> effect.message
                    }
                    messageBarState.addError(message ?: "Error")
                }
                is AuthEffect.ShowSuccess -> {
                    if (effect.message == "OTP_SENT") {
                        messageBarState.addSuccess(Resources.String.OtpSent)
                    }
                }
            }
        }
    }

    ContentWithMessageBar(
        messageBarState = messageBarState,
        contentBackgroundColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthBrandHeader()

            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, AppTheme.colors.line, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {

            if (state.isOtpMode) {
                if (!state.otpSent) {
                    AuthTextField(
                        value = state.mobile,
                        onValueChange = {
                            onIntent(AuthIntent.OnMobileChange(it))
                        },
                        hint = mobileHint
                    )

                    state.mobileError?.let {
                        Text(anyToString(it), color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    Text(
                        text = stringResource(Resources.String.OtpSent) + " " + state.mobile,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    AuthTextField(
                        value = state.otp,
                        onValueChange = {
                            onIntent(AuthIntent.OnOtpChange(it))
                        },
                        hint = otpHint
                    )

                    state.otpError?.let {
                        Text(anyToString(it), color = MaterialTheme.colorScheme.error)
                    }

                    if (state.resendTimer > 0) {
                        Text(
                            text = stringResource(Resources.String.OtpRetryIn, state.resendTimer.toString().toFaDigits()),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    } else {
                        TextButton(enabled = !state.isLoading, onClick = { onIntent(AuthIntent.ResendOtp) }) {
                            Text(stringResource(Resources.String.ResendOtp))
                        }
                    }
                }
            } else {
                AuthTextField(
                    value = state.email,
                    onValueChange = {
                        onIntent(AuthIntent.OnEmailChange(it))
                    },
                    hint = emailHint
                )

                state.emailError?.let {
                    Text(anyToString(it), color = MaterialTheme.colorScheme.error)
                }

                Spacer(Modifier.height(12.dp))

                AuthTextField(
                    value = state.password,
                    onValueChange = {
                        onIntent(AuthIntent.OnPasswordChange(it))
                    },
                    hint = stringResource(Resources.String.PasswordHint),
                    isPassword = true
                )

                state.passwordError?.let {
                    Text(anyToString(it), color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(Modifier.height(24.dp))

            AuthButton(
                if (state.isOtpMode && !state.otpSent) stringResource(Resources.String.SendLoginCode)
                else stringResource(Resources.String.Login),
                enabled = !state.isLoading,
            ) {
                onIntent(AuthIntent.SubmitLogin)
            }

            Spacer(Modifier.height(16.dp))

            TextButton(onClick = { onIntent(AuthIntent.ToggleAuthMode) }) {
                Text(
                    if (state.isOtpMode) stringResource(Resources.String.LoginWithPassword)
                    else stringResource(Resources.String.LoginWithOtp)
                )
            }

            if (state.isLoading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator()
            }

            Spacer(Modifier.height(16.dp))

            TextButton(onClick = onNavigateForgot) {
                Text(stringResource(Resources.String.ForgotPassword))
            }

            TextButton(onClick = onNavigateRegister) {
                Text(stringResource(Resources.String.CreateAccount))
            }
            }
        }
    }
}

@Composable
private fun AuthBrandHeader() {
    val colors = AppTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(colors.palette.action),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(Resources.String.MainBrandMonogram),
                color = colors.palette.onAction,
                fontSize = FontSize.LARGE,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(Resources.String.AuthLoginTitle),
            fontSize = FontSize.LARGE,
            fontWeight = FontWeight.ExtraBold,
            color = colors.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Resources.String.AuthJoinSubtitle),
            fontSize = FontSize.SMALL,
            color = colors.onSurfaceVariant
        )
    }
}
