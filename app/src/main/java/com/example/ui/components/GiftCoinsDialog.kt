package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLyserGlassColors

@Composable
fun GiftCoinsDialog(
    suggestedUsernames: List<String> = emptyList(),
    onSendGift: (recipient: String, amount: Int, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLyserGlassColors.current
    var recipient by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("250") }
    var note by remember { mutableStateOf("Keep up the great focus!") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CardGiftcard,
                contentDescription = "Gift coins",
                tint = glass.coinGold
            )
        },
        title = { Text("Gift Focus Coins (Owner)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AllInclusive,
                        contentDescription = "Infinite owner balance",
                        tint = glass.coinGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Your Owner balance is infinite. Gift coins to any synced user by username or email.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary
                    )
                }

                if (suggestedUsernames.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedUsernames.distinct().forEach { uname ->
                            GlassPill(
                                selected = recipient.equals(uname, ignoreCase = true),
                                onClick = { recipient = uname }
                            ) {
                                Text(
                                    text = uname,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.textPrimary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient username or email") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_recipient_input")
                )

                val presets = listOf(50, 100, 250, 500, 1000)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = amountText == preset.toString()
                        GlassPill(
                            selected = selected,
                            onClick = { amountText = preset.toString() },
                            modifier = Modifier.testTag("gift_preset_$preset")
                        ) {
                            Text(
                                text = "+$preset",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) glass.accentPrimary else glass.textSecondary
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw -> amountText = raw.filter { it.isDigit() }.take(6) },
                    label = { Text("Coin amount (1 – 100,000)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_amount_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Gift message (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_note_input")
                )
            }
        },
        confirmButton = {
            val parsedAmount = amountText.toIntOrNull() ?: 0
            Button(
                onClick = {
                    if (recipient.isNotBlank() && parsedAmount in 1..100_000) {
                        onSendGift(recipient.trim(), parsedAmount, note.trim())
                        onDismiss()
                    }
                },
                enabled = recipient.isNotBlank() && parsedAmount in 1..100_000,
                colors = ButtonDefaults.buttonColors(containerColor = glass.coinGold),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_send_gift_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = "Send gift",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send Coins")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
