# Task 13T — ابزارهای چت تجاری، کارت آفر درون‌چت و پاسخ خودکار

**Status:** DONE  
**Risk:** Low/Medium  
**Dependencies:** Tasks 09, 13D, 13F  
**Benchmark Sources:** Kleinanzeigen.de, باسلام, WhatsApp Business

## Outcome

چت راسته از یک پیام‌رسان متنی ساده به **چت تجاری حرفه‌ای** تبدیل شود: فروشنده بتواند **پاسخ‌های آماده (Quick Replies)** تعریف کند، در ساعات غیرکاری تهران (`13D`) **پاسخ خودکار (Away Auto-Responder)** ارسال شود، و داخل گفت‌وگو **کارت آفر قیمت‌دار (`Long IRR`)** با دکمهٔ مستقیم تبدیل به رزرو یا پیش‌فاکتور بفرستد.

## Core contract & invariants

- `merchant_quick_replies(id, shop_location_id, shortcut_key, title_fa, body_fa, updated_at)`
- `merchant_chat_automation(shop_location_id PK, away_reply_enabled, away_message_fa, greeting_message_fa, updated_at)`
- `chat_offer_cards(id, conversation_id, shop_location_id, offer_id, title_fa, quoted_price_minor_units BIGINT, quantity, expires_at, status: SENT|ACCEPTED|EXPIRED|WITHDRAWN, created_at)`
  - قیمت کارت آفر صرفاً عدد صحیح مثبت `Long IRR` است.
  - هر کارت آفر قبل از ارسال از فیلتر ضدکلاهبرداری `ChatSafetyScanner` (`13F`) عبور می‌کند.

## Steps

1. مهاجرت DB (`V37`) برای `merchant_quick_replies`، `merchant_chat_automation` و `chat_offer_cards`.
2. سرویس مدیریت پاسخ‌های آماده، ارزیابی خودکار پیام خارج از ساعت کاری (بر اساس `Asia/Tehran`) و چرخهٔ حیات کارت آفر درون‌چت.
3. APIهای پاسخ آماده، تنظیمات اتوماسیون چت فروشنده و ارسال/قبول کارت آفر.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای ابزارهای چت تجاری.

## Verification

- تست ارسال پاسخ خودکار صرفاً هنگام بسته بودن مغازه در ساعت تهران؛
- تست انقضای کارت آفر پس از `expires_at` و جلوگیری از قبول کارت منقضی‌شده یا با مبلغ نامعتبر.

## Done when

- [x] پاسخ‌های آماده و پاسخ خودکار ساعات غیرکاری برای فروشندگان کار می‌کند.
- [x] کارت آفر درون‌چت با قیمت `Long IRR` و چرخهٔ حیات معتبر تست شده است.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `3f2b8d3`): `V37__structured_commerce_chat.sql`, `ChatToolsEntities.kt`, `ChatToolsService.kt`, `ChatToolsController.kt`, `ChatToolsTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `ChatToolsModels.kt`, `ChatToolsApi.kt`, `ChatToolsRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- دورزدن `ChatSafetyScanner` در پیام‌های خودکار یا کارت‌های آفر؛
- پذیرش کارت آفر منقضی‌شده.
