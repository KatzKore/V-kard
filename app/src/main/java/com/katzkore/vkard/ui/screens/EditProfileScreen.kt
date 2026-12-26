package com.katzkore.vkard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.katzkore.vkard.domain.model.EmailType
import com.katzkore.vkard.domain.model.PhoneType
import com.katzkore.vkard.ui.components.AppCreditFooter
import com.katzkore.vkard.ui.viewmodel.VKardUiState
import com.katzkore.vkard.ui.viewmodel.VKardViewModel

/**
 * Full vCard contact editor covering identity, multi-phone/email, socials, address, and field privacy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    state: VKardUiState,
    viewModel: VKardViewModel,
    onPickAvatar: () -> Unit,
    onPickCompanyLogo: () -> Unit,
    onImportVcf: () -> Unit,
    onExportVcf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    val vis = profile.visibility

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Edit Card Info",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Media & Backup Quick Actions
        SectionCard(title = "Photos & .VCF Backup") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickAvatar,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (profile.avatarPath == null) "Add Photo" else "Change Photo")
                }
                if (profile.avatarPath != null) {
                    TextButton(onClick = viewModel::clearAvatar) {
                        Text("Remove")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickCompanyLogo,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (profile.companyLogoPath == null) "Brand Logo" else "Change Logo")
                }
                if (profile.companyLogoPath != null) {
                    TextButton(onClick = viewModel::clearCompanyLogo) {
                        Text("Remove")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onImportVcf,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import .VCF")
                }
                OutlinedButton(
                    onClick = onExportVcf,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export .VCF")
                }
            }
        }

        // Identity
        SectionCard(title = "Identity & Role") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactField(
                    value = profile.name.prefix,
                    label = "Prefix",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(name = it.name.copy(prefix = v)) }
                    },
                    modifier = Modifier.weight(0.35f)
                )
                CompactField(
                    value = profile.name.firstName,
                    label = "First Name",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(name = it.name.copy(firstName = v)) }
                    },
                    modifier = Modifier.weight(0.65f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactField(
                    value = profile.name.middleName,
                    label = "Middle",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(name = it.name.copy(middleName = v)) }
                    },
                    modifier = Modifier.weight(0.45f)
                )
                CompactField(
                    value = profile.name.lastName,
                    label = "Last Name",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(name = it.name.copy(lastName = v)) }
                    },
                    modifier = Modifier.weight(0.55f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactField(
                    value = profile.name.suffix,
                    label = "Suffix",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(name = it.name.copy(suffix = v)) }
                    },
                    modifier = Modifier.weight(0.4f)
                )
                CompactField(
                    value = profile.name.nickname,
                    label = "Nickname",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(name = it.name.copy(nickname = v)) }
                    },
                    modifier = Modifier.weight(0.6f)
                )
            }

            CompactField(
                value = profile.title,
                label = "Job Title / Role",
                onValueChange = { v -> viewModel.updateProfile { it.copy(title = v) } }
            )
            CompactField(
                value = profile.company,
                label = "Company / Organization",
                onValueChange = { v -> viewModel.updateProfile { it.copy(company = v) } }
            )
            CompactField(
                value = profile.department,
                label = "Department",
                onValueChange = { v -> viewModel.updateProfile { it.copy(department = v) } }
            )
        }

        // Phones
        SectionCard(
            title = "Phone Numbers",
            trailing = {
                TextButton(onClick = viewModel::addPhone) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Add")
                }
            }
        ) {
            profile.phones.forEach { phone ->
                key(phone.id) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactField(
                                value = phone.number,
                                label = "${phone.type.displayLabel} Phone",
                                keyboardType = KeyboardType.Phone,
                                onValueChange = { v ->
                                    viewModel.updatePhone(phone.id) { it.copy(number = v) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = phone.enabled,
                                onCheckedChange = { checked ->
                                    viewModel.updatePhone(phone.id) { it.copy(enabled = checked) }
                                }
                            )
                            IconButton(onClick = { viewModel.removePhone(phone.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove phone")
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PhoneType.entries.forEach { type ->
                                FilterChip(
                                    selected = phone.type == type,
                                    onClick = {
                                        viewModel.updatePhone(phone.id) { it.copy(type = type) }
                                    },
                                    label = { Text(type.displayLabel) }
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "+91" to "India (+91)",
                                "+1" to "US (+1)",
                                "+44" to "UK (+44)",
                                "+971" to "UAE (+971)",
                                "+65" to "SG (+65)"
                            ).forEach { (code, label) ->
                                val hasCode = phone.number.trim().startsWith(code)
                                FilterChip(
                                    selected = hasCode,
                                    onClick = {
                                        viewModel.updatePhone(phone.id) { entry ->
                                            entry.copy(number = applyCountryCode(entry.number, code))
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Emails & Website
        SectionCard(
            title = "Emails & Website",
            trailing = {
                TextButton(onClick = viewModel::addEmail) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Add")
                }
            }
        ) {
            profile.emails.forEach { email ->
                key(email.id) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactField(
                                value = email.address,
                                label = "${email.type.displayLabel} Email",
                                keyboardType = KeyboardType.Email,
                                onValueChange = { v ->
                                    viewModel.updateEmail(email.id) { it.copy(address = v) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = email.enabled,
                                onCheckedChange = { checked ->
                                    viewModel.updateEmail(email.id) { it.copy(enabled = checked) }
                                }
                            )
                            IconButton(onClick = { viewModel.removeEmail(email.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove email")
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EmailType.entries.forEach { type ->
                                FilterChip(
                                    selected = email.type == type,
                                    onClick = {
                                        viewModel.updateEmail(email.id) { it.copy(type = type) }
                                    },
                                    label = { Text(type.displayLabel) }
                                )
                            }
                        }
                    }
                }
            }

            CompactField(
                value = profile.website,
                label = "Website URL",
                keyboardType = KeyboardType.Uri,
                onValueChange = { v -> viewModel.updateProfile { it.copy(website = v) } }
            )
        }

        // Social Links
        SectionCard(title = "Social Links") {
            CompactField(
                value = profile.socials.linkedin,
                label = "LinkedIn URL or handle",
                onValueChange = { v ->
                    viewModel.updateProfile { it.copy(socials = it.socials.copy(linkedin = v)) }
                }
            )
            CompactField(
                value = profile.socials.github,
                label = "GitHub URL or username",
                onValueChange = { v ->
                    viewModel.updateProfile { it.copy(socials = it.socials.copy(github = v)) }
                }
            )
            CompactField(
                value = profile.socials.xTwitter,
                label = "X / Twitter URL or handle",
                onValueChange = { v ->
                    viewModel.updateProfile { it.copy(socials = it.socials.copy(xTwitter = v)) }
                }
            )
            CompactField(
                value = profile.socials.instagram,
                label = "Instagram URL or handle",
                onValueChange = { v ->
                    viewModel.updateProfile { it.copy(socials = it.socials.copy(instagram = v)) }
                }
            )
            CompactField(
                value = profile.socials.whatsapp,
                label = "WhatsApp Number or wa.me link",
                onValueChange = { v ->
                    viewModel.updateProfile { it.copy(socials = it.socials.copy(whatsapp = v)) }
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactField(
                    value = profile.socials.customLabel,
                    label = "Custom Label",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(socials = it.socials.copy(customLabel = v)) }
                    },
                    modifier = Modifier.weight(0.4f)
                )
                CompactField(
                    value = profile.socials.customUrl,
                    label = "Custom URL",
                    keyboardType = KeyboardType.Uri,
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(socials = it.socials.copy(customUrl = v)) }
                    },
                    modifier = Modifier.weight(0.6f)
                )
            }
        }

        // Address, Birthday & Note
        SectionCard(title = "Address, Birthday & Bio") {
            CompactField(
                value = profile.address.street,
                label = "Street Address",
                onValueChange = { v ->
                    viewModel.updateProfile { it.copy(address = it.address.copy(street = v)) }
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactField(
                    value = profile.address.city,
                    label = "City",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(address = it.address.copy(city = v)) }
                    },
                    modifier = Modifier.weight(0.55f)
                )
                CompactField(
                    value = profile.address.state,
                    label = "State",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(address = it.address.copy(state = v)) }
                    },
                    modifier = Modifier.weight(0.45f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactField(
                    value = profile.address.postalCode,
                    label = "Postal Code",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(address = it.address.copy(postalCode = v)) }
                    },
                    modifier = Modifier.weight(0.45f)
                )
                CompactField(
                    value = profile.address.country,
                    label = "Country",
                    onValueChange = { v ->
                        viewModel.updateProfile { it.copy(address = it.address.copy(country = v)) }
                    },
                    modifier = Modifier.weight(0.55f)
                )
            }
            BirthdayField(
                value = profile.birthday,
                onValueChange = { v -> viewModel.updateProfile { it.copy(birthday = v) } }
            )
            OutlinedTextField(
                value = profile.note,
                onValueChange = { v -> viewModel.updateProfile { it.copy(note = v) } },
                label = { Text("Bio / Note") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Visibility & Privacy Toggles
        SectionCard(title = "Shared Field Privacy") {
            ToggleRow("Include Role / Title", vis.showTitle) { checked ->
                viewModel.updateVisibility { it.copy(showTitle = checked) }
            }
            ToggleRow("Include Company", vis.showCompany) { checked ->
                viewModel.updateVisibility { it.copy(showCompany = checked) }
            }
            ToggleRow("Include Department", vis.showDepartment) { checked ->
                viewModel.updateVisibility { it.copy(showDepartment = checked) }
            }
            ToggleRow("Include Website", vis.showWebsite) { checked ->
                viewModel.updateVisibility { it.copy(showWebsite = checked) }
            }
            ToggleRow("Include Social Links", vis.showSocials) { checked ->
                viewModel.updateVisibility { it.copy(showSocials = checked) }
            }
            ToggleRow("Include Address", vis.showAddress) { checked ->
                viewModel.updateVisibility { it.copy(showAddress = checked) }
            }
            ToggleRow("Include Birthday", vis.showBirthday) { checked ->
                viewModel.updateVisibility { it.copy(showBirthday = checked) }
            }
            ToggleRow("Include Bio / Note", vis.showNote) { checked ->
                viewModel.updateVisibility { it.copy(showNote = checked) }
            }
            ToggleRow("Include Photo Thumbnail Over NFC", vis.includePhotoOverNfc) { checked ->
                viewModel.updateVisibility { it.copy(includePhotoOverNfc = checked) }
            }
        }

        AppCreditFooter()
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun SectionCard(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (trailing != null) {
                    trailing()
                }
            }
            content()
        }
    }
}

@Composable
private fun CompactField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth()
    )
}

private fun applyCountryCode(rawNumber: String, code: String): String {
    val trimmed = rawNumber.trim()
    if (trimmed.isEmpty()) {
        return "$code "
    }
    val withoutOldCode = if (trimmed.startsWith("+")) {
        trimmed.replaceFirst(Regex("^\\+\\d{1,4}\\s*"), "")
    } else {
        trimmed
    }
    return if (withoutOldCode.isEmpty()) {
        "$code "
    } else {
        "$code $withoutOldCode"
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthdayField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = remember(value) {
            try {
                if (value.isNotBlank()) {
                    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    sdf.parse(value)?.time
                } else null
            } catch (_: Exception) { null }
        }
    )

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text("Birthday (DD/MM/YYYY)") },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        trailingIcon = {
            IconButton(onClick = { showDatePicker = true }) {
                Icon(Icons.Rounded.DateRange, contentDescription = "Select Birthday")
            }
        }
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    showDatePicker = false
                    datePickerState.selectedDateMillis?.let { millis ->
                        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                        onValueChange(sdf.format(java.util.Date(millis)))
                    }
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
