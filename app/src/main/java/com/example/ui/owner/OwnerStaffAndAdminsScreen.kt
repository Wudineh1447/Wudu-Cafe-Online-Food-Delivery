package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminUserRecord
import com.example.data.model.UserProfile
import com.example.data.remote.WuduCafeRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.state.UiState
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.CrimsonError

@Composable
fun OwnerStaffAndAdminsScreen(
    adminsState: UiState<List<AdminUserRecord>>,
    customersState: UiState<List<UserProfile>>,
    isPrimaryAdminRevoked: Boolean,
    isSubmitting: Boolean,
    onHireAdmin: (String, String, String, () -> Unit) -> Unit,
    onRevokeAdmin: (String, String) -> Unit
) {
    var showHireAdminDialog by remember { mutableStateOf(false) }
    var revokeAdminTarget by remember { mutableStateOf<AdminUserRecord?>(null) }

    val rawAdmins = (adminsState as? UiState.Success)?.data.orEmpty()
    val registeredUsers = (customersState as? UiState.Success)?.data.orEmpty()
    val admins = remember(rawAdmins, registeredUsers, isPrimaryAdminRevoked) {
        val hasPrimaryDoc = rawAdmins.any {
            it.email.equals(WuduCafeRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        }
        if (hasPrimaryDoc || isPrimaryAdminRevoked) {
            rawAdmins
        } else {
            val matchedPrimaryUser = registeredUsers.firstOrNull {
                it.email.equals(WuduCafeRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
            }
            val primaryUid = matchedPrimaryUser?.userId?.ifBlank { matchedPrimaryUser.id }.orEmpty()
                .ifBlank { "bootstrap:primary" }
            val primaryName = matchedPrimaryUser?.displayName?.takeIf { it.isNotBlank() } ?: "Primary Cafe Admin"
            listOf(
                AdminUserRecord(
                    id = primaryUid,
                    adminId = primaryUid,
                    email = WuduCafeRepository.BOOTSTRAPPED_ADMIN_EMAIL,
                    displayName = primaryName
                )
            ) + rawAdmins
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("owner_admins_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                        text = "Admin Hiring & Access Control",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${admins.size} Assigned Admin(s)",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Owner can hire and remove (fire) any Admin. Employees and Riders hired by Admins appear in your Overview.",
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
                    subtitle = "Tap Hire Admin to grant Admin Portal access to a trusted manager's Google account."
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
                        OutlinedButton(
                            onClick = { revokeAdminTarget = admin },
                            enabled = !isSubmitting,
                            border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("owner_remove_admin_button")
                        ) {
                            Text("Remove", color = CrimsonError, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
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

    revokeAdminTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { revokeAdminTarget = null },
            title = { Text("Remove Admin Access?") },
            text = { Text("Remove (fire) ${target.displayName.ifBlank { target.email }} (${target.email}) from Admin? Their account will immediately revert to Customer.") },
            confirmButton = {
                Button(
                    onClick = {
                        onRevokeAdmin(target.adminId.ifBlank { target.id }, target.email)
                        revokeAdminTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) { Text("Remove Admin") }
            },
            dismissButton = {
                TextButton(onClick = { revokeAdminTarget = null }) { Text("Cancel") }
            }
        )
    }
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
        if (q.isEmpty()) return@remember emptyList()
        registeredUsers
            .filter {
                val resolvedId = it.userId.ifBlank { it.id }
                resolvedId.isNotBlank() &&
                    resolvedId !in existingAdminIds &&
                    !it.email.equals(WuduCafeRepository.OWNER_EMAIL, ignoreCase = true)
            }
            .filter {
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
                    text = "Search by name or email, or enter their Account ID, Gmail, and Name:",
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
                    if (filteredUsers.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                    }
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
