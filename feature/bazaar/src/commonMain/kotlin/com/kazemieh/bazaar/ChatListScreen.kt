package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.MasterDetailLayout
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.windowSizeClass
import com.kazemieh.domain.interaction.Conversation
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** فهرستِ گفت‌وگوها (chatList) با پشتیبانی از دوپنِ دسکتاپ/وب در کنارِ ChatThreadScreen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    navigateBack: () -> Unit,
    navigateToChat: (conversationId: Long, title: String) -> Unit,
    navigateToSafeMeetup: (conversationId: Long) -> Unit = {},
    navigateToChatTools: (shopId: Long, conversationId: Long) -> Unit = { _, _ -> },
    viewModel: ChatListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val isExpanded = windowSizeClass().isExpanded
    var selectedConversation by remember { mutableStateOf<Conversation?>(null) }
    val fallbackTitle = stringResource(Resources.String.ChatFallbackTitle)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.ChatListTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack))
                    }
                },
            )
        },
    ) { padding ->
        MasterDetailLayout(
            modifier = Modifier.fillMaxSize().padding(padding),
            showDetailOnCompact = false,
            listPane = {
                when (val s = state) {
                    is AppResult.Loading -> Center { CircularProgressIndicator() }
                    is AppResult.Error -> Center { Text(stringResource(Resources.String.ChatListLoadError), color = MaterialTheme.colorScheme.error, fontSize = FontSize.REGULAR) }
                    is AppResult.Success -> {
                        if (s.data.isEmpty()) {
                            Center { Text(stringResource(Resources.String.ChatListEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(s.data, key = { it.id }) { convo ->
                                    val isSelected = isExpanded && selectedConversation?.id == convo.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                                            .clickable {
                                                if (isExpanded) {
                                                    selectedConversation = convo
                                                } else {
                                                    navigateToChat(convo.id, convo.shopName ?: fallbackTitle)
                                                }
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) { Icon(painterResource(Resources.Icon.StorePin), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp)) }
                                        Spacer(Modifier.size(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(convo.shopName ?: stringResource(Resources.String.ApptShopFallback), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                            convo.lastMessagePreview?.let {
                                                Spacer(Modifier.size(2.dp))
                                                Text(it, fontSize = FontSize.EXTRA_SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            detailPane = {
                val active = selectedConversation
                if (active == null) {
                    Center {
                        Text(
                            text = stringResource(Resources.String.ChatSelectHint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = FontSize.REGULAR,
                        )
                    }
                } else {
                    ChatThreadScreen(
                        conversationId = active.id,
                        shopId = active.shopId ?: 0L,
                        title = active.shopName ?: fallbackTitle,
                        navigateBack = { selectedConversation = null },
                        navigateToSafeMeetup = navigateToSafeMeetup,
                        navigateToChatTools = navigateToChatTools,
                        embedded = true,
                    )
                }
            },
        )
    }
}

@Composable
private fun Center(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}
