package com.tuition.feemanager.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStudentScreen(
    onSave: (name: String, phone: String?, joiningDate: LocalDate, monthlyFee: Double, gracePeriodDays: Int) -> Unit,
    onCancel: () -> Unit
) {
    var name           by remember { mutableStateOf("") }
    var phone          by remember { mutableStateOf("") }
    var fee            by remember { mutableStateOf("") }
    var grace          by remember { mutableStateOf("5") }
    var joiningDateText by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)) }

    // Validation flags (shown only after first Save attempt)
    var submitted      by remember { mutableStateOf(false) }
    val nameError      = submitted && name.isBlank()
    val feeError       = submitted && (fee.toDoubleOrNull() == null || fee.toDoubleOrNull()!! <= 0)
    val dateError      = submitted && runCatching { LocalDate.parse(joiningDateText) }.isFailure

    val focusManager  = LocalFocusManager.current
    val scrollState   = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Student", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .imePadding()                      // shifts content above keyboard
                .verticalScroll(scrollState)        // allows scrolling when keyboard is up
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Student Name ─────────────────────────────────────────────────
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Student name *") },
                modifier = Modifier.fillMaxWidth(),
                isError = nameError,
                supportingText = if (nameError) ({ Text("Name is required") }) else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            // ── Phone ────────────────────────────────────────────────────────
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            // ── Joining Date ─────────────────────────────────────────────────
            OutlinedTextField(
                value = joiningDateText,
                onValueChange = { joiningDateText = it },
                label = { Text("Joining date (YYYY-MM-DD) *") },
                modifier = Modifier.fillMaxWidth(),
                isError = dateError,
                supportingText = if (dateError) ({ Text("Enter a valid date, e.g. 2026-01-15") }) else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            // ── Monthly Fee ──────────────────────────────────────────────────
            OutlinedTextField(
                value = fee,
                onValueChange = { fee = it },
                label = { Text("Monthly fee (Rs.) *") },
                modifier = Modifier.fillMaxWidth(),
                isError = feeError,
                supportingText = if (feeError) ({ Text("Enter a valid fee amount") }) else null,
                prefix = { Text("Rs.") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            // ── Grace Period ─────────────────────────────────────────────────
            OutlinedTextField(
                value = grace,
                onValueChange = { grace = it.filter { c -> c.isDigit() } },
                label = { Text("Grace period (days)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                suffix = { Text("days") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                )
            )

            Spacer(Modifier.height(4.dp))

            // ── Save Button ──────────────────────────────────────────────────
            Button(
                onClick = {
                    submitted = true
                    val joiningDate = runCatching { LocalDate.parse(joiningDateText) }.getOrNull()
                    val monthlyFee  = fee.toDoubleOrNull()
                    if (name.isNotBlank() && joiningDate != null && monthlyFee != null && monthlyFee > 0) {
                        onSave(
                            name.trim(),
                            phone.trim().ifBlank { null },
                            joiningDate,
                            monthlyFee,
                            grace.toIntOrNull() ?: 5
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Student")
            }

            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel")
            }

            // Extra bottom padding so the Save button stays above the nav bar
            Spacer(Modifier.height(16.dp))
        }
    }
}
