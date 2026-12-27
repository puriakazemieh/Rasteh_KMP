# Task 13F — حریم خصوصی تماس، ضدکلاهبرداری چت و پرداخت امن پارتنری

**Status:** DONE  
**Risk:** High  
**Dependencies:** Tasks 09, 12, 13  
**Benchmark Sources:** دیوار (کنار دیوار / پرداخت امن تومن)، شیپور (خرید امن)

## Outcome

تعامل خریدار و فروشنده در چت و تماس از کلاهبرداری‌های رایج بازار (فیش جعلی، لینک فیشینگ، درخواست بیعانهٔ خارج از سیستم، مزاحمت تلفنی) محافظت شود و پرداخت امن امانی (Safe Deal) صرفاً از طریق آداپتور شریک مجاز (fail-closed) قابل اتصال باشد.

## Core contract & invariants

- **حریم خصوصی تماس:** نمایش شمارهٔ فروشنده فقط با رضایت و rate-limit؛ امکان مخفی‌کردن شماره در ساعات غیرکاری و مسدودسازی کاربر مزاحم (`chat_user_blocks`).
- **فیلتر ضدکلاهبرداری چت (`ChatSafetyScanner`):**
  - تشخیص لینک‌های فیشینگ/پرداخت غیرمجاز و نمایش بنر هشدار صریح داخل چت (بدون سانسور بی‌دلیل پیام‌های عادی)؛
  - هشدار خودکار هنگام تشخیص کلمات درخواست بیعانهٔ کارت‌به‌کارت؛
  - ثبت سیگنال در `support_moderation_cases` (فاز ۱۳) برای تکرار تخلف.
- **پرداخت امن پارتنری (Safe Deal / Escrow Adapter):**
  - رابط `EscrowPartnerAdapter` (مثلاً برای اتصال به تومن یا شریک پرداخت‌یار مجاز) — **به‌صورت پیش‌فرض `app.escrow.partner-enabled=false` (fail-closed)**!
  - هیچ نگهداری وجه در حساب داخلی راسته مجاز نیست؛ وجه فقط در حساب امانی شریک مجاز بلوکه و پس از تأیید تحویل (یا انقضا/حل اختلاف) آزاد می‌شود.

## Steps

1. مهاجرت DB برای `chat_user_blocks`، `chat_safety_flags` و `safe_deal_intents` (با `partner_ref`، `idempotency_key`، `status`).
2. پیاده‌سازی `ChatSafetyScanner` با قوانین قابل‌تست (لینک درگاه جعلی، بیعانه، شماره کارت مشکوک) و بنر هشدار در پاسخ پیام.
3. API مسدودسازی کاربر در چت و کنترل ساعات نمایش شماره تماس فروشگاه.
4. تعریف رابط `EscrowPartnerAdapter` و پیاده‌سازی `FailClosedEscrowPartnerAdapter` + ماشین حالت Safe Deal (`OFFERED → FUNDED → DELIVERED → RELEASED | DISPUTED | REFUNDED`).
5. UI کلاینت: بنر هشدار امنیت معامله در چت، دکمهٔ مسدود/گزارش، و کارت وضعیت پرداخت امن (فقط وقتی feature flag فعال باشد).

## Verification

- تست تشخیص لینک فیشینگ و الگوی درخواست بیعانه بدون false-positive روی گفت‌وگوی عادی؛
- تست مسدودسازی دوطرفه در چت (`ChatAccessDeniedException`)؛
- تست fail-closed بودن Safe Deal تا فعال‌سازی و اتصال شریک مجاز.

## Done when

- [x] چت دارای هشدار ضدکلاهبرداری، تشخیص لینک مشکوک و مسدودسازی کاربر است.
- [x] نمایش شماره تماس فروشگاه قابل کنترل و rate-limited است.
- [x] ماشین حالت و آداپتور Safe Deal پارتنری به‌صورت fail-closed آماده و تست شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `90d26b6`): `V23__chat_safety_and_safe_deal.sql`, `ChatSafetyDomain.kt` (`ChatSafetyScanner`, `SafeDealStateMachine`, `FailClosedEscrowPartnerAdapter`, `ContactPrivacyEvaluator`), `ChatSafetyEntities.kt`, `ChatSafetyService.kt`, `ChatSafetyController.kt`, `app.escrow.partner-enabled=false`, `ChatSafetyTest.kt` (`.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.safety.*"` -> `BUILD SUCCESSFUL`).
- Client (`Rasteh_KMP`): `ChatSafetyModels.kt`, `ChatSafetyApi.kt`, `ChatSafetyRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- ساخت حساب امانی داخلی بدون شریک پرداخت‌یار مجاز؛
- فعال‌کردن `app.escrow.partner-enabled=true` بدون قرارداد حقوقی و تست sandbox شریک.

## Executor prompt

```text
Task 13F را اجرا کن. سیستم ضدکلاهبرداری چت (ChatSafetyScanner برای لینک فیشینگ و درخواست بیعانه)، مسدودسازی کاربر در چت، کنترل نمایش شماره تماس، و آداپتور fail-closed پرداخت امن پارتنری (EscrowPartnerAdapter بدون امانت‌داری داخلی) را پیاده و تست کن.
```
