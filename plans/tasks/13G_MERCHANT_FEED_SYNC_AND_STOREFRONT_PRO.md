# Task 13G — اتصال خودکار فید فروشگاه/POS و ویترین حرفه‌ای

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 07, 10, 13  
**Benchmark Sources:** ترب (اتصال خودکار سایت/فید)، شیپور (فروشگاه رسمی)، باسلام (غرفه و داستان)، سنجاق (نمونه‌کار)

## Outcome

بزرگ‌ترین گلوگاه تازگی موجودی و قیمت با **اتصال خودکار فید فروشگاه‌ها (WooCommerce/JSON Feed/API Key/POS Webhook)** حل شود، و هر فروشگاه صفحهٔ ویترین حرفه‌ای شامل داستان کسب‌وکار، کلکسیون‌ها، نمونه‌کار (Portfolio) و QR اختصاصی مغازه داشته باشد.

## Core contract & invariants

- `merchant_feed_connections(id, shop_location_id, type: WOOCOMMERCE|JSON_FEED|API_PUSH, endpoint_url, api_key_hash, sync_interval_minutes, last_sync_at, last_status, active)`
  - کلید API فقط به‌صورت هش‌شده ذخیره می‌شود و فقط به یک `shop_location_id` محدود است (least privilege).
  - جلوگیری از SSRF در `endpoint_url` (مسدودسازی IPهای خصوصی/loopback/metadata مثل `127.0.0.1`, `169.254.169.254`, `10.0.0.0/8`).
- هر sync موفق، `lastConfirmedAt` آفرهای منطبق را تمدید و `stale = false` می‌کند؛ خطاهای هر ردیف در گزارش sync ثبت می‌شوند بدون شکست کل batch.
- `shop_portfolios(id, shop_location_id, title, description, media_intent_id, created_at)` و `shop_collections(id, shop_location_id, title, offer_ids_json)`.

## Steps

1. مهاجرت DB برای `merchant_feed_connections`، `merchant_feed_sync_runs`، `shop_portfolios` و `shop_collections`.
2. اعتبارسنج امنیتی ضد-SSRF برای URLهای فید + احراز هویت کلید API محدود به یک فروشگاه برای API Push.
3. سرویس sync idempotent فید JSON/WooCommerce با گزارش خطای ردیف‌به‌ردیف و تمدید خودکار `lastConfirmedAt`.
4. APIهای ویترین حرفه‌ای (داستان فروشگاه، کلکسیون‌ها، پورتفولیو نمونه‌کار) و تولید لینک/QR اختصاصی مغازه (`/p/shops/{id}`).
5. UI پنل فروشنده برای مدیریت فید/کلید API، مشاهدهٔ لاگ sync و مدیریت کلکسیون/نمونه‌کار.

## Verification

- تست مسدودسازی SSRF (IP خصوصی، localhost، schema غیر-HTTPS)؛
- تست isolation کلید API (کلید فروشگاه A نتواند آفر فروشگاه B را آپدیت کند)؛
- تست partial failure در sync فید (ردیف سالم ثبت و ردیف معیوب گزارش شود).

## Done when

- [x] فروشگاه می‌تواند کاتالوگ و قیمت خود را از طریق فید/API به‌صورت خودکار و امن sync کند.
- [x] محافظت SSRF و scope تک‌فروشگاهی کلید API تست شده است.
- [x] ویترین حرفه‌ای شامل داستان، کلکسیون، نمونه‌کار و QR اختصاصی در دسترس است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `ea392de`): `V24__merchant_feed_sync_and_storefront_pro.sql`, `StorefrontFeedDomain.kt` (`SsrfUrlGuard`, `ApiKeyHasher`, `FeedRowValidator`), `StorefrontFeedEntities.kt`, `StorefrontFeedService.kt`, `StorefrontFeedController.kt`, `StorefrontFeedTest.kt` (`.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.storefront.*"` -> `BUILD SUCCESSFUL`).
- Client (`Rasteh_KMP`): `StorefrontFeedModels.kt`, `StorefrontFeedApi.kt`, `StorefrontFeedRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- واکشی URL دلخواه کاربر بدون محافظت SSRF؛
- ذخیرهٔ کلید API فروشگاه به‌صورت plaintext در دیتابیس.

## Executor prompt

```text
Task 13G را اجرا کن. اتصال خودکار فید فروشگاه/POS (merchant_feed_connections با کلید API هش‌شده و گارد ضد-SSRF)، گزارش خطای ردیف‌به‌ردیف و تمدید خودکار freshness، به همراه ویترین حرفه‌ای (داستان، کلکسیون، نمونه‌کار و QR اختصاصی) را پیاده و تست کن.
```
