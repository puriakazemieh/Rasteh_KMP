package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shopping assistant (concierge) · MVP: FAQ with ready answers + shortcut to search.
 */
private data class ConciergeQa(val q: StringResource, val a: StringResource)

private val CONCIERGE_QA = listOf(
    ConciergeQa(Resources.String.ConcQ1, Resources.String.ConcA1),
    ConciergeQa(Resources.String.ConcQ2, Resources.String.ConcA2),
    ConciergeQa(Resources.String.ConcQ3, Resources.String.ConcA3),
    ConciergeQa(Resources.String.ConcQ4, Resources.String.ConcA4),
    ConciergeQa(Resources.String.ConcQ5, Resources.String.ConcA5),
    ConciergeQa(Resources.String.ConcQ6, Resources.String.ConcA6),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConciergeScreen(
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
) {
    var openIndex by remember { mutableStateOf(-1) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.ConcTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(stringResource(Resources.String.ConcIntro), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(CONCIERGE_QA.size) { i ->
                val qa = CONCIERGE_QA[i]
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { openIndex = if (openIndex == i) -1 else i }
                        .padding(14.dp),
                ) {
                    Text(stringResource(qa.q), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    if (openIndex == i) {
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(qa.a), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Button(onClick = navigateToSearch, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Text(stringResource(Resources.String.ConcSearchCta))
                }
            }
        }
    }
}
