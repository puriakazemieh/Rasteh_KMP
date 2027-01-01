package com.kazemieh.support

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.AppFont
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactUsScreen(
    onTracking: () -> Unit,
    onReturns: () -> Unit,
    onGuide: () -> Unit,
    onBackClick: () -> Unit,
    tickets: @Composable () -> Unit = {},
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Resources.String.MoreSupport),
                        fontFamily = AppFont(),
                        fontSize = FontSize.LARGE,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            modifier = Modifier.graphicsLayer { rotationY = if (isRtl) 180f else 0f },
                            painter = painterResource(Resources.Icon.BackArrow),
                            contentDescription = stringResource(Resources.String.BackArrowDesc),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            var query by rememberSaveable { mutableStateOf("") }
            var expanded by rememberSaveable { mutableStateOf(-1) }
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(Resources.String.FaqSearchHint)) },
            )
            val topics = listOf(
                Resources.String.FeatTracking to onTracking,
                Resources.String.RetNewTitle to onReturns,
                Resources.String.FeatConcierge to onGuide,
            )
            val questions = listOf(
                Resources.String.CapSafetyTitle to Resources.String.ChatSafetyHint,
                Resources.String.ConcQ2 to Resources.String.ConcA2,
                Resources.String.ConcQ4 to Resources.String.ConcA4,
                Resources.String.ConcQ5 to Resources.String.ConcA5,
            )
            var found = false
            topics.forEach { (text, open) ->
                val title = stringResource(text)
                if (title.contains(query.trim(), true)) {
                    found = true
                    OutlinedCard(onClick = open, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(title, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            questions.forEachIndexed { index, (question, answer) ->
                val title = stringResource(question)
                val details = stringResource(answer)
                if (title.contains(query.trim(), true) || details.contains(query.trim(), true)) {
                    found = true
                    OutlinedCard(
                        onClick = { expanded = if (expanded == index) -1 else index },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(title, Modifier.padding(16.dp), style = MaterialTheme.typography.titleSmall)
                        if (expanded == index) Text(details, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
                    }
                }
            }
            if (!found) Text(stringResource(Resources.String.SearchNoResults))
            tickets()
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(Resources.String.OfficialContactPending),
                fontFamily = AppFont(),
                fontSize = FontSize.MEDIUM,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )

        }
    }
}
