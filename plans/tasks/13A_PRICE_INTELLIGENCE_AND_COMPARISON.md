# Task 13A — هوش قیمت، مقایسهٔ چندفروشگاهی و تاریخچهٔ قیمت

**Status:** DONE — 2026-12-27  
**Risk:** Medium  
**Dependencies:** Tasks 07, 08, 13  
**Benchmark Sources:** ترب (Torob)، ایمالز (Emalls)

## Outcome

برای هر محصول مرجع (`CanonicalProduct`)، کاربر بتواند پیشنهاد همهٔ فروشگاه‌های نزدیک را کنار هم مقایسه کند (قیمت دقیق `IRR`، فاصله، وضعیت تازگی موجودی، حالت فروش)، نمودار تاریخچهٔ قیمت ۳۰/۹۰ روزه را ببیند و هشدار کاهش قیمت (Price Drop Alert) تنظیم کند.

## Core contract & invariants

- `offer_price_history(id, offer_id, product_id, price_minor_units, currency='IRR', recorded_at)` — append-only، بدون `Float/Double`.
- `price_drop_alerts(id, user_id, product_id, target_price_minor_units, active, last_triggered_at)` — idempotent per `(user_id, product_id)`.
- مقایسهٔ چندفروشگاهی هرگز فروشگاه `stale` را به‌عنوان «ارزان‌ترین موجود» برجسته نکند (باید برچسب «نیازمند استعلام» بگیرد).
- تشخیص ناهنجاری قیمت (outlier detection) برای جلوگیری از قیمت‌های فریبنده (مثلاً ۱۰۰۰ ریال برای کالای ۱۰ میلیونی).

## Steps

1. مهاجرت دیتابیس برای `offer_price_history` و `price_drop_alerts` با ایندکس `(product_id, recorded_at DESC)`.
2. ثبت خودکار snapshot قیمت هنگام تغییر قیمت در `OfferWriteService` (و backfill اولیه).
3. API مقایسهٔ محصول: `GET /api/v1/products/{id}/offers/compare` (مرتب‌سازی بر اساس قیمت، فاصله، تازگی).
4. API نمودار تاریخچه: `GET /api/v1/products/{id}/price-history?days=30|90` با تجمیع روزانه (min/avg/max).
5. CRUD هشدار افت قیمت + اتصال به `notification_outbox` فاز ۱۳ با `dedupe_key` روزانه.
6. قاعدهٔ تشخیص outlier قیمت و پرچم‌گذاری برای صف moderation.
7. UI کلاینت KMP: جدول/کارت مقایسهٔ فروشندگان در صفحهٔ محصول، نمودار قیمت (RTL/accessible) و دکمهٔ «خبرم کن وقتی ارزان شد».

## Verification

- تست تغییر قیمت و ثبت append-only در `offer_price_history` بدون duplicate؛
- تست جداسازی offerهای `stale` از «بهترین قیمت موجود»؛
- تست تریگر هشدار افت قیمت فقط یک‌بار در روز (`dedupe_key`)؛
- تست تشخیص outlier قیمت.

## Done when

- [x] مقایسهٔ چندفروشگاهی با قیمت، فاصله و تازگی روی محصول مرجع کار می‌کند.
- [x] نمودار تاریخچهٔ قیمت ۳۰ و ۹۰ روزه با عدد صحیح `IRR` ارائه می‌شود.
- [x] هشدار افت قیمت به `notification_outbox` متصل و deduplicated است.
- [x] قیمت‌های غیرواقعی/فریبنده شناسایی و از برجسته‌سازی حذف می‌شوند.

## Execution evidence (2026-12-27)

- **Server commits:** `80e3af6` (`V18__price_intelligence_and_alerts.sql`, `PriceIntelligenceDomain.kt`, `PriceIntelligenceDomainTest.kt`), `b1d31a0` (`PriceIntelligenceEntities.kt`, `PriceIntelligenceService.kt`, `PriceIntelligenceController.kt`, `SecurityConfig.kt`, `PriceIntelligenceServiceTest.kt`).
- **Server verification:** `.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.pricing.*"` -> `BUILD SUCCESSFUL`.
- **Client verification:** `:core:data:compileKotlinJvm :core:data:compileKotlinJs :feature:bazaar:compileKotlinJvm :feature:bazaar:compileKotlinJs` -> `BUILD SUCCESSFUL`.

## STOP conditions

- استفاده از `Float/Double` در تجمیع یا نمودار قیمت؛
- نمایش قیمت کهنه (`stale`) به‌عنوان «ارزان‌ترین موجود».

## Executor prompt

```text
Task 13A را اجرا کن. offer_price_history و price_drop_alerts را با پول دقیق Long IRR بساز، API مقایسه چندفروشگاهی و نمودار تاریخچه ۳۰/۹۰ روزه را پیاده کن، outlierهای قیمتی را فیلتر کن و هشدار افت قیمت را به notification_outbox متصل کن. UI مقایسه و نمودار را در KMP با accessibility بساز و تست کامل بنویس.
```
