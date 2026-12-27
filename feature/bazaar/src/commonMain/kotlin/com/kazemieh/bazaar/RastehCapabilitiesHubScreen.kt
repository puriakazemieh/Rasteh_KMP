package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.MasterDetailLayout
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.component.RastehFilterChip
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading

enum class RastehJourneyGroup(val labelFa: String) {
    ALL("همه"),
    BUY_PRICE("خرید و قیمت"),
    BAZAAR_VISIT("بازار و مراجعه"),
    TRUST_CHAT("اعتماد و تحویل"),
    MERCHANT_LOCAL("رشد و محله"),
}

data class RastehCapabilityEntry(
    val phaseKey: String,
    val titleFa: String,
    val subtitleFa: String,
    val group: RastehJourneyGroup,
    val gatedByPartner: Boolean = false,
)

val RASTEH_CAPABILITIES_CATALOG: List<RastehCapabilityEntry> = listOf(
    RastehCapabilityEntry("13A", "مقایسهٔ قیمت و تاریخچه", "ارزان‌ترین پیشنهاد تازه و هشدار افت قیمت", RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13B", "استعلام قیمت گروهی (RFQ)", "یک درخواست برای چند فروشگاه یک راسته", RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13K", "فیلتر پارامتریک و بهینه‌ساز سبد", "مقایسه خرید یکجا در برابر دو مغازه با ریال دقیق", RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13Q", "بسته‌های مازاد و حراج پایان روز", "تخفیف واقعی حداقل ۳۰٪ با پنجره تحویل", RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13R", "عمده‌فروشی B2B و پیش‌فاکتور", "نرخ پلکانی MOQ و پیش‌فاکتور زمان‌دار", RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13C", "خدمات محلی و نوبت‌دهی", "نصب و تعمیر با تعرفه شفاف و ضمانت", RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13D", "دایرکتوری محلی و «الان باز است»", "ساعت کاری تهران و امکانات فروشگاه", RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13M", "نقاط تحویل امن پاساژ", "قرار حضوری تأییدشده با حراست و دوربین", RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13N", "صف زنده و Check-In حضوری", "نوبت‌دهی زنده و پیشنهاد با QR مغازه", RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13V", "نقشه داخلی پاساژ و راهنمای آفلاین", "طبقه، راهرو، پلاک و بسته آفلاین checksumدار", RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13F", "ضدکلاهبرداری چت و پرداخت امن", "تشخیص فیشینگ/بیعانه و Safe Deal پارتنری", RastehJourneyGroup.TRUST_CHAT, gatedByPartner = true),
    RastehCapabilityEntry("13H", "کارت سلامت فروشنده و ضمانت", "نشان‌های مستقل اعتماد بدون نمایش مدرک خام", RastehJourneyGroup.TRUST_CHAT),
    RastehCapabilityEntry("13I", "لجستیک محلی همان‌روز و POD", "تحویل حضوری یا پیک محلی با کد یک‌بارمصرف", RastehJourneyGroup.TRUST_CHAT, gatedByPartner = true),
    RastehCapabilityEntry("13L", "نقدهای تأییدشده و پرسش‌وپاسخ", "تفکیک نقد معامله/مراجعه از نظر عادی", RastehJourneyGroup.TRUST_CHAT),
    RastehCapabilityEntry("13O", "جایگزین هوشمند کالای ناموجود", "تأیید زمان‌دار بدون افزایش قیمت خودسرانه", RastehJourneyGroup.TRUST_CHAT),
    RastehCapabilityEntry("13T", "چت تجاری و کارت پیشنهاد", "پاسخ آماده، Auto-Away تهران و کارت قیمت‌دار", RastehJourneyGroup.TRUST_CHAT),
    RastehCapabilityEntry("13E", "جستجوی ذخیره‌شده و کشف محلی", "هشدار کالای جدید و فید محله", RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13G", "همگام‌سازی فید/POS و ویترین حرفه‌ای", "کلید API هش‌شده، ضد-SSRF، پورتفولیو و QR", RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13J", "تخفیف شفاف و «کنار راسته»", "ضد تخفیف صوری با تاریخچه و سقف ۲۰٪ اسپانسری", RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13P", "حلقه محله‌ای و منتخب همسایه‌ها", "رأی‌گیری فصلی ضدتقلب بدون افشای PII", RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13S", "کارت مهر دیجیتال و معرفی", "وفاداری غیرپولی و ضد تکرار با idempotency", RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13U", "رادار تقاضا و رقابت قیمتی", "تقاضای بی‌پاسخ محلی با k-anonymity >= 5", RastehJourneyGroup.MERCHANT_LOCAL),
)

/**
 * Journey-grouped, responsive MasterDetailLayout hub replacing flat ungrouped feature tiles (Phase 11).
 */
@Composable
fun RastehCapabilitiesHubScreen(
    onOpenCapability: (String) -> Unit,
) {
    var selectedGroup by remember { mutableStateOf(RastehJourneyGroup.ALL) }
    var selectedEntry by remember { mutableStateOf<RastehCapabilityEntry?>(RASTEH_CAPABILITIES_CATALOG.first()) }
    var showDetailOnCompact by remember { mutableStateOf(false) }

    val filtered = remember(selectedGroup) {
        if (selectedGroup == RastehJourneyGroup.ALL) {
            RASTEH_CAPABILITIES_CATALOG
        } else {
            RASTEH_CAPABILITIES_CATALOG.filter { it.group == selectedGroup }
        }
    }

    MasterDetailLayout(
        showDetailOnCompact = showDetailOnCompact,
        listPane = {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "قابلیت‌های راسته بر اساس مسیر کاربر",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.rastehHeading(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RastehJourneyGroup.entries, key = { it.name }) { group ->
                        RastehFilterChip(
                            text = group.labelFa,
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = group },
                        )
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.phaseKey }) { entry ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                selectedEntry = entry
                                showDetailOnCompact = true
                            },
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(entry.titleFa, fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
                                    RastehBadge(
                                        text = if (entry.gatedByPartner) "شریک مجاز" else entry.phaseKey,
                                        style = if (entry.gatedByPartner) BadgeStyle.LastStock else BadgeStyle.InStock,
                                    )
                                }
                                Text(entry.subtitleFa, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        detailPane = {
            val current = selectedEntry ?: filtered.firstOrNull()
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (showDetailOnCompact) {
                    TextButton(onClick = { showDetailOnCompact = false }, modifier = Modifier.minTouchTarget()) {
                        Text("بازگشت به فهرست", fontSize = FontSize.SMALL)
                    }
                }
                if (current != null) {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(current.titleFa, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
                                RastehBadge(current.group.labelFa, BadgeStyle.Rating)
                            }
                            Text(current.subtitleFa, fontSize = FontSize.REGULAR)
                            if (current.gatedByPartner) {
                                RastehBadge("به‌صورت fail-closed تا قرارداد شریک غیرفعال است", BadgeStyle.LastStock)
                            }
                            Button(
                                onClick = { onOpenCapability(current.phaseKey) },
                                modifier = Modifier.fillMaxWidth().minTouchTarget(),
                            ) {
                                Text("باز کردن ${current.phaseKey}", fontSize = FontSize.SMALL)
                            }
                        }
                    }
                }
            }
        },
    )
}
