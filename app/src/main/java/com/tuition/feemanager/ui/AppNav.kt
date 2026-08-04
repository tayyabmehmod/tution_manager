package com.tuition.feemanager.ui

import androidx.compose.runtime.*
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

private const val ROUTE_LIST = "list"
private const val ROUTE_ADD = "add"
private const val ROUTE_DETAIL = "detail/{studentId}"

@Composable
fun AppNavHost(viewModel: MainViewModel) {
    val navController: NavHostController = rememberNavController()
    val rows by viewModel.studentRows.collectAsState()

    NavHost(navController = navController, startDestination = ROUTE_LIST) {
        composable(ROUTE_LIST) {
            StudentListScreen(
                rows = rows,
                onAddClick = { navController.navigate(ROUTE_ADD) },
                onStudentClick = { row -> navController.navigate("detail/${row.student.id}") }
            )
        }
        composable(ROUTE_ADD) {
            AddStudentScreen(
                onSave = { name, phone, joiningDate, fee, grace ->
                    viewModel.addStudent(name, phone, joiningDate, fee, grace)
                    navController.popBackStack()
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(ROUTE_DETAIL) { backStackEntry ->
            val studentId = backStackEntry.arguments?.getString("studentId")?.toIntOrNull()
            val row = rows.find { it.student.id == studentId }
            val payments by remember(studentId) {
                if (studentId != null) viewModel.paymentsFor(studentId) else kotlinx.coroutines.flow.flowOf(emptyList())
            }.collectAsState(initial = emptyList())

            if (row != null) {
                StudentDetailScreen(
                    row = row,
                    payments = payments,
                    onMarkPaid = { cycleKey, amount -> viewModel.markPaid(row.student, cycleKey, amount) },
                    onMarkUnpaid = { cycleKey -> viewModel.markUnpaid(row.student, cycleKey) },
                    onUpdateStudent = { updated -> viewModel.updateStudent(updated) },
                    onDelete = {
                        viewModel.deleteStudent(row.student)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
