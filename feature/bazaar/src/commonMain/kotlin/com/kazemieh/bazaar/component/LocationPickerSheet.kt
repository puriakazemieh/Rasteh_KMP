package com.kazemieh.bazaar.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.kazemieh.common.PersianNormalizer
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.marketplace.MarketplaceLocation
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * باتم‌شیتِ انتخابِ محل برای راستهٔ انتخاب‌شده. با انتخابِ یک محل، ناوبری به فهرستِ فروشگاه‌ها.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    rastehLabel: String,
    locations: AppResult<List<MarketplaceLocation>>,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onLocationClick: (MarketplaceLocation) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(2.dp),
                    ),
            )
        },
    ) {
        LocationPickerContent(rastehLabel, locations, onRetry, onLocationClick)
    }
}

@Composable
internal fun LocationPickerContent(
    rastehLabel: String,
    locations: AppResult<List<MarketplaceLocation>>,
    onRetry: () -> Unit,
    onLocationClick: (MarketplaceLocation) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
            .padding(bottom = 28.dp),
    ) {
        Text(
            text = stringResource(Resources.String.LpRastehPrefixFormat, rastehLabel),
            fontSize = FontSize.EXTRA_REGULAR,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(Resources.String.LpPickLocation),
            fontSize = FontSize.SMALL,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))

        when (locations) {
            is AppResult.Loading -> {
                Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
            }

            is AppResult.Error -> StatusMessage(stringResource(Resources.String.LpLoadError), onRetry)
            is AppResult.Success -> {
                if (locations.data.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(Resources.String.LpEmpty),
                            fontSize = FontSize.REGULAR,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    var query by rememberSaveable { mutableStateOf("") }
                    var city by rememberSaveable { mutableStateOf<Long?>(null) }
                    val cities = locations.data.filter { it.cityId != null && it.cityName != null }.distinctBy { it.cityId }
                    val normalized = PersianNormalizer.normalize(query)
                    val results = locations.data.filter { location ->
                        (city == null || location.cityId == city) &&
                            listOfNotNull(location.name, location.cityName, location.address)
                                .any { normalized in PersianNormalizer.normalize(it) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text(stringResource(Resources.String.SearchHere)) })
                        if (cities.size > 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(cities) { location ->
                                FilterChip(city == location.cityId, onClick = {
                                    city = if (city == location.cityId) null else location.cityId
                                }, label = { Text(location.cityName.orEmpty()) })
                            }
                        }
                        if (results.isEmpty()) StatusMessage(stringResource(Resources.String.LpEmpty))
                        results.forEach { location ->
                            LocationRow(location = location, onClick = { onLocationClick(location) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationRow(
    location: MarketplaceLocation,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(Resources.Icon.MapPin),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = location.name,
                fontSize = FontSize.REGULAR,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val subtitle = listOfNotNull(location.cityName, location.address)
                .firstOrNull()
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = FontSize.EXTRA_SMALL,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
