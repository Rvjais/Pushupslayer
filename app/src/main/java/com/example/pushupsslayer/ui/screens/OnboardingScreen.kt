package com.example.pushupsslayer.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pushupsslayer.R
import com.example.pushupsslayer.domain.model.BackendConnectionState
import com.example.pushupsslayer.ui.ArenaUiState
import com.example.pushupsslayer.ui.components.ChamferedCrimsonButton
import com.example.pushupsslayer.ui.components.ChamferedPanel
import com.example.pushupsslayer.ui.components.ChamferedSteelButton
import com.example.pushupsslayer.ui.components.IronArenaCrest
import com.example.pushupsslayer.ui.components.IronArenaTitleText
import com.example.pushupsslayer.ui.components.MoltenProgressBar
import com.example.pushupsslayer.ui.components.OrnateRpgDivider
import com.example.pushupsslayer.ui.components.RpgTextField
import com.example.pushupsslayer.ui.components.StatusBadge
import com.example.pushupsslayer.ui.components.VolcanicWarriorBackdrop
import com.example.pushupsslayer.ui.theme.ArenaColors
import com.example.pushupsslayer.ui.theme.PushupsSlayerTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    brandName: String,
    reducedMotion: Boolean,
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(if (reducedMotion) 1f else 0.12f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            progress.animateTo(1f, animationSpec = tween(durationMillis = 1500))
        } else {
            delay(250L)
        }
        onFinished()
    }

    VolcanicWarriorBackdrop(
        imageRes = R.drawable.bg_loading_arena,
        reducedMotion = reducedMotion,
        topScrimAlpha = 0.44f,
        midScrimAlpha = 0.16f,
        bottomScrimAlpha = 0.70f,
        modifier = Modifier.clickable { onFinished() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IronArenaCrest(size = 96.dp)
                Spacer(modifier = Modifier.height(16.dp))
                IronArenaTitleText(
                    text = brandName,
                    fontSize = 36.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "TRAIN • COMPETE • DOMINATE",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaColors.Secondary,
                    letterSpacing = 2.4.sp,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(0.80f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MoltenProgressBar(
                    progress = progress.value,
                    height = 10.dp,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "LOADING...",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaColors.TextSecondary,
                    letterSpacing = 1.8.sp,
                )
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    state: ArenaUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleSignUp: (Boolean) -> Unit,
    onBackendUrlChange: (String) -> Unit,
    onCheckBackend: () -> Unit,
    onEnterArena: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    onDismissForgotPassword: () -> Unit,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var showServerDrawer by remember { mutableStateOf(false) }

    if (state.isForgotPasswordOpen) {
        ForgotPasswordDialog(onDismiss = onDismissForgotPassword)
    }

    Scaffold(
        containerColor = Color.Transparent,
    ) { innerPadding ->
        VolcanicWarriorBackdrop(
            imageRes = R.drawable.bg_loading_arena,
            reducedMotion = state.reducedMotion,
            topScrimAlpha = 0.58f,
            midScrimAlpha = 0.44f,
            bottomScrimAlpha = 0.78f,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (val conn = state.backendState) {
                        BackendConnectionState.Unchecked -> StatusBadge("READY TO SIGN IN", ArenaColors.TextSecondary)
                        BackendConnectionState.Checking -> StatusBadge("CHECKING...", ArenaColors.Warning)
                        is BackendConnectionState.Connected -> StatusBadge("ONLINE (${conn.status})", ArenaColors.Success)
                        is BackendConnectionState.Offline -> StatusBadge("BACKEND OFFLINE", ArenaColors.Warning)
                    }
                    IconButton(onClick = { showServerDrawer = !showServerDrawer }) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Server settings",
                            tint = ArenaColors.TextSecondary,
                        )
                    }
                }

                IronArenaCrest(size = 84.dp)
                IronArenaTitleText(
                    text = state.brand.appName,
                    fontSize = 31.sp,
                )
                Text(
                    text = if (state.isSignUpMode) "CREATE YOUR WARRIOR" else "WELCOME BACK, WARRIOR",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaColors.TextSecondary,
                    letterSpacing = 1.8.sp,
                )

                RpgTextField(
                    value = state.usernameInput,
                    onValueChange = onUsernameChange,
                    placeholder = "Username or Email",
                    leadingIcon = Icons.Rounded.Person,
                )

                RpgTextField(
                    value = state.passwordInput,
                    onValueChange = onPasswordChange,
                    placeholder = "Password",
                    leadingIcon = Icons.Rounded.Lock,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingContent = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = ArenaColors.TextSecondary,
                            )
                        }
                    },
                )

                if (state.authErrorMessage != null) {
                    ChamferedPanel(borderColor = ArenaColors.Primary, cutDp = 8.dp) {
                        Text(
                            text = state.authErrorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaColors.Primary,
                        )
                    }
                }

                ChamferedCrimsonButton(
                    text = when {
                        state.isAuthenticating -> "CONNECTING..."
                        state.isSignUpMode -> "CREATE ACCOUNT"
                        else -> "LOGIN"
                    },
                    leadingIcon = if (state.isSignUpMode) Icons.Rounded.PersonAdd else Icons.AutoMirrored.Rounded.Login,
                    onClick = onEnterArena,
                    enabled = !state.isAuthenticating,
                )

                OrnateRpgDivider(label = "OR")

                ChamferedSteelButton(
                    text = if (state.isSignUpMode) "BACK TO LOGIN" else "SIGN UP",
                    leadingIcon = if (state.isSignUpMode) Icons.AutoMirrored.Rounded.Login else Icons.Rounded.PersonAdd,
                    onClick = { onToggleSignUp(!state.isSignUpMode) },
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = onOpenForgotPassword)
                        .padding(vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = ArenaColors.TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Forgot Password?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaColors.TextSecondary,
                    )
                }

                if (showServerDrawer) {
                    ChamferedPanel(showTopTrim = true) {
                        Text(
                            text = "BACKEND SERVER ENDPOINT",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArenaColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = state.backendUrl == "https://pushup-slayer-backend.onrender.com",
                                onClick = { onBackendUrlChange("https://pushup-slayer-backend.onrender.com") },
                                label = { Text("Render (Live)") },
                            )
                            FilterChip(
                                selected = state.backendUrl == "http://127.0.0.1:8080",
                                onClick = { onBackendUrlChange("http://127.0.0.1:8080") },
                                label = { Text("USB (127.0.0.1)") },
                            )
                            FilterChip(
                                selected = state.backendUrl == "http://10.0.2.2:8080",
                                onClick = { onBackendUrlChange("http://10.0.2.2:8080") },
                                label = { Text("Emulator (10.0.2.2)") },
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        RpgTextField(
                            value = state.backendUrl,
                            onValueChange = onBackendUrlChange,
                            placeholder = "https://pushup-slayer-backend.onrender.com",
                            leadingIcon = Icons.Rounded.Sensors,
                        )
                        if (state.backendState is BackendConnectionState.Offline) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Offline: ${state.backendState.reason}. Check your backend URL or internet connection.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArenaColors.Warning,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ChamferedSteelButton(
                            text = "PING /HEALTH",
                            leadingIcon = Icons.Rounded.Sensors,
                            onClick = onCheckBackend,
                            enabled = state.backendState !is BackendConnectionState.Checking,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(onDismiss: () -> Unit) {
    var recoveryInput by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaColors.Surface,
        titleContentColor = ArenaColors.TextPrimary,
        textContentColor = ArenaColors.TextSecondary,
        title = {
            Text(text = "PASSWORD RECOVERY", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (submitted) {
                        "Password reset emails are not configured on this server yet. Please contact your server administrator or sign up with a new warrior account."
                    } else {
                        "Enter your username or email to request a password reset."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!submitted) {
                    OutlinedTextField(
                        value = recoveryInput,
                        onValueChange = { recoveryInput = it },
                        placeholder = { Text("warrior@pushupslayer.gg") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!submitted && recoveryInput.isNotBlank()) {
                        submitted = true
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text(if (submitted) "OK" else "CONTINUE", color = ArenaColors.Primary)
            }
        },
        dismissButton = {
            if (!submitted) {
                TextButton(onClick = onDismiss) {
                    Text("CANCEL", color = ArenaColors.TextSecondary)
                }
            }
        },
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF09090B)
@Composable
private fun SplashScreenPreview() {
    PushupsSlayerTheme {
        SplashScreen(brandName = "PushUp Slayer", reducedMotion = true, onFinished = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF09090B)
@Composable
private fun OnboardingScreenPreview() {
    PushupsSlayerTheme {
        OnboardingScreen(
            state = ArenaUiState(showSplash = false),
            onUsernameChange = {},
            onPasswordChange = {},
            onToggleSignUp = {},
            onBackendUrlChange = {},
            onCheckBackend = {},
            onEnterArena = {},
            onOpenForgotPassword = {},
            onDismissForgotPassword = {},
        )
    }
}
