package com.tuition.feemanager.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuition.feemanager.logic.FeeState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Priority order for sorting: most urgent first
private val STATE_ORDER = mapOf(
    FeeState.OVERDUE  to 0,
    FeeState.DUE      to 1,
    FeeState.UPCOMING to 2,
    FeeState.PAID     to 3,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentListScreen(
    rows: List<StudentRow>,
    onAddClick: () -> Unit,
    onStudentClick: (StudentRow) -> Unit
) {
    val sorted       = remember(rows) { rows.sortedBy { STATE_ORDER[it.status.state] ?: 99 } }
    val overdueCount = rows.count { it.status.state == FeeState.OVERDUE }
    val paidCount    = rows.count { it.status.state == FeeState.PAID }

    // Financial totals for current month
    // totalExpected = all students' monthly fees (what should be collected each month)
    val totalExpected  = rows.sumOf { it.student.monthlyFee }
    val totalCollected = rows.filter { it.status.state == FeeState.PAID }
        .sumOf { it.student.monthlyFee }
    val totalPending   = totalExpected - totalCollected

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Tuition Fee Manager",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Student") }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (rows.isEmpty()) {
                EmptyState(onAddClick)
            } else {
                // ── Financial Summary Banner ───────────────────────────────
                FinancialSummaryBanner(
                    totalExpected  = totalExpected,
                    totalCollected = totalCollected,
                    totalPending   = totalPending
                )

                // ── Student Count Stats ────────────────────────────────────
                StudentStatBar(total = rows.size, overdue = overdueCount, paid = paidCount)

                // ── Student List ───────────────────────────────────────────
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(sorted, key = { it.student.id }) { row ->
                        StudentRowCard(row, onClick = { onStudentClick(row) })
                    }
                }
            }
        }
    }
}

// ─── Financial Summary Banner ─────────────────────────────────────────────────

@Composable
private fun FinancialSummaryBanner(
    totalExpected: Double,
    totalCollected: Double,
    totalPending: Double
) {
    val monthLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    val collectedPct = if (totalExpected > 0) (totalCollected / totalExpected).toFloat() else 0f

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1565C0), Color(0xFF0288D1))
                )
            )
            .padding(20.dp)
    ) {
        Column {
            // Month label
            Text(
                monthLabel,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f)
            )
            Spacer(Modifier.height(4.dp))

            // Expected total
            Text(
                "Rs. ${"%.0f".format(totalExpected)}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 28.sp
            )
            Text(
                "Total Expected This Month",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.75f)
            )

            Spacer(Modifier.height(16.dp))

            // Progress bar
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(collectedPct)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF69F0AE))
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "${"%.0f".format(collectedPct * 100)}% collected",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f)
            )

            Spacer(Modifier.height(14.dp))

            // Collected vs Pending row
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                FinanceStat(
                    label = "Collected",
                    value = "Rs. ${"%.0f".format(totalCollected)}",
                    valueColor = Color(0xFF69F0AE)
                )
                FinanceStat(
                    label = "Pending",
                    value = "Rs. ${"%.0f".format(totalPending)}",
                    valueColor = if (totalPending > 0) Color(0xFFFFAB40) else Color(0xFF69F0AE),
                    align = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun FinanceStat(
    label: String,
    value: String,
    valueColor: Color,
    align: TextAlign = TextAlign.Start
) {
    Column(horizontalAlignment = if (align == TextAlign.End) Alignment.End else Alignment.Start) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = align
        )
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            textAlign = align
        )
    }
}

// ─── Student Count Stats ──────────────────────────────────────────────────────

@Composable
private fun StudentStatBar(total: Int, overdue: Int, paid: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SummaryStat(
                icon = Icons.Default.Groups,
                label = "Students",
                value = "$total",
                color = MaterialTheme.colorScheme.primary
            )
            SummaryStat(
                icon = Icons.Default.Warning,
                label = "Delayed",
                value = "$overdue",
                color = if (overdue > 0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
            )
            SummaryStat(
                icon = Icons.Default.CheckCircle,
                label = "Paid",
                value = "$paid",
                color = Color(0xFF2E7D32)
            )
        }
    }
}

@Composable
private fun SummaryStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ─── Empty State ──────────────────────────────────────────────────────────────

@Composable
private fun EmptyState(onAddClick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Outlined.PersonOff,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "No students yet",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Add your first student to start tracking\ntuition fees and payments.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAddClick) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add Student")
        }
    }
}

// ─── Row Card ─────────────────────────────────────────────────────────────────

@Composable
private fun StudentRowCard(row: StudentRow, onClick: () -> Unit) {
    val (label, chipColor) = when (row.status.state) {
        FeeState.PAID     -> "Paid"                               to Color(0xFF2E7D32)
        FeeState.DUE      -> "Due"                                to Color(0xFFF57C00)
        FeeState.OVERDUE  -> "Delay · ${row.status.daysOverdue}d"   to MaterialTheme.colorScheme.error
        FeeState.UPCOMING -> "Upcoming"                           to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val animatedColor by animateColorAsState(
        targetValue = chipColor,
        animationSpec = tween(300),
        label = "chipColor"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(row.student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Rs. ${row.student.monthlyFee}/month  ·  ${row.status.cycleRangeText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            SuggestionChip(
                onClick = {},
                label = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = animatedColor,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                border = SuggestionChipDefaults.suggestionChipBorder(
                    enabled = true,
                    borderColor = animatedColor.copy(alpha = 0.4f)
                )
            )
        }
    }
}
