package io.github.advaithsrinivas05.banyan.ui.edit

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.Address
import io.github.advaithsrinivas05.banyan.data.db.CustomField
import io.github.advaithsrinivas05.banyan.data.db.Email
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.SocialHandle
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.ui.common.AccentSwitch
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.SexPicker
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.person.open
import io.github.advaithsrinivas05.banyan.ui.phone.AddToCalendarIcon
import io.github.advaithsrinivas05.banyan.ui.phone.CalendarSheet
import io.github.advaithsrinivas05.banyan.ui.photo.CropDialog
import io.github.advaithsrinivas05.banyan.ui.settings.LockIcon
import io.github.advaithsrinivas05.banyan.ui.settings.PickOption
import io.github.advaithsrinivas05.banyan.ui.settings.PickSheet
import io.github.advaithsrinivas05.banyan.ui.settings.SyncIcon
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.barTopAppBarColors
import kotlinx.coroutines.launch

private enum class EditTab(val title: String) { BASICS("Basics"), CONTACT("Contact"), MORE("More") }

private typealias Update = ((PersonDetails) -> PersonDetails) -> Unit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPersonScreen(viewModel: EditPersonViewModel, onBack: () -> Unit, onSaved: (String) -> Unit, onboarding: Boolean = false) {
    val form = viewModel.form ?: return
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(EditTab.BASICS) }
    // Stays true once saved, so a second tap while the page closes does nothing either.
    var saving by remember { mutableStateOf(false) }
    val save: () -> Unit = {
        if (!saving) {
            saving = true
            scope.launch {
                val id = viewModel.save()
                if (id != null) {
                    onSaved(id)
                } else {
                    saving = false
                    // Names and dates both live on Basics, so show it to surface the error.
                    tab = EditTab.BASICS
                }
            }
        }
    }
    if (onboarding) {
        Onboarding(form, viewModel, save)
        return
    }
    var leaving by rememberSaveable { mutableStateOf(false) }
    val close: () -> Unit = { if (viewModel.changed) leaving = true else onBack() }
    BackHandler(viewModel.changed) { leaving = true }
    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            title = { Text("Save changes?") },
            text = { Text("You have edits that aren't saved yet.") },
            confirmButton = {
                TextButton({
                    leaving = false
                    save()
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton({ leaving = false }) { Text("Keep editing") }
                    TextButton(onBack) { Text("Discard") }
                }
            }
        )
    }
    val bars = LocalBrand.current
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(if (viewModel.isNew) "Add person" else "Edit person") },
                    colors = barTopAppBarColors(),
                    navigationIcon = { IconButton(close) { Icon(Icons.Default.Close, "Close") } },
                    actions = {
                        Button(
                            save,
                            Modifier.padding(end = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = bars.accent, contentColor = bars.onAccent)
                        ) { Text("Save") }
                    }
                )
                SecondaryTabRow(
                    tab.ordinal,
                    containerColor = bars.container,
                    contentColor = bars.content,
                    indicator = {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tab.ordinal, matchContentSize = false),
                            color = bars.accent
                        )
                    },
                    divider = { BarEdge() }
                ) {
                    EditTab.entries.forEach {
                        Tab(
                            tab == it,
                            { tab = it },
                            text = { Text(it.title, fontWeight = FontWeight.SemiBold) },
                            selectedContentColor = bars.selected,
                            unselectedContentColor = bars.muted
                        )
                    }
                }
            }
        }
    ) { padding ->
        key(tab) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tab) {
                    EditTab.BASICS -> {
                        Row {
                            PhotoField(form, viewModel)
                            Spacer(Modifier.width(16.dp))
                            TagPicker(form, tags, viewModel::toggleTag, viewModel::createTag, Modifier.weight(1f))
                            SexField(form, viewModel)
                        }
                        NameCard(form, viewModel)
                        DatesCard(form, viewModel::update, viewModel.dateError, locked = !viewModel.writes) { d, what ->
                            CalendarChip(viewModel, d, what)
                        }
                        if (!form.person.isMe) {
                            PassedAwayCard(form.person.isDeceased) { v ->
                                viewModel.updatePerson { it.copy(isDeceased = v) }
                            }
                        }
                        if (viewModel.isNew && viewModel.accounts.isNotEmpty()) SaveToPhoneCard(viewModel)
                    }
                    EditTab.CONTACT -> {
                        if (!viewModel.writes) SyncedNote(form)
                        PhoneCard(form, viewModel::update, locked = !viewModel.writes)
                        EmailCard(form, viewModel::update, locked = !viewModel.writes)
                        AddressCard(form, viewModel::update, locked = !viewModel.writes)
                        SocialCard(form, viewModel::update)
                    }
                    EditTab.MORE -> {
                        OtherDetailsCard(form, viewModel::update)
                        FieldCard(rememberVectorPainter(Icons.Default.Create)) {
                            UnderlineField(
                                "Notes",
                                form.person.notes.orEmpty(),
                                { v -> viewModel.updatePerson { it.copy(notes = v) } },
                                placeholder = "Anything worth remembering",
                                capitalization = KeyboardCapitalization.Sentences,
                                singleLine = false,
                                minLines = 3
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Onboarding(form: PersonDetails, viewModel: EditPersonViewModel, save: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Let's start with you", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(
            "Your tree starts from you. You only need a name or nickname, and nothing you enter leaves this phone.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PhotoField(form, viewModel)
            SexField(form, viewModel, Modifier.align(Alignment.TopEnd))
        }
        NameCard(form, viewModel)
        DatesCard(form, viewModel::update, viewModel.dateError, birthdayOnly = true)
        Spacer(Modifier.height(8.dp))
        Button(save, Modifier.fillMaxWidth().height(52.dp), colors = accentButtonColors()) { Text("Continue") }
    }
}

@Composable
private fun NameCard(form: PersonDetails, viewModel: EditPersonViewModel) {
    val p = form.person
    FieldCard(rememberVectorPainter(Icons.Default.Person)) {
        UnderlineField(
            "First name",
            p.firstName.orEmpty(),
            { v -> viewModel.updatePerson { it.copy(firstName = v) } },
            capitalization = KeyboardCapitalization.Words
        )
        UnderlineField(
            "Last name",
            p.lastName.orEmpty(),
            { v -> viewModel.updatePerson { it.copy(lastName = v) } },
            capitalization = KeyboardCapitalization.Words
        )
        UnderlineField(
            "Nicknames",
            p.nicknames.orEmpty(),
            { v -> viewModel.updatePerson { it.copy(nicknames = v) } },
            placeholder = "What family calls them",
            capitalization = KeyboardCapitalization.Words,
            error = if (viewModel.nameError) "Add a name or nickname" else null
        )
    }
}

@Composable
private fun SexField(form: PersonDetails, viewModel: EditPersonViewModel, modifier: Modifier = Modifier) =
    SexPicker(form.person.sex, { v -> viewModel.updatePerson { it.copy(sex = v) } }, modifier)

@Composable
private fun PassedAwayCard(checked: Boolean, onChange: (Boolean) -> Unit) {
    FieldCard(rememberVectorPainter(Icons.Default.FavoriteBorder)) {
        Row(
            Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(top = 8.dp, bottom = 8.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Passed away", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            AccentSwitch(checked)
        }
    }
}

/** Colours for new tags; all keep white initials readable. */
val tagPalette =
    listOf(
        0xFF8D6E63, 0xFF4F6B4A, 0xFF4A5D85, 0xFF8A4F7D, 0xFFB5523B, 0xFF2F7A78,
        0xFF7A6A2F, 0xFF5E548E, 0xFFA34D5E, 0xFF3D6B8E, 0xFF6D4C41, 0xFF55606B
    ).map { it.toInt() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagPicker(
    form: PersonDetails,
    tags: List<Tag>,
    onToggle: (String) -> Unit,
    onCreate: (String, Int, String?) -> Unit,
    modifier: Modifier
) {
    val selected = form.tags.map { it.tagId }.toSet()
    var creating by remember { mutableStateOf(false) }
    Column(modifier) {
        FieldLabel("Tags")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            // Sub-tags only show once their parent is picked, so the list stays short.
            tags.filter { it.parentTagId == null || it.parentTagId in selected }.forEach { tag ->
                FilterChip(
                    selected = tag.id in selected,
                    onClick = { onToggle(tag.id) },
                    label = { Text(tag.name) },
                    leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(tag.color))) }
                )
            }
            Surface(
                onClick = { creating = true },
                modifier = Modifier.padding(vertical = 8.dp).size(32.dp),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Icon(Icons.Default.Add, "New tag", Modifier.padding(6.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
    if (creating) {
        NewTagDialog(tags.filter { it.parentTagId == null }, onDismiss = { creating = false }) { name, color, parent ->
            onCreate(name, color, parent)
            creating = false
        }
    }
}

/** A row copied from a linked phone contact: shown, but changed only in Contacts. */
@Composable
private fun LockedField(label: String, value: String, side: (@Composable () -> Unit)? = null) = FieldFrame(
    label = { FieldLabel(label) },
    side = side,
    trailing = {
        Icon(LockIcon, "From the phone contact", Modifier.padding(12.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
) { Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }

/** For a new person while saving to Contacts is on: whether to make a phone contact too, and in which account. */
@Composable
private fun SaveToPhoneCard(viewModel: EditPersonViewModel) {
    var picking by remember { mutableStateOf(false) }
    FieldCard(rememberVectorPainter(SyncIcon)) {
        Row(
            Modifier.fillMaxWidth().toggleable(viewModel.saveToPhone, role = Role.Switch) { viewModel.saveToPhone = it }
                .padding(top = 8.dp, bottom = 8.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Save to phone contacts", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            AccentSwitch(viewModel.saveToPhone)
        }
        if (viewModel.saveToPhone) {
            val label = viewModel.accounts.firstOrNull { it.matches(viewModel.account) }?.label ?: viewModel.accounts.first().label
            Row(
                Modifier.fillMaxWidth().clickable { picking = true }.padding(top = 4.dp, bottom = 12.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    FieldLabel("Account")
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                }
                Icon(Icons.Default.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (picking) {
        val options = viewModel.accounts.map { PickOption(it.id, it.label, it.detail) }
        PickSheet("Account", options, viewModel.account.orEmpty(), { picking = false }) { viewModel.account = it }
    }
}

@Composable
private fun SyncedNote(form: PersonDetails) {
    val key = (form.phones.map { it.contactKey } + form.emails.map { it.contactKey } + form.addresses.map { it.contactKey })
        .firstNotNullOfOrNull { it } ?: return
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp)).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(LockIcon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "Locked rows come from ${form.person.firstName ?: form.person.displayName}'s phone contact. Change them in Contacts.",
            Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodySmall
        )
        TextButton({
            context.open(Intent(Intent.ACTION_VIEW, Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_LOOKUP_URI, key)))
        }) { Text("Open") }
    }
}

/** A card of repeatable rows (phones, emails...) ending in an add row. */
@Composable
private fun <T> ListCard(
    icon: Painter,
    addText: String,
    rows: List<T>,
    id: (T) -> String,
    onAdd: () -> Unit,
    row: @Composable (T) -> Unit
) {
    FieldCard(icon) {
        rows.forEach { key(id(it)) { row(it) } }
        AddRow(addText, onAdd)
    }
}

@Composable
private fun PhoneCard(form: PersonDetails, update: Update, locked: Boolean) = ListCard(
    rememberVectorPainter(Icons.Default.Phone),
    "Add phone",
    form.phones,
    { it.id },
    onAdd = { update { it.copy(phones = it.phones + Phone(personId = it.person.id, number = "", label = "Mobile")) } }
) { row ->
    if (row.contactKey != null && locked) {
        LockedField(row.label ?: "Mobile", row.number)
    } else {
        UnderlineField(
            "Phone",
            row.number,
            { v -> update { f -> f.copy(phones = f.phones.map { if (it.id == row.id) it.copy(number = v) else it }) } },
            placeholder = "Number",
            keyboard = KeyboardType.Phone,
            labelContent = {
                LabelMenu(row.label ?: "Mobile", listOf("Mobile", "Home", "Work")) { v ->
                    update { f -> f.copy(phones = f.phones.map { if (it.id == row.id) it.copy(label = v) else it }) }
                }
            },
            trailing = { RemoveButton { update { f -> f.copy(phones = f.phones.filterNot { it.id == row.id }) } } }
        )
    }
}

@Composable
private fun EmailCard(form: PersonDetails, update: Update, locked: Boolean) = ListCard(
    rememberVectorPainter(Icons.Default.Email),
    "Add email",
    form.emails,
    { it.id },
    onAdd = { update { it.copy(emails = it.emails + Email(personId = it.person.id, address = "", label = "Personal")) } }
) { row ->
    if (row.contactKey != null && locked) {
        LockedField(row.label ?: "Personal", row.address)
    } else {
        UnderlineField(
            "Email",
            row.address,
            { v -> update { f -> f.copy(emails = f.emails.map { if (it.id == row.id) it.copy(address = v) else it }) } },
            placeholder = "Email",
            keyboard = KeyboardType.Email,
            labelContent = {
                LabelMenu(row.label ?: "Personal", listOf("Personal", "Work")) { v ->
                    update { f -> f.copy(emails = f.emails.map { if (it.id == row.id) it.copy(label = v) else it }) }
                }
            },
            trailing = { RemoveButton { update { f -> f.copy(emails = f.emails.filterNot { it.id == row.id }) } } }
        )
    }
}

@Composable
private fun AddressCard(form: PersonDetails, update: Update, locked: Boolean) = ListCard(
    rememberVectorPainter(Icons.Default.LocationOn),
    "Add address",
    form.addresses,
    { it.id },
    onAdd = { update { it.copy(addresses = it.addresses + Address(personId = it.person.id, value = "", label = "Home")) } }
) { row ->
    if (row.contactKey != null && locked) {
        LockedField(row.label ?: "Home", row.value)
        return@ListCard
    }
    UnderlineField(
        "Address",
        row.value,
        { v -> update { f -> f.copy(addresses = f.addresses.map { if (it.id == row.id) it.copy(value = v) else it }) } },
        placeholder = "Address",
        capitalization = KeyboardCapitalization.Words,
        singleLine = false,
        labelContent = {
            LabelMenu(row.label ?: "Home", listOf("Home", "Work")) { v ->
                update { f -> f.copy(addresses = f.addresses.map { if (it.id == row.id) it.copy(label = v) else it }) }
            }
        },
        trailing = { RemoveButton { update { f -> f.copy(addresses = f.addresses.filterNot { it.id == row.id }) } } }
    )
}

@Composable
private fun SocialCard(form: PersonDetails, update: Update) = ListCard(
    rememberVectorPainter(Icons.Default.Share),
    "Add account",
    form.handles,
    { it.id },
    onAdd = { update { it.copy(handles = it.handles + SocialHandle(personId = it.person.id, platform = "Instagram", handle = "")) } }
) { row ->
    UnderlineField(
        "Account",
        row.handle,
        { v -> update { f -> f.copy(handles = f.handles.map { if (it.id == row.id) it.copy(handle = v) else it }) } },
        placeholder = "Username or link",
        keyboard = KeyboardType.Uri,
        labelContent = {
            LabelMenu(row.platform, listOf("Instagram", "WhatsApp", "X", "Facebook", "LinkedIn", "Snapchat", "Telegram")) { v ->
                update { f -> f.copy(handles = f.handles.map { if (it.id == row.id) it.copy(platform = v) else it }) }
            }
        },
        trailing = { RemoveButton { update { f -> f.copy(handles = f.handles.filterNot { it.id == row.id }) } } }
    )
}

@Composable
private fun OtherDetailsCard(form: PersonDetails, update: Update) = ListCard(
    rememberVectorPainter(Icons.Default.Info),
    "Add detail",
    form.customFields,
    { it.id },
    onAdd = { update { it.copy(customFields = it.customFields + CustomField(personId = it.person.id, label = "", value = "")) } }
) { row ->
    val edit: (CustomField) -> Unit = { new ->
        update { f ->
            f.copy(
                customFields = f.customFields.map {
                    if (it.id ==
                        row.id
                    ) {
                        new
                    } else {
                        it
                    }
                }
            )
        }
    }
    UnderlineField(
        row.label.ifBlank { "Detail" },
        row.value,
        { edit(row.copy(value = it)) },
        placeholder = "Biryani",
        capitalization = KeyboardCapitalization.Sentences,
        labelContent = {
            // The label is typed freely here, styled like the other labels.
            val style = MaterialTheme.typography.labelMedium.copy(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            BasicTextField(
                row.label,
                { edit(row.copy(label = it)) },
                Modifier.fillMaxWidth(),
                textStyle = style,
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box {
                        if (row.label.isEmpty()) {
                            Text(
                                "Label, like Favourite food",
                                style = style.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                        inner()
                    }
                }
            )
        },
        trailing = { RemoveButton { update { f -> f.copy(customFields = f.customFields.filterNot { it.id == row.id }) } } }
    )
}

private val dateTypeNames = mapOf(
    DateType.BIRTHDAY to "Birthday",
    DateType.ANNIVERSARY to "Anniversary",
    DateType.DEATH to "Passed away"
)

/** Where [d] is added, for the form; nothing while dates aren't added to calendars. [what] names it in the sheet. */
@Composable
private fun CalendarChip(viewModel: EditPersonViewModel, d: ImportantDate, what: String) {
    val calendars = viewModel.calendars ?: return
    val picked = viewModel.calendarOf(d)
    var picking by remember { mutableStateOf(false) }
    CalendarChip(calendars.firstOrNull { it.key == picked }) { picking = true }
    if (picking) {
        CalendarSheet(what, calendars, picked, viewModel.usualCalendar, { picking = false }) { viewModel.setCalendar(d, it) }
    }
}

/** [calendar]'s colour and name, or an icon to add one. */
@Composable
internal fun CalendarChip(calendar: PhoneCalendar?, onClick: () -> Unit) {
    if (calendar == null) {
        IconButton(onClick) {
            Icon(AddToCalendarIcon, "Add to a calendar", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    Surface(
        onClick,
        Modifier.widthIn(max = 128.dp).semantics { contentDescription = "In the ${calendar.name} calendar" },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.background
    ) {
        Row(
            Modifier.heightIn(min = 32.dp).padding(horizontal = 12.dp).clearAndSetSemantics {},
            Arrangement.spacedBy(6.dp),
            Alignment.CenterVertically
        ) {
            Box(Modifier.size(10.dp).background(Color(calendar.color).copy(alpha = 1f), CircleShape))
            Text(calendar.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Dates show as one line each; tapping opens the wheel picker. On first run only the birthday shows. */
@Composable
private fun DatesCard(
    form: PersonDetails,
    update: Update,
    error: Boolean,
    birthdayOnly: Boolean = false,
    locked: Boolean = true,
    calendar: @Composable (ImportantDate, String) -> Unit = { _, _ -> }
) {
    var picking by remember { mutableStateOf<ImportantDate?>(null) }
    val locale = LocalConfiguration.current.locales[0]
    FieldCard(rememberVectorPainter(Icons.Default.DateRange)) {
        form.dates.forEach { d ->
            key(d.id) {
                val side = @Composable {
                    if (d.day != 0) {
                        calendar(
                            d,
                            when (d.type) {
                                DateType.BIRTHDAY -> "birthday"
                                DateType.ANNIVERSARY -> "anniversary"
                                else -> "date"
                            }
                        )
                    }
                }
                if (d.contactKey != null && locked) {
                    LockedField(dateTypeNames[d.type] ?: d.label ?: "Other", formatDate(d.day, d.month, d.year, locale), side)
                } else {
                    FieldFrame(
                        label = {
                            if (birthdayOnly) {
                                FieldLabel("Birthday")
                            } else {
                                LabelMenu(dateTypeNames[d.type] ?: d.label ?: "Other", dateTypeNames.values.toList()) { v ->
                                    val type = dateTypeNames.entries.firstOrNull { it.value == v }?.key
                                    val new = type?.let { d.copy(type = it, label = null) } ?: d.copy(type = DateType.CUSTOM, label = v)
                                    update { f -> f.copy(dates = f.dates.map { if (it.id == d.id) new else it }) }
                                }
                            }
                        },
                        error = if (error && d.day == 0) "Pick a date" else null,
                        side = side,
                        trailing = if (birthdayOnly) {
                            null
                        } else {
                            (
                                {
                                    RemoveButton { update { f -> f.copy(dates = f.dates.filterNot { it.id == d.id }) } }
                                }
                                )
                        }
                    ) {
                        val set = d.day != 0 && d.month != 0
                        Text(
                            if (set) formatDate(d.day, d.month, d.year, locale) else "Pick a date",
                            Modifier.fillMaxWidth().clickable(onClickLabel = "Change date") { picking = d },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (set) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (!birthdayOnly) {
            AddRow("Add date") {
                val type = if (form.dates.none { it.type == DateType.BIRTHDAY }) DateType.BIRTHDAY else DateType.ANNIVERSARY
                picking = ImportantDate(personId = form.person.id, type = type, day = 0, month = 0)
            }
        }
    }
    picking?.let { d ->
        DateWheelDialog(d.day, d.month, d.year, onDismiss = { picking = null }) { day, month, year ->
            val new = d.copy(day = day, month = month, year = year)
            update { f ->
                f.copy(
                    dates = if (f.dates.any { it.id == d.id }) {
                        f.dates.map {
                            if (it.id ==
                                d.id
                            ) {
                                new
                            } else {
                                it
                            }
                        }
                    } else {
                        f.dates + new
                    }
                )
            }
            picking = null
        }
    }
}

@Composable
private fun PhotoField(form: PersonDetails, viewModel: EditPersonViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var menu by remember { mutableStateOf(false) }
    val load: (Uri) -> Unit = { uri -> scope.launch { source = viewModel.loadPhoto(uri) } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(load) }
    val take = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) load(Uri.fromFile(viewModel.cameraFile))
    }
    val hasPhoto = viewModel.newPhoto != null || (form.person.photoPath != null && !viewModel.photoRemoved)

    Box {
        // The camera button does the same and has a name, so a screen reader needs only that one.
        Box(Modifier.clip(CircleShape).clearAndSetSemantics {}.clickable { menu = true }) {
            val pending = viewModel.newPhoto
            when {
                pending != null -> Image(pending.asImageBitmap(), null, Modifier.size(96.dp))
                viewModel.photoRemoved -> Avatar(form.person.copy(photoPath = null), 96.dp)
                else -> Avatar(form.person, 96.dp)
            }
        }
        Surface(
            onClick = { menu = true },
            modifier = Modifier.align(Alignment.BottomEnd).size(32.dp),
            shape = CircleShape,
            color = LocalContrast.current.accentFill,
            contentColor = LocalContrast.current.onAccentFill,
            border = BorderStroke(3.dp, MaterialTheme.colorScheme.background)
        ) {
            Icon(painterResource(R.drawable.ic_camera), if (hasPhoto) "Change photo" else "Add photo", Modifier.padding(5.dp))
        }
        DropdownMenu(menu, { menu = false }) {
            DropdownMenuItem({ Text("Choose from gallery") }, {
                menu = false
                pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            })
            DropdownMenuItem({ Text("Take photo") }, {
                menu = false
                try {
                    take.launch(FileProvider.getUriForFile(context, "${context.packageName}.photos", viewModel.cameraFile))
                } catch (_: ActivityNotFoundException) {
                    // No camera app; the gallery option still works.
                }
            })
            if (hasPhoto) {
                DropdownMenuItem({ Text("Remove photo") }, {
                    menu = false
                    viewModel.setPhoto(null)
                })
            }
        }
    }
    source?.let { bitmap ->
        CropDialog(bitmap, onDismiss = { source = null }) {
            viewModel.setPhoto(it)
            source = null
        }
    }
}
