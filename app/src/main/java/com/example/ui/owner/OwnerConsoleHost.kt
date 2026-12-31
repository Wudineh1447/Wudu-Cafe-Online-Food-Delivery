package com.example.ui.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminUserRecord
import com.example.data.model.CafeEmployee
import com.example.data.model.CafeExpense
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.EmployeeRole
import com.example.data.model.ExpenseCategory
import com.example.data.model.IncomeSource
import com.example.data.model.ManualIncomeRecord
import com.example.data.model.Order
import com.example.data.model.UserProfile
import com.example.ui.auth.BiometricAvailability
import com.example.ui.components.SecurityDisplayAndUpdateSettingsCard
import com.example.ui.components.ThemeToggleCircleButton
import com.example.ui.state.UiState
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.SaffronGold
import com.example.update.AppUpdateCheckState
import com.example.update.AppUpdateInfo

private data class OwnerTabItem(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerConsoleHost(
    ownerEmail: String,
    snackbarHostState: SnackbarHostState,
    ordersState: UiState<List<Order>>,
    expensesState: UiState<List<CafeExpense>>,
    manualIncomesState: UiState<List<ManualIncomeRecord>>,
    employeesState: UiState<List<CafeEmployee>>,
    adminsState: UiState<List<AdminUserRecord>>,
    ridersState: UiState<List<DeliveryPersonnel>>,
    customersState: UiState<List<UserProfile>>,
    isSubmitting: Boolean,
    biometricEnabled: Boolean,
    biometricAvailability: BiometricAvailability,
    useSystemFont: Boolean,
    useBlackTheme: Boolean,
    updateCheckState: AppUpdateCheckState,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleSystemFont: (Boolean) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (AppUpdateInfo, Boolean) -> Unit,
    onSaveExpense: (String?, String, ExpenseCategory, Double, String, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onSaveIncome: (String?, String, IncomeSource, Double, String, () -> Unit) -> Unit,
    onDeleteIncome: (String) -> Unit,
    onSaveEmployee: (String?, String, EmployeeRole, String, Double, Boolean, String, () -> Unit) -> Unit,
    onToggleEmployeeActive: (CafeEmployee) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onHireAdmin: (String, String, String, () -> Unit) -> Unit,
    onRevokeAdmin: (String) -> Unit,
    onToggleRiderApproved: (DeliveryPersonnel) -> Unit,
    onOpenCafeView: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val customersCount = (customersState as? UiState.Success)?.data?.size ?: 0
    val tabs = remember {
        listOf(
            OwnerTabItem("Overview", Icons.Rounded.TrendingUp),
            OwnerTabItem("Finance", Icons.Rounded.Payments),
            OwnerTabItem("Staff", Icons.Rounded.Group),
            OwnerTabItem("Settings", Icons.Rounded.Settings)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        Surface(
                            onClick = onOpenCafeView,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .testTag("owner_open_cafe_view_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = "Open cafe view",
                                    tint = SaffronGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Cafe",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Wudu Cafe",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Owner Console",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronGold,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    },
                    actions = {
                        ThemeToggleCircleButton(
                            isBlackTheme = useBlackTheme,
                            onToggle = { onToggleTheme(!useBlackTheme) }
                        )
                        IconButton(
                            onClick = { showSignOutConfirm = true },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("owner_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        0 -> OwnerDashboardScreen(
                            ordersState = ordersState,
                            expensesState = expensesState,
                            manualIncomesState = manualIncomesState,
                            employeesState = employeesState,
                            adminsState = adminsState,
                            ridersState = ridersState,
                            customersCount = customersCount,
                            onOpenFinance = { selectedTab = 1 },
                            onOpenStaff = { selectedTab = 2 }
                        )
                        1 -> OwnerFinanceScreen(
                            expensesState = expensesState,
                            manualIncomesState = manualIncomesState,
                            ordersState = ordersState,
                            isSubmitting = isSubmitting,
                            onSaveExpense = onSaveExpense,
                            onDeleteExpense = onDeleteExpense,
                            onSaveIncome = onSaveIncome,
                            onDeleteIncome = onDeleteIncome
                        )
                        2 -> OwnerStaffAndAdminsScreen(
                            employeesState = employeesState,
                            adminsState = adminsState,
                            ridersState = ridersState,
                            customersState = customersState,
                            isSubmitting = isSubmitting,
                            onSaveEmployee = onSaveEmployee,
                            onToggleEmployeeActive = onToggleEmployeeActive,
                            onDeleteEmployee = onDeleteEmployee,
                            onHireAdmin = onHireAdmin,
                            onRevokeAdmin = onRevokeAdmin,
                            onToggleRiderApproved = onToggleRiderApproved
                        )
                        else -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Surface(
                                    color = SaffronGold.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Verified owner security",
                                            tint = SaffronGold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Private Owner Access Active",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Verified account: $ownerEmail. This console is invisible to Customers, Riders, and regular Admins.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                SecurityDisplayAndUpdateSettingsCard(
                                    title = "Owner Settings • Security, Theme & Updates",
                                    portalLabel = "Owner Console",
                                    biometricEnabled = biometricEnabled,
                                    biometricAvailability = biometricAvailability,
                                    useSystemFont = useSystemFont,
                                    showThemeToggle = true,
                                    useBlackTheme = useBlackTheme,
                                    updateCheckState = updateCheckState,
                                    onToggleBiometric = onToggleBiometric,
                                    onToggleSystemFont = onToggleSystemFont,
                                    onToggleTheme = onToggleTheme,
                                    onCheckForUpdates = onCheckForUpdates,
                                    onDownloadUpdate = onDownloadUpdate
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out?") },
            text = { Text("Sign out of Wudu Cafe Owner Console on this device?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
