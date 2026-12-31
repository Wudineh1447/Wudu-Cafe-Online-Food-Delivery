package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminUserRecord
import com.example.data.model.CafeEmployee
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.EmployeeRole
import com.example.data.model.UserProfile
import com.example.data.remote.WuduCafeRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.formatEtb
import com.example.ui.state.UiState
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TerracottaPrimary

@Composable
fun OwnerStaffAndAdminsScreen(
    employeesState: UiState<List<CafeEmployee>>,
    adminsState: UiState<List<AdminUserRecord>>,
    ridersState: UiState<List<DeliveryPersonnel>>,
    customersState: UiState<List<UserProfile>>,
    isSubmitting: Boolean,
    onSaveEmployee: (String?, String, EmployeeRole, String, Double, Boolean, String, () -> Unit) -> Unit,
    onToggleEmployeeActive: (CafeEmployee) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onHireAdmin: (String, String, String, () -> Unit) -> Unit,
    onRevokeAdmin: (String) -> Unit,
    onToggleRiderApproved: (DeliveryPersonnel) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Employees, 1 = Admins, 2 = Riders

    var showEmployeeDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<CafeEmployee?>(null) }
    var deleteEmployeeTarget by remember { mutableStateOf<CafeEmployee?>(null) }

    var showHireAdminDialog by remember { mutableStateOf(false) }
    var revokeAdminTarget by remember { mutableStateOf<AdminUserRecord?>(null) }

    val employees = (employeesState as? UiState.Success)?.data.orEmpty()
    val admins = (adminsState as? UiState.Success)?.data.orEmpty()
    val riders = (ridersState as? UiState.Success)?.data.orEmpty()
    val registeredUsers = (customersState as? UiState.Success)?.data.orEmpty()

    val activeEmployees = remember(employees) { employees.count { it.active } }
    val totalMonthlyPayroll = remember(employees) {
        employees.filter { it.active }.sumOf { it.monthlySalaryEtb }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                label = { Text("Employees ($activeEmployees/${employees.size})") },
                modifier = Modifier.testTag("owner_staff_tab_employees")
            )
            FilterChip(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                label = { Text("Admins (${admins.size})") },
                modifier = Modifier.testTag("owner_staff_tab_admins")
            )
            FilterChip(
                selected = selectedSection == 2,
                onClick = { selectedSection = 2 },
                label = { Text("Riders (${riders.size})") },
                modifier = Modifier.testTag("owner_staff_tab_riders")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedSection) {
                0 -> {
                    item {
                        Surface(
                            color = SaffronGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Staff Count & Monthly Payroll",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$activeEmployees Active Employees",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronGold
                                )
                                Text(
                                    text = "Total roster: ${employees.size} • Monthly payroll: ${formatEtb(totalMonthlyPayroll)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        editingEmployee = null
                                        showEmployeeDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("owner_add_employee_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Employee", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (employees.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Group,
                                title = "No employees recorded yet",
                                subtitle = "Add baristas, chefs, waiters, cashiers, and cleaners to track headcount and payroll."
                            )
                        }
                    } else {
                        items(employees, key = { it.id }) { emp ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (emp.active) MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    else CrimsonError.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = emp.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(emp.parsedRole().label)
                                                    if (emp.phone.isNotBlank()) {
                                                        append(" • ")
                                                        append(emp.phone)
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${formatEtb(emp.monthlySalaryEtb)}/mo",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (emp.active) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (emp.notes.isNotBlank()) {
                                        Text(
                                            text = emp.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (emp.active) "Active" else "Inactive",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (emp.active) SageSuccess else CrimsonError
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Switch(
                                                checked = emp.active,
                                                onCheckedChange = { onToggleEmployeeActive(emp) }
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                editingEmployee = emp
                                                showEmployeeDialog = true
                                            }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit employee")
                                            }
                                            IconButton(onClick = { deleteEmployeeTarget = emp }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete employee",
                                                    tint = CrimsonError
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Surface(
                            color = AdminIndigo.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, AdminIndigo.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Admin Access Control",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${admins.size} Assigned Admin(s)",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Only you (Owner) can hire or revoke cafe Admins. Primary admin (${WuduCafeRepository.BOOTSTRAPPED_ADMIN_EMAIL}) also retains system-level access.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { showHireAdminDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("owner_hire_admin_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hire Admin", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (admins.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Verified,
                                title = "No additional admins yet",
                                subtitle = "Tap Hire Admin to grant Admin Portal access to a trusted staff member's Google account."
                            )
                        }
                    } else {
                        items(admins, key = { it.id }) { admin ->
                            val isPrimary = admin.email.equals(WuduCafeRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = AdminIndigo,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = admin.displayName.ifBlank { "Cafe Admin" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = admin.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (isPrimary) "Primary Admin • UID: ${admin.adminId.ifBlank { admin.id }}"
                                            else "UID: ${admin.adminId.ifBlank { admin.id }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!isPrimary) {
                                        OutlinedButton(
                                            onClick = { revokeAdminTarget = admin },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Revoke", color = CrimsonError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (riders.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.DeliveryDining,
                                title = "No riders registered yet",
                                subtitle = "Riders added from Admin Menu & Fleet appear here for Owner oversight."
                            )
                        }
                    } else {
                        items(riders, key = { it.riderId }) { rider ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = rider.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${rider.parsedVehicle().label} • ${rider.phone}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${rider.parsedDuty().label} • ${rider.totalCompletedDeliveries} deliveries completed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RiderTeal
                                        )
                                    }
                                    Switch(
                                        checked = rider.approved,
                                        onCheckedChange = { onToggleRiderApproved(rider) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEmployeeDialog) {
        EmployeeEditorDialog(
            initial = editingEmployee,
            isSubmitting = isSubmitting,
            onDismiss = { showEmployeeDialog = false },
            onSave = { name, role, phone, salary, active, notes ->
                onSaveEmployee(editingEmployee?.id, name, role, phone, salary, active, notes) {
                    showEmployeeDialog = false
                }
            }
        )
    }

    if (showHireAdminDialog) {
        HireAdminDialog(
            registeredUsers = registeredUsers,
            existingAdminIds = admins.map { it.adminId.ifBlank { it.id } }.toSet(),
            isSubmitting = isSubmitting,
            onDismiss = { showHireAdminDialog = false },
            onHire = { uid, email, name ->
                onHireAdmin(uid, email, name) {
                    showHireAdminDialog = false
                }
            }
        )
    }

    deleteEmployeeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteEmployeeTarget = null },
            title = { Text("Remove Employee?") },
            text = { Text("Remove ${target.name} (${target.parsedRole().label}) from the employee roster?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEmployee(target.id)
                        deleteEmployeeTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deleteEmployeeTarget = null }) { Text("Cancel") }
            }
        )
    }

    revokeAdminTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { revokeAdminTarget = null },
            title = { Text("Revoke Admin Access?") },
            text = { Text("Remove Admin privileges from ${target.displayName.ifBlank { target.email }}? Their account will revert to Customer.") },
            confirmButton = {
                Button(
                    onClick = {
                        onRevokeAdmin(target.adminId.ifBlank { target.id })
                        revokeAdminTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) { Text("Revoke") }
            },
            dismissButton = {
                TextButton(onClick = { revokeAdminTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EmployeeEditorDialog(
    initial: CafeEmployee?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, EmployeeRole, String, Double, Boolean, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var role by remember { mutableStateOf(initial?.parsedRole() ?: EmployeeRole.BARISTA) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var salaryText by remember { mutableStateOf(initial?.monthlySalaryEtb?.takeIf { it > 0 }?.let { it.toLong().toString() }.orEmpty()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Employee" else "Edit Employee") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Role", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EmployeeRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = salaryText,
                    onValueChange = { salaryText = it; errorMsg = null },
                    label = { Text("Monthly Salary (ETB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Currently Active", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Shift / Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = CrimsonError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val salary = salaryText.trim().ifEmpty { "0" }.toDoubleOrNull()
                    if (name.trim().isEmpty()) {
                        errorMsg = "Employee name is required."
                    } else if (salary == null || salary < 0.0) {
                        errorMsg = "Enter a valid monthly salary."
                    } else {
                        onSave(name.trim(), role, phone.trim(), salary, active, notes.trim())
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun HireAdminDialog(
    registeredUsers: List<UserProfile>,
    existingAdminIds: Set<String>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onHire: (String, String, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filteredUsers = remember(registeredUsers, search, existingAdminIds) {
        val q = search.trim().lowercase()
        registeredUsers
            .filter {
                val resolvedId = it.userId.ifBlank { it.id }
                resolvedId.isNotBlank() && resolvedId !in existingAdminIds
            }
            .filter {
                q.isEmpty() ||
                    it.displayName.lowercase().contains(q) ||
                    it.email.lowercase().contains(q) ||
                    it.phone.contains(q)
            }
            .take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hire Cafe Admin") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Pick a registered user below or enter their Account ID, Gmail, and Name:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (registeredUsers.isNotEmpty()) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search registered users") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    filteredUsers.forEach { user ->
                        val resolvedId = user.userId.ifBlank { user.id }
                        Surface(
                            color = if (uid == resolvedId) AdminIndigo.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    uid = resolvedId
                                    email = user.email
                                    displayName = user.displayName.ifBlank { user.email.substringBefore('@') }
                                    errorMsg = null
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = user.displayName.ifBlank { "Wudu User" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${user.email} • ${resolvedId.take(10)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it; errorMsg = null },
                    label = { Text("User Account ID (UID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = { Text("Gmail / Email Address") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorMsg = null },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = CrimsonError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White),
                onClick = {
                    val cleanUid = uid.trim()
                    val cleanEmail = email.trim()
                    val cleanName = displayName.trim()
                    when {
                        !cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) ->
                            errorMsg = "Select a user or enter a valid Account ID."
                        !cleanEmail.contains("@") ->
                            errorMsg = "Enter a valid Gmail address."
                        cleanName.isEmpty() ->
                            errorMsg = "Enter the admin's display name."
                        else -> onHire(cleanUid, cleanEmail, cleanName)
                    }
                }
            ) { Text("Hire Admin") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
