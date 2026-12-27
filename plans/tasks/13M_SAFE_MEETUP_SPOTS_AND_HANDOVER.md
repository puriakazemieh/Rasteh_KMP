# Task 13M — نقاط تحویل امن بازار/پاساژ و چک‌لیست ملاقات حضوری

**Status:** DONE  
**Risk:** Low/Medium  
**Dependencies:** Tasks 06, 09, 13F  
**Benchmark Sources:** OfferUp (Community MeetUp Spots), Kleinanzeigen.de (Safe Handover)

## Outcome

برای خریدهای حضوری با ارزش بالا (موبایل، لپ‌تاپ، قطعات گران، طلا و لوازم تخصصی)، نقاط عمومی و امن تأییدشده در بازارها و پاساژها (**Safe MeetUp Spots** مانند کیوسک حراست، اطلاعات پاساژ یا ورودی اصلی روشن و مجهز به دوربین) تعریف شوند تا خریدار و فروشنده با یک کلیک در چت قرار تحویل بگذارند و چک‌لیست سلامت کالا را ثبت کنند.

## Core contract & invariants

- `safe_meetup_spots(id, cluster_id, title_fa, address_hint, latitude, longitude, has_cctv, has_security_desk, active_hours_fa, verified, active)`
- `handover_appointments(id, conversation_id, reservation_id, spot_id, buyer_user_id, seller_user_id, scheduled_at, status: PROPOSED|CONFIRMED|BUYER_ARRIVED|COMPLETED|CANCELLED, checklist_json, updated_at)`
- فقط نقاط `verified = true && active = true` قابل انتخاب به‌عنوان «نقطهٔ امن راسته» هستند.

## Steps

1. مهاجرت DB (`V30`) برای `safe_meetup_spots` و `handover_appointments`.
2. سرویس مدیریت نقاط امن بازار و ماشین حالت قرار تحویل حضوری (`PROPOSED → CONFIRMED → BUYER_ARRIVED → COMPLETED | CANCELLED`).
3. API عمومی لیست نقاط امن هر راسته/پاساژ و API ثبت/تأیید قرار تحویل و چک‌لیست بررسی کالا.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای نقاط تحویل امن و قرار ملاقات.

## Verification

- تست ماشین حالت قرار تحویل و جلوگیری از انتخاب نقطهٔ تأییدنشده؛
- تست دسترسی فقط طرفین قرار (خریدار یا فروشنده) برای تغییر وضعیت.

## Done when

- [x] نقاط تحویل امن تأییدشده برای راسته‌ها و پاساژها قابل جستجو و انتخاب هستند.
- [x] ماشین حالت قرار ملاقات حضوری و چک‌لیست تحویل با تست کامل کار می‌کند.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `a848a66`): `V30__safe_meetup_spots_and_handover.sql`, `SafeMeetupDomain.kt`, `SafeMeetupEntities.kt`, `SafeMeetupService.kt`, `SafeMeetupController.kt`, `SafeMeetupTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `SafeMeetupModels.kt`, `SafeMeetupApi.kt`, `SafeMeetupRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- نمایش نقاط تأییدنشده با برچسب «نقطهٔ امن راسته»؛
- افشای موقعیت زندهٔ کاربر به افراد غیرمرتبط با قرار.
