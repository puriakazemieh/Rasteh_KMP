package com.kazemieh.support

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.services.*
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.Resources.String as S
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.authorization.Capability
import com.kazemieh.domain.authorization.StoreManagementRepository
import com.kazemieh.domain.services.ServicesRepository
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Composable
fun SupportTickets(signedIn: Boolean, signIn: () -> Unit) {
    if (!signedIn) {
        OutlinedButton(onClick = signIn, modifier = Modifier.fillMaxWidth()) { Text(stringResource(S.SupportSignIn)) }
        return
    }
    val repository = koinInject<ServicesRepository>()
    val access = koinInject<StoreManagementRepository>()
    var expanded by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(S.SupportMyTickets))
    }
    if (!expanded) return
    val staff by produceState(false, access) {
        val capabilities = access.access() as? AppResult.Success
        value = capabilities?.data?.allows(Capability.SUPPORT_TICKETS) == true
    }
    TicketsPanel(repository, staff)
}

@Composable
private fun TicketsPanel(repository: ServicesRepository, canSupport: Boolean) {
    var staff by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val queue = staff && canSupport
    if (canSupport && selected == null && !creating) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!queue, { staff = false }, { Text(stringResource(S.SupportMyTickets)) })
            FilterChip(queue, { staff = true }, { Text(stringResource(S.SupportStaffQueue)) })
        }
    }
    val id = selected
    when {
        id != null -> key(id, queue) {
            TextButton(onClick = { selected = null }) { Text(stringResource(S.LegacyBack)) }
            TicketThreadPanel(repository, id, queue)
        }
        creating -> {
            TicketComposer(
                title = stringResource(S.SupportNewTicket),
                newTicket = true,
                cancel = { creating = false },
                submit = { key, subject, body -> repository.openTicket(OpenTicket(key, subject, body)) },
                accepted = { thread -> selected = thread.ticket.id; creating = false },
            )
        }
        else -> key(queue) {
            if (!queue) Button(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(S.SupportNewTicket))
            }
            TicketQueue(repository, queue) { selected = it }
        }
    }
}

@Composable
private fun TicketQueue(repository: ServicesRepository, staff: Boolean, select: (String) -> Unit) {
    var offset by remember { mutableIntStateOf(0) }
    var attempt by remember { mutableIntStateOf(0) }
    var tickets by remember { mutableStateOf(emptyList<SupportTicket>()) }
    var busy by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    LaunchedEffect(offset, attempt) {
        busy = true
        failed = false
        when (val result = repository.listTickets(offset, staff)) {
            is AppResult.Success -> {
                tickets = (tickets + result.data).distinctBy { it.id }
                more = result.data.size == 30
            }
            else -> failed = true
        }
        busy = false
    }
    tickets.forEach { ticket -> SupportTicketCard(ticket) { select(ticket.id) } }
    when {
        busy -> LinearProgressIndicator(Modifier.fillMaxWidth())
        failed -> StatusMessage(stringResource(S.UnknownError)) { attempt++ }
        tickets.isEmpty() -> StatusMessage(stringResource(S.CapCommonEmpty))
        more -> TextButton(onClick = { busy = true; offset += 30 }) { Text(stringResource(S.SupportTicketMore)) }
    }
}

@Composable
fun SupportTicketCard(ticket: SupportTicket, select: () -> Unit) {
    OutlinedCard(onClick = select, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(ticket.subject, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(if (ticket.status == "ANSWERED") S.SupportAnswered else S.SupportAwaiting),
                color = MaterialTheme.colorScheme.primary)
            Text(ticketDate(ticket.updatedAt), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TicketThreadPanel(repository: ServicesRepository, id: String, staff: Boolean) {
    var retry by remember { mutableIntStateOf(0) }
    var updated by remember { mutableStateOf<SupportThread?>(null) }
    val loaded by produceState<AppResult<SupportThread>>(AppResult.Loading, retry) {
        value = repository.ticket(id, staff)
    }
    val thread = updated ?: (loaded as? AppResult.Success)?.data
    if (thread == null) {
        if (loaded is AppResult.Error) StatusMessage(stringResource(S.UnknownError)) { retry++ }
        else LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    Text(thread.ticket.subject, style = MaterialTheme.typography.titleMedium)
    Text(stringResource(if (thread.ticket.status == "ANSWERED") S.SupportAnswered else S.SupportAwaiting))
    thread.messages.forEach { message ->
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(if (message.sender == "SUPPORT") S.SupportStaff else S.SupportCustomer),
                    color = MaterialTheme.colorScheme.primary)
                Text(message.body)
                Text(ticketDate(message.sentAt), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    TicketComposer(
        title = stringResource(S.SupportTicketReply),
        newTicket = false,
        submit = { key, _, body -> repository.replyTicket(id, staff, ReplyTicket(key, body)) },
        accepted = { updated = it },
    )
}

@OptIn(ExperimentalUuidApi::class)
@Composable
private fun TicketComposer(
    title: String,
    newTicket: Boolean,
    cancel: (() -> Unit)? = null,
    submit: suspend (key: String, subject: String, body: String) -> AppResult<SupportThread>,
    accepted: (SupportThread) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var subject by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var key by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    Text(title, style = MaterialTheme.typography.titleSmall)
    if (newTicket) OutlinedTextField(subject, { subject = it.take(120); key = null }, Modifier.fillMaxWidth(),
        enabled = !busy, singleLine = true, label = { Text(stringResource(S.SupportTicketSubject)) })
    OutlinedTextField(body, { body = it.take(3000); key = null }, Modifier.fillMaxWidth(),
        enabled = !busy, minLines = 2, maxLines = 5, label = { Text(stringResource(S.SupportTicketBody)) })
    if (failed) Text(stringResource(S.UnknownError), color = MaterialTheme.colorScheme.error)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            enabled = !busy && body.isNotBlank() && (!newTicket || subject.isNotBlank()),
            onClick = {
                val request = key ?: Uuid.random().toString().also { key = it }
                busy = true
                failed = false
                scope.launch {
                    try {
                        when (val result = submit(request, subject.trim(), body.trim())) {
                            is AppResult.Success -> { subject = ""; body = ""; key = null; accepted(result.data) }
                            else -> failed = true
                        }
                    } finally {
                        busy = false
                    }
                }
            },
        ) { Text(stringResource(if (busy) S.Loading else S.SupportTicketSend)) }
        if (cancel != null) TextButton(onClick = cancel, enabled = !busy) { Text(stringResource(S.LegacyBack)) }
    }
}

private fun ticketDate(value: String) = "\u2066" + value.take(16).replace('T', ' ').toFaDigits() + "\u2069"
