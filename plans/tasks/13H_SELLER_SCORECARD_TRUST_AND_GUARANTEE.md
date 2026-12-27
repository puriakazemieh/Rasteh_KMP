# Task 13H — کارت امتیاز فروشنده، نشان‌های اعتماد و ضمانت پیگیری

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 06, 07, 09, 13  
**Benchmark Sources:** ترب (نشان ضمانت و پیگیری شکایت)، باسلام (غرفهٔ معتبر)، دیوار (تیک هویت)

## Outcome

اعتماد در راسته از «ستارهٔ ساده» به یک **کارت امتیاز شفاف و چندبعدی (Seller Scorecard)** تبدیل شود که بر اساس داده‌های واقعی سیستم (نرخ تازگی موجودی، میانهٔ زمان پاسخ‌گویی، نرخ لغو به‌علت ناموجودی، سابقهٔ شکایات حل‌شده) و نشان‌های مستقل اعتماد (هویت، حضور فیزیکی، جواز) محاسبه می‌شود.

## Core contract & invariants

- `seller_health_snapshots(shop_location_id, freshness_sla_rate, response_median_minutes, oos_cancel_rate, verified_visits_30d, open_complaints_count, tier: STANDARD|TRUSTED|TOP_LOCAL, computed_at)`.
- `shop_trust_badges(shop_location_id, badge_type: PHONE_VERIFIED|IDENTITY_VERIFIED|PHYSICAL_VERIFIED|LICENSE_VERIFIED, verified_at, expires_at, reviewer_user_id)` — هرگز مدرک خام نمایش داده نمی‌شود، فقط وضعیت و تاریخ بررسی.
- `guarantee_claims(id, user_id, shop_location_id, reference_type: RESERVATION|ORDER, reference_id, reason, status: OPEN|INVESTIGATING|RESOLVED|REJECTED, resolution_note, created_at)` — پیگیری شکایت و تعهد پاسخ‌گویی راسته (مشابه ضمانت پیگیری ترب).

## Steps

1. مهاجرت DB برای `seller_health_snapshots`، `shop_trust_badges` و `guarantee_claims`.
2. job روزانهٔ محاسبهٔ `seller_health_snapshots` از جداول واقعی (`shop_offers`, `quote_reservations`, `commerce_orders`, `moderation_reports`).
3. API عمومی کارت امتیاز شفاف فروشنده (`GET /api/v1/shops/{id}/trust-card`) بدون افشای دادهٔ شخصی.
4. اتصال `seller_health_snapshots` به سیگنال رتبه‌بندی `SearchScorer` (فاز ۰۸) با `rankingReasons[]` شفاف.
5. API ثبت و پیگیری شکایت ضمانت راسته و اتصال به صف moderation فاز ۱۳.
6. UI کلاینت: نمایش نشان‌های مستقل اعتماد و کارت سلامت فروشنده در صفحهٔ فروشگاه و پنل فروشنده.

## Verification

- تست محاسبهٔ نرخ تازگی و نرخ لغو روی دادهٔ واقعی/تستی بدون تقسیم بر صفر؛
- تست عدم افشای فایل/شناسهٔ مدرک خام در پاسخ عمومی `trust-card`؛
- تست افت رتبه/نشان هنگام افزایش لغو ناموجودی یا شکایت باز.

## Done when

- [x] کارت امتیاز چندبعدی فروشنده از داده‌های واقعی سیستم محاسبه و نمایش داده می‌شود.
- [x] نشان‌های اعتماد مستقل (هویت/حضور فیزیکی/جواز) بدون نمایش مدرک خام ارائه می‌شوند.
- [x] فرآیند ثبت و پیگیری شکایت (ضمانت پیگیری) با SLA و audit کار می‌کند.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `e2f8ea5`): `V25__seller_scorecard_and_guarantee.sql`, `SellerScorecardDomain.kt`, `SellerScorecardEntities.kt`, `SellerScorecardService.kt`, `SellerScorecardController.kt`, `SellerScorecardTest.kt` (`.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.scorecard.*"` -> `BUILD SUCCESSFUL`).
- Client (`Rasteh_KMP`): `SellerScorecardModels.kt`, `SellerScorecardApi.kt`, `SellerScorecardRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- ترکیب دلخواه و غیرشفاف ستاره‌های غیرتأییدشده بدون نمایش تفکیک معیارها؛
- نمایش تصویر کارت ملی یا جواز خام در API عمومی.

## Executor prompt

```text
Task 13H را اجرا کن. کارت امتیاز شفاف فروشنده (seller_health_snapshots از داده‌های واقعی تازگی/پاسخ‌گویی/لغو/شکایت)، نشان‌های اعتماد چندلایه بدون افشای مدرک خام، و سامانه پیگیری شکایت ضمانت راسته را پیاده و به SearchScorer و UI متصل کن.
```
