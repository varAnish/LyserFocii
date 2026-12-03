package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.viewmodel.AccountUiState
import com.example.ui.viewmodel.AccountViewModel
import com.example.ui.viewmodel.AuthFlowStep

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountAuthModal(
    uiState: AccountUiState,
    viewModel: AccountViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalLyserGlassColors.current
    val prefs = uiState.preferences

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadAvatar(context, uri)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            elevated = true,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (prefs.isLoggedIn) {
                    // Signed-In Profile Hub
                    UserAvatar(
                        username = prefs.username,
                        avatarPath = prefs.avatarPath,
                        avatarBase64 = prefs.avatarBase64,
                        size = 84.dp,
                        frameId = prefs.activeFrameId,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("profile_avatar_image")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("upload_avatar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = "Upload profile picture",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload Profile Picture")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = prefs.username ?: "Scholar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = glass.textPrimary
                    )

                    if (!prefs.supabaseEmail.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = prefs.supabaseEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                            if (prefs.isEmailVerified) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Verified email",
                                    tint = glass.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Email verification required",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.witherCoral
                        )
                    }

                    if (prefs.isOwner) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = glass.coinGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, glass.coinGold.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Owner privileges",
                                    tint = glass.coinGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Developer Owner • Study Group Creator",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = glass.coinGold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_streak_stream_card"),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Current streak",
                                    tint = Color(0xFFF97316),
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "${uiState.currentStreakDays}d Streak",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = glass.textPrimary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "Best streak",
                                    tint = glass.coinGold,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Best ${uiState.longestStreakDays}d",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = glass.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Recent focus stream",
                                tint = glass.accentPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Focus Stream (Visible to Scholars)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (uiState.recentFocusStream.isEmpty()) {
                            Text(
                                text = "Complete a focus session to publish your focus stream.",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uiState.recentFocusStream.forEach { item ->
                                    Surface(
                                        shape = CircleShape,
                                        color = glass.accentPrimary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, glass.accentPrimary.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.textPrimary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.statusMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = uiState.statusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isError) glass.witherCoral else glass.accentPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!prefs.supabaseAccessToken.isNullOrBlank()) {
                        Button(
                            onClick = { viewModel.syncNow() },
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("modal_sync_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = "Sync now",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Cloud Progress")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedButton(
                        onClick = { viewModel.signOut() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("modal_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = "Sign out",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                } else {
                    // Signed-Out Auth Flows (Sign In / Sign Up / Link Verification / Recovery)
                    Text(
                        text = when (uiState.authStep) {
                            AuthFlowStep.SIGN_IN -> "Welcome Back"
                            AuthFlowStep.SIGN_UP -> "Create Account"
                            AuthFlowStep.VERIFY_EMAIL_LINK -> "Verify Your Email"
                            AuthFlowStep.RECOVER_SEND -> "Recover Account"
                            AuthFlowStep.RECOVER_SET_PASSWORD -> "Set New Password"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = glass.textPrimary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (uiState.authStep == AuthFlowStep.SIGN_IN || uiState.authStep == AuthFlowStep.SIGN_UP) {
                        LyserSegmentedToggle(
                            options = listOf(AuthFlowStep.SIGN_IN, AuthFlowStep.SIGN_UP),
                            selectedOption = uiState.authStep,
                            onSelect = { viewModel.setAuthStep(it) },
                            labelProvider = { step ->
                                if (step == AuthFlowStep.SIGN_IN) "Sign In" else "Sign Up"
                            },
                            tagProvider = { step ->
                                if (step == AuthFlowStep.SIGN_IN) "auth_tab_signin" else "auth_tab_signup"
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    when (uiState.authStep) {
                        AuthFlowStep.SIGN_IN -> {
                            var identifier by remember { mutableStateOf("") }
                            var password by remember { mutableStateOf("") }

                            OutlinedTextField(
                                value = identifier,
                                onValueChange = { identifier = it },
                                label = { Text("Username or Email") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_identifier_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { viewModel.setAuthStep(AuthFlowStep.RECOVER_SEND) },
                                    modifier = Modifier.testTag("forgot_password_button")
                                ) {
                                    Text("Recover account via email")
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { viewModel.signIn(identifier, password) },
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_submit_button")
                            ) {
                                if (uiState.isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Sign In")
                                }
                            }
                        }

                        AuthFlowStep.SIGN_UP -> {
                            var username by remember { mutableStateOf("") }
                            var email by remember { mutableStateOf("") }
                            var password by remember { mutableStateOf("") }

                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Username (required)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_username_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email (required — verified via link)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_email_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password (6+ chars)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_password_input")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Email verification via Supabase confirmation link is required for all accounts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.createAccount(username, email, password) },
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_submit_button")
                            ) {
                                if (uiState.isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Create Account")
                                }
                            }
                        }

                        AuthFlowStep.VERIFY_EMAIL_LINK -> {
                            Icon(
                                imageVector = Icons.Rounded.MarkEmailRead,
                                contentDescription = "Verify email link",
                                tint = glass.accentPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "We sent a confirmation link to ${uiState.pendingVerificationEmail}. Open your email and tap the verification link provided by Supabase to activate your account.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { viewModel.completeVerificationAfterLinkClick() },
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verify_link_clicked_button")
                            ) {
                                if (uiState.isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("I Verified My Email — Sign In")
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = { viewModel.resendVerificationLink() },
                                    modifier = Modifier.testTag("resend_verification_link_button")
                                ) {
                                    Text("Resend Link")
                                }
                                TextButton(onClick = { viewModel.setAuthStep(AuthFlowStep.SIGN_IN) }) {
                                    Text("Back to Sign In")
                                }
                            }
                        }

                        AuthFlowStep.RECOVER_SEND -> {
                            var recoveryId by remember { mutableStateOf("") }
                            Text(
                                text = "Enter your verified email or username to receive a password recovery link.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = recoveryId,
                                onValueChange = { recoveryId = it },
                                label = { Text("Email or Username") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_identifier_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.sendRecoveryLink(recoveryId) },
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("send_recovery_link_button")
                            ) {
                                if (uiState.isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Send Recovery Link")
                                }
                            }
                            TextButton(onClick = { viewModel.setAuthStep(AuthFlowStep.SIGN_IN) }) {
                                Text("Back to Sign In")
                            }
                        }

                        AuthFlowStep.RECOVER_SET_PASSWORD -> {
                            var newPassword by remember { mutableStateOf("") }
                            Text(
                                text = "Email link verified! Enter a new password (6+ characters) to complete account recovery.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("New Password (6+ chars)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_new_password_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.resetPasswordAfterRecoveryLink(newPassword) },
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_reset_submit_button")
                            ) {
                                if (uiState.isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Save New Password")
                                }
                            }
                            TextButton(onClick = { viewModel.setAuthStep(AuthFlowStep.SIGN_IN) }) {
                                Text("Cancel")
                            }
                        }
                    }

                    if (uiState.statusMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = uiState.statusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isError) glass.witherCoral else glass.accentPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                DevelopedByFooter()
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_auth_modal_button")
                ) {
                    Text("Close")
                }
            }
        }
    }
}
