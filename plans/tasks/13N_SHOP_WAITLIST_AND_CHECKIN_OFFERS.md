# Task 13N — صف زندهٔ مغازه (Waitlist) و پیشنهادهای Check-In حضوری

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 06, 09, 13D  
**Benchmark Sources:** Yelp Waitlist, Yelp Check-In Offers, Thumbtack Instant Book

## Outcome

مراکز شلوغ محلی (تعمیرات موبایل/لپ‌تاپ، کلیدسازی، خیاطی، نمایشگاه‌های پرتردد) بتوانند **صف نوبت زندهٔ حضوری (Live Waitlist)** با برآورد دقیق زمان انتظار ارائه دهند، و فروشگاه‌ها با **پیشنهادهای Check-In حضوری** (تأییدشده با کد QR مغازه) مشتری را به مراجعهٔ واقعی تشویق کنند.

## Core contract & invariants

- `shop_waitlist_tickets(id, shop_location_id, user_id, party_note, queue_number, estimated_wait_minutes, status: WAITING|CALLED|SERVED|NO_SHOW|CANCELLED, created_at, updated_at)`
  - هر کاربر هم‌زمان در یک مغازه حداکثر یک بلیت فعال (`WAITING`/`CALLED`) می‌تواند داشته باشد.
- `shop_checkin_offers(id, shop_location_id, title_fa, reward_description_fa, qr_secret_hash, max_redemptions_per_user, active, expires_at)`
- `shop_checkin_redemptions(id, offer_id, shop_location_id, user_id, redeemed_at)` — ضد تکرار بیش از سقف مجاز (`max_redemptions_per_user`) و نیازمند کد QR معتبر مغازه.

## Steps

1. مهاجرت DB (`V31`) برای `shop_waitlist_tickets`، `shop_checkin_offers` و `shop_checkin_redemptions`.
2. سرویس صف زنده با شمارهٔ نوبت افزایشی، برآورد زمان انتظار بر اساس تعداد افراد در صف و جلوگیری از ثبت تکراری.
3. سرویس پیشنهادهای Check-In با اعتبارسنجی هش QR مغازه و محدودیت سقف استفادهٔ هر کاربر.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای صف زنده و Check-In.

## Verification

- تست جلوگیری از دریافت دو بلیت هم‌زمان در یک مغازه و محاسبهٔ صحیح برآورد زمان انتظار؛
- تست اعتبارسنجی کد QR و مسدودسازی دریافت بیش از سقف `max_redemptions_per_user`.

## Done when

- [x] صف زندهٔ حضوری با مدیریت نوبت و تخمین زمان انتظار کار می‌کند.
- [x] پیشنهادهای Check-In حضوری با تأیید QR و سقف ضدسوءاستفاده تست شده‌اند.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `654bc3a`): `V31__shop_waitlist_and_checkin_offers.sql`, `WaitlistDomain.kt`, `WaitlistEntities.kt`, `WaitlistService.kt`, `WaitlistController.kt` (public DTO omits `qrSecretHash`), `WaitlistTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `WaitlistModels.kt`, `WaitlistApi.kt`, `WaitlistRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- صدور پیشنهاد Check-In بدون اعتبارسنجی QR یا بدون محدودیت تکرار؛
- ذخیرهٔ رمز QR مغازه به‌صورت plaintext.
