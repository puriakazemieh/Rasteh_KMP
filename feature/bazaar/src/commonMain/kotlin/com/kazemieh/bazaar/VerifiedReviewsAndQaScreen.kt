package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.RastehNumberFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.reviews.PublicQaThread
import com.kazemieh.domain.reviews.ShopReviewsOverview
import org.jetbrains.compose.resources.stringResource

/** Verified reviews (Check24-style) & public Q&A screen (Task 13L). */
@Composable
fun VerifiedReviewsAndQaScreen(
    overview: ShopReviewsOverview,
    qaThreads: List<PublicQaThread>,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary") {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(Resources.String.CapReviewsTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
                    Text(stringResource(Resources.String.CapReviewsVerifiedShareFormat, RastehNumberFormatter.toLocalizedDigits(overview.summary.verifiedSharePercent.toString())), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(Resources.String.CapReviewsTotalCountFormat, RastehNumberFormatter.toLocalizedDigits(overview.summary.totalCount.toString())), fontSize = FontSize.SMALL)
                }
            }
        }
        items(overview.reviews, key = { "rev-${it.id}" }) { rev ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        RastehBadge(rev.verificationType, if (rev.verificationType == "UNVERIFIED") BadgeStyle.LastStock else BadgeStyle.InStock)
                        Text(stringResource(Resources.String.CapReviewsPriceHonestyFormat, RastehNumberFormatter.toLocalizedDigits(rev.priceHonestyScore.toString())), fontSize = FontSize.SMALL)
                    }
                    if (rev.comment.isNotBlank()) Text(rev.comment, fontSize = FontSize.REGULAR)
                    rev.merchantReply?.let { Text(stringResource(Resources.String.CapReviewsMerchantReplyFormat, it), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
        if (qaThreads.isNotEmpty()) {
            item(key = "qa-title") {
                Text(stringResource(Resources.String.CapReviewsQaTitle), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
            }
            items(qaThreads, key = { "qa-${it.question.id}" }) { thread ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(thread.question.questionText, fontWeight = FontWeight.SemiBold)
                        thread.answers.forEach { ans ->
                            val prefix = stringResource(if (ans.isOfficialMerchant) Resources.String.CapReviewsOfficialPrefix else Resources.String.CapReviewsAnswerPrefix)
                            Text("$prefix${ans.answerText}", fontSize = FontSize.SMALL)
                        }
                    }
                }
            }
        }
    }
}
