# Task 13S — باشگاه وفاداری محله‌ای، کارت مهر دیجیتال و معرفی همسایه

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 09, 13N  
**Benchmark Sources:** Square/Yelp Local Loyalty Stamp Cards, باسلام

## Outcome

فروشگاه‌های محلی بتوانند بدون نیاز به کارت کاغذی، **کارت مهر دیجیتال (Digital Stamp Card)** ارائه دهند (مثلاً ۵ خرید/مراجعهٔ تأییدشده ← ۱ هدیه یا تخفیف حضوری) و کاربران با **معرفی همسایه (Referral)** امتیاز وفاداری غیرپولی دریافت کنند — بدون ساخت کیف‌پول پولی یا تعهد بانکی!

## Core contract & invariants

- `shop_stamp_programs(id, shop_location_id, title_fa, required_stamps, reward_description_fa, active)`
- `user_stamp_cards(id, program_id, shop_location_id, user_id, stamps_earned, redeemed_count, updated_at)`
- `stamp_ledger_events(id, card_id, idempotency_key UNIQUE, event_type: EARN|REDEEM, delta, created_at)`
  - هر مهر صرفاً از طریق رویداد idempotent (مراجعه/خرید تأییدشده) اضافه می‌شود و امکان تکرار با `idempotency_key` مسدود است.
  - امتیازها **غیرپولی و غیرقابل برداشت نقدی** هستند (بدون ایجاد تعهد شاپرکی/کیف‌پولی).
- `neighborhood_referrals(id, referrer_user_id, referee_user_id UNIQUE, referral_code, status: PENDING|QUALIFIED, created_at)` — مسدودسازی خودمعرفی (`referrer != referee`).

## Steps

1. مهاجرت DB (`V36`) برای `shop_stamp_programs`، `user_stamp_cards`، `stamp_ledger_events` و `neighborhood_referrals`.
2. سرویس کارت مهر دیجیتال با دفترکل idempotent (`EARN`/`REDEEM`) و جلوگیری از برداشت بیش از موجودی مهر.
3. سرویس معرفی همسایه با جلوگیری از خودمعرفی و ثبت تک‌باره برای هر کاربر دعوت‌شده.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای کارت مهر و معرفی.

## Verification

- تست idempotency در ثبت مهر (تکرار یک `idempotency_key` مهر دوم اضافه نکند) و رد redeem قبل از رسیدن به `required_stamps`؛
- تست جلوگیری از خودمعرفی و ثبت چندبارهٔ یک `referee_user_id`.

## Done when

- [x] کارت مهر دیجیتال مغازه با دفترکل idempotent و بدون ریسک کیف‌پول پولی کار می‌کند.
- [x] مکانیزم معرفی همسایه با کنترل ضدتقلب تست شده است.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `53178fe`): `V36__local_loyalty_and_referrals.sql`, `LoyaltyEntities.kt`, `LoyaltyService.kt`, `LoyaltyController.kt`, `LoyaltyTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `LoyaltyModels.kt`, `LoyaltyApi.kt`, `LoyaltyRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- تبدیل امتیاز وفاداری به موجودی نقدی قابل برداشت یا کیف‌پول پولی؛
- افزودن مهر بدون `idempotency_key`.
