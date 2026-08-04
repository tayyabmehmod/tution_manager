package com.tuition.feemanager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Upcoming
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tuition.feemanager.data.Payment
import com.tuition.feemanager.data.Student
import com.tuition.feemanager.logic.FeeState
import com.tuition.feemanager.logic.MonthHistory
import com.tuition.feemanager.logic.buildMonthHistory
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DISPLAY_MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy")
private val PAID_DATE_FMT     = DateTimeFormatter.ofPattern("d MMM yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    row: StudentRow,
    payments: List<Payment>,
    onMarkPaid: (cycleKey: String, amount: Double) -> Unit,
    onMarkUnpaid: (cycleKey: String) -> Unit,
    onUpdateStudent: (Student) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditStudentDialog by remember { mutableStateOf(false) }
    var showCustomMonthDialog by remember { mutableStateOf(false) }

    // Build full month-by-month history
    val monthHistory = remember(row.student, payments) {
        buildMonthHistory(row.student, payments, LocalDate.now())
    }

    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete Student?") },
            text = {
                Text(
                    "This will permanently delete ${row.student.name} and all their payment records. " +
                    "This action cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Edit Student Dialog
    if (showEditStudentDialog) {
        EditStudentDialog(
            student = row.student,
            onDismiss = { showEditStudentDialog = false },
            onConfirm = { updated ->
                showEditStudentDialog = false
                onUpdateStudent(updated)
            }
        )
    }

    // Custom Month Payment Dialog
    if (showCustomMonthDialog) {
        val initialKey = if (row.status.state == FeeState.PAID) {
            row.status.nextCycleKey ?: row.status.cycleKey
        } else {
            row.status.cycleKey
        }
        CustomMonthPaymentDialog(
            initialCycleKey = initialKey,
            monthlyFee = row.student.monthlyFee,
            onDismiss = { showCustomMonthDialog = false },
            onConfirm = { cycleKey, amount ->
                showCustomMonthDialog = false
                onMarkPaid(cycleKey, amount)
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(row.student.name, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showEditStudentDialog = true }) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit student details",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete student",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .fillMaxSize()
        ) {
            Spacer(Modifier.height(16.dp))

            // ── Status card ──────────────────────────────────────────────────
            StatusCard(row, onEditClick = { showEditStudentDialog = true })

            Spacer(Modifier.height(16.dp))

            // ── Action Buttons (Mark Paid / Next Month / Custom Month / Mark Unpaid) ──
            Column(Modifier.fillMaxWidth()) {
                if (row.status.state != FeeState.PAID) {
                    Button(
                        onClick = { onMarkPaid(row.status.cycleKey, row.student.monthlyFee) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val label = when (row.status.state) {
                            FeeState.UPCOMING -> "Pay in Advance  ·  Rs. ${row.student.monthlyFee}"
                            else              -> "Mark as Paid  ·  Rs. ${row.student.monthlyFee}"
                        }
                        Text(label)
                    }
                    Spacer(Modifier.height(8.dp))
                } else {
                    if (row.status.nextCycleKey != null && row.status.nextCycleRangeText != null) {
                        Button(
                            onClick = { onMarkPaid(row.status.nextCycleKey, row.student.monthlyFee) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pay Next Cycle (${row.status.nextCycleRangeText})  ·  Rs. ${row.student.monthlyFee}")
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = { onMarkUnpaid(row.status.cycleKey) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Text("Mark ${row.status.cycleRangeText} as Unpaid")
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Button to manually enter/select custom month payment
                OutlinedButton(
                    onClick = { showCustomMonthDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Select / Edit Custom Payment Month...")
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Payment history header ───────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Monthly History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))

            if (monthHistory.isEmpty()) {
                PaymentEmptyState()
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(monthHistory, key = { it.cycleKey }) { entry ->
                        MonthHistoryItem(
                            entry = entry,
                            monthlyFee = row.student.monthlyFee,
                            onMarkPaid = onMarkPaid,
                            onMarkUnpaid = onMarkUnpaid
                        )
                    }
                }
            }
        }
    }
}

// ─── Status Card ──────────────────────────────────────────────────────────────

@Composable
private fun StatusCard(row: StudentRow, onEditClick: () -> Unit) {
    val (stateLabel, stateColor, containerColor) = when (row.status.state) {
        FeeState.PAID     -> Triple("Paid",               Color(0xFF2E7D32), Color(0xFFE8F5E9))
        FeeState.DUE      -> Triple("Due",                Color(0xFFF57C00), Color(0xFFFFF3E0))
        FeeState.OVERDUE  -> Triple(
            "Delay · ${row.status.daysOverdue} day${if (row.status.daysOverdue != 1L) "s" else ""}",
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.errorContainer
        )
        FeeState.UPCOMING -> Triple("Upcoming",           MaterialTheme.colorScheme.onSurfaceVariant,
                                    MaterialTheme.colorScheme.surfaceVariant)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = stateColor.copy(alpha = 0.8f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(containerColor = stateColor) {
                        Text(
                            stateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = stateColor.copy(alpha = 0.2f))
            Spacer(Modifier.height(8.dp))
            DetailRow("Monthly Fee", "Rs. ${row.student.monthlyFee}")
            DetailRow("Joining Date", row.student.joiningDate.format(PAID_DATE_FMT))
            DetailRow("Current Cycle", row.status.cycleRangeText)
            DetailRow("Fee Due (Month Completion)", row.status.cycleEndDate.format(PAID_DATE_FMT))
            row.status.nextCycleRangeText?.let {
                DetailRow("Next Cycle", it)
            }
            row.student.phone?.let { DetailRow("Phone", it) }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

// ─── Dialogs ─────────────────────────────────────────────────────────────────

@Composable
private fun CustomMonthPaymentDialog(
    initialCycleKey: String,
    monthlyFee: Double,
    onDismiss: () -> Unit,
    onConfirm: (cycleKey: String, amount: Double) -> Unit
) {
    var cycleKeyText by remember { mutableStateOf(initialCycleKey) }
    var amountText by remember { mutableStateOf(monthlyFee.toString()) }
    var submitted by remember { mutableStateOf(false) }

    val cycleKeyValid = remember(cycleKeyText) {
        cycleKeyText.matches(Regex("""\d{4}-(0[1-9]|1[0-2])"""))
    }
    val amountValid = remember(amountText) {
        amountText.toDoubleOrNull()?.let { it > 0 } ?: false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select / Edit Payment Month") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Manually enter or edit the payment month (YYYY-MM) and amount.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = cycleKeyText,
                    onValueChange = { cycleKeyText = it },
                    label = { Text("Payment Month (YYYY-MM)") },
                    placeholder = { Text("e.g. 2026-08") },
                    isError = submitted && !cycleKeyValid,
                    supportingText = if (submitted && !cycleKeyValid) ({ Text("Format must be YYYY-MM (e.g. 2026-08)") }) else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount Paid (Rs.)") },
                    prefix = { Text("Rs. ") },
                    isError = submitted && !amountValid,
                    supportingText = if (submitted && !amountValid) ({ Text("Enter a valid positive amount") }) else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submitted = true
                    if (cycleKeyValid && amountValid) {
                        onConfirm(cycleKeyText.trim(), amountText.toDouble()!!)
                    }
                }
            ) { Text("Record Payment") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditStudentDialog(
    student: Student,
    onDismiss: () -> Unit,
    onConfirm: (Student) -> Unit
) {
    var name by remember { mutableStateOf(student.name) }
    var phone by remember { mutableStateOf(student.phone ?: "") }
    var joiningDateText by remember { mutableStateOf(student.joiningDate.toString()) }
    var feeText by remember { mutableStateOf(student.monthlyFee.toString()) }
    var graceText by remember { mutableStateOf(student.gracePeriodDays.toString()) }
    var submitted by remember { mutableStateOf(false) }

    val nameValid = name.isNotBlank()
    val joiningDate = runCatching { LocalDate.parse(joiningDateText) }.getOrNull()
    val fee = feeText.toDoubleOrNull()
    val grace = graceText.toIntOrNull() ?: 5

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name *") },
                    isError = submitted && !nameValid,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = joiningDateText,
                    onValueChange = { joiningDateText = it },
                    label = { Text("Joining Date (YYYY-MM-DD) *") },
                    isError = submitted && joiningDate == null,
                    supportingText = if (submitted && joiningDate == null) ({ Text("Invalid date format (e.g. 2026-07-15)") }) else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it },
                    label = { Text("Monthly Fee (Rs.) *") },
                    prefix = { Text("Rs. ") },
                    isError = submitted && (fee == null || fee <= 0),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = graceText,
                    onValueChange = { graceText = it.filter { c -> c.isDigit() } },
                    label = { Text("Grace Period (days)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submitted = true
                    if (nameValid && joiningDate != null && fee != null && fee > 0) {
                        onConfirm(
                            student.copy(
                                name = name.trim(),
                                phone = phone.trim().ifBlank { null },
                                joiningDate = joiningDate,
                                monthlyFee = fee,
                                gracePeriodDays = grace
                            )
                        )
                    }
                }
            ) { Text("Save Changes") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ─── Month History Item ───────────────────────────────────────────────────────

@Composable
private fun MonthHistoryItem(
    entry: MonthHistory,
    monthlyFee: Double,
    onMarkPaid: (cycleKey: String, amount: Double) -> Unit,
    onMarkUnpaid: (cycleKey: String) -> Unit
) {
    val (bgColor, badgeColor, badgeText, icon) = when (entry.state) {
        FeeState.PAID -> Quad(
            Color(0xFFE8F5E9),
            Color(0xFF2E7D32),
            "Paid",
            Icons.Outlined.CheckCircle
        )
        FeeState.OVERDUE -> Quad(
            Color(0xFFFFEBEE),
            Color(0xFFC62828),
            "Delay · ${entry.daysDelayed}d",
            Icons.Default.Warning
        )
        FeeState.DUE -> Quad(
            Color(0xFFFFF3E0),
            Color(0xFFF57C00),
            "Due",
            Icons.Default.Warning
        )
        FeeState.UPCOMING -> Quad(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Upcoming",
            Icons.Outlined.Upcoming
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: month label + date info
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.cycleRangeText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    if (entry.payment != null) {
                        Text(
                            "Paid on ${entry.payment.datePaid.format(PAID_DATE_FMT)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF388E3C)
                        )
                    } else if (entry.state == FeeState.UPCOMING) {
                        Text(
                            "Completes on ${entry.cycleEndDate.format(PAID_DATE_FMT)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Due since ${entry.cycleEndDate.format(PAID_DATE_FMT)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                // Right: amount + badge
                Column(horizontalAlignment = Alignment.End) {
                    if (entry.payment != null) {
                        Text(
                            "Rs. ${entry.payment.amountPaid}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeColor)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // ── Per-month Action Button ──
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = badgeColor.copy(alpha = 0.25f))
            Spacer(Modifier.height(8.dp))

            if (entry.state == FeeState.PAID) {
                OutlinedButton(
                    onClick = { onMarkUnpaid(entry.cycleKey) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Icon(
                        Icons.Outlined.Cancel,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Mark ${entry.cycleRangeText} as Unpaid",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { onMarkPaid(entry.cycleKey, monthlyFee) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = badgeColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    val actionLabel = if (entry.state == FeeState.UPCOMING) "Pay in Advance · Rs. $monthlyFee"
                    else "Mark ${entry.cycleRangeText} as Paid · Rs. $monthlyFee"
                    Text(
                        actionLabel,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

// ─── Helper ──────────────────────────────────────────────────────────────────

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

// ─── Empty State ─────────────────────────────────────────────────────────────

@Composable
private fun PaymentEmptyState() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Outlined.Receipt,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "No history yet — fee starts next month",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
