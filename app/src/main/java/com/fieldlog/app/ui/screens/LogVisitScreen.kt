package com.fieldlog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.fieldlog.app.R
import com.fieldlog.app.data.Outcomes
import com.fieldlog.app.ui.FieldStatusColors
import com.fieldlog.app.ui.components.BottomActionBar
import com.fieldlog.app.ui.components.outcomeVisuals
import com.fieldlog.app.ui.state.LogVisitUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogVisitScreen(
    state: LogVisitUiState,
    onBack: () -> Unit,
    onShopChange: (String) -> Unit,
    onOutcomeChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val selectedVisual = outcomeVisuals(state.outcome)

    Column(modifier.fillMaxSize()) {
        // Pinned top bar so back navigation is always accessible even when the keyboard is open.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onBack,
                enabled = !state.isSaving,
            ) {
                Text("‹  Today's visits", style = MaterialTheme.typography.labelLarge)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Log a visit",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "Record shop details now. They stay safe on this device.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OutlinedTextField(
                        value = state.shopName,
                        onValueChange = onShopChange,
                        label = { Text("Shop name *") },
                        placeholder = { Text("e.g. Green Valley Stores") },
                        supportingText = if (state.shopHasError) {
                            { Text(state.errorMessage ?: "Enter the shop name.") }
                        } else {
                            { Text("Required") }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !state.isSaving,
                        isError = state.shopHasError,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focus.moveFocus(FocusDirection.Down) },
                        ),
                    )

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { if (!state.isSaving) expanded = it },
                    ) {
                        OutlinedTextField(
                            value = state.outcome,
                            onValueChange = {},
                            readOnly = true,
                            enabled = !state.isSaving,
                            label = { Text("Outcome") },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(selectedVisual.dot),
                                )
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Outcomes.all.forEach { option ->
                                val itemVisual = outcomeVisuals(option)
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(itemVisual.dot),
                                            )
                                            Text(
                                                option,
                                                fontWeight = if (option == state.outcome) {
                                                    FontWeight.SemiBold
                                                } else {
                                                    FontWeight.Normal
                                                },
                                            )
                                        }
                                    },
                                    onClick = {
                                        onOutcomeChange(option)
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.note,
                        onValueChange = onNoteChange,
                        label = { Text("Note (optional)") },
                        placeholder = { Text("Stock levels, owner feedback, next visit time…") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isSaving,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default,
                        ),
                    )
                }
            }

            if (state.errorMessage != null && !state.shopHasError) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Text(
                        state.errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = FieldStatusColors.subtleInfoBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clock),
                        contentDescription = null,
                        tint = FieldStatusColors.subtleInfoFg,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "Saved to this phone first. Sync runs automatically once you have signal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FieldStatusColors.subtleInfoFg,
                    )
                }
            }
        }

        // Pinned Save CTA so it stays reachable right above the keyboard on smaller screens.
        BottomActionBar(
            label = "Save visit",
            loading = state.isSaving,
            loadingLabel = "Saving…",
            onClick = {
                focus.clearFocus()
                onSave()
            },
        )
    }
}
