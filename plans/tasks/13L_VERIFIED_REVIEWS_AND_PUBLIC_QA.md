# Task 13L — نقد و بررسی تأییدشده و پرسش‌وپاسخ عمومی مغازه و کالا

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 09, 13, 13H  
**Benchmark Sources:** Check24.de (Geprüfte Bewertungen), Google Business Profile Q&A, Yelp

## Outcome

سیستم نظر و پرسش‌وپاسخ راسته به استاندارد **نقدهای تأییدشده (Verified Reviews)** ارتقا یابد؛ به‌طوری که هر نظر بر اساس مدرک واقعی سیستم (`VERIFIED_PURCHASE`، `VERIFIED_VISIT` یا `UNVERIFIED`) برچسب شفاف بخورد، معیارهای تفکیکی (صداقت قیمت، صحت موجودی، برخورد فروشنده) ثبت شوند و بخش **پرسش‌وپاسخ عمومی** با پاسخ رسمی فروشنده فعال باشد.

## Core contract & invariants

- `verified_reviews(id, user_id, shop_location_id, offer_id, verification_type: VERIFIED_PURCHASE|VERIFIED_VISIT|UNVERIFIED, reference_id, price_honesty_score, stock_accuracy_score, service_score, comment, merchant_reply, merchant_replied_at, created_at)`
  - هر کاربر برای هر `(reference_type, reference_id)` حداکثر یک نقد تأییدشده می‌تواند ثبت کند (جلوگیری از بمباران امتیاز).
  - میانگین اصلی نمایش داده‌شده در کارت فروشگاه وزن‌دار به نفع نقدهای تأییدشده است و سهم نقد تأییدشده شفاف اعلام می‌شود.
- `public_qa_questions(id, shop_location_id, offer_id, asker_user_id, question_text, status: PUBLISHED|HIDDEN, created_at)` و `public_qa_answers(id, question_id, author_user_id, is_official_merchant, answer_text, created_at)`.

## Steps

1. مهاجرت DB (`V29`) برای `verified_reviews`، `public_qa_questions` و `public_qa_answers`.
2. سرویس ثبت نقد تأییدشده (با بررسی یکتایی مرجع و جلوگیری از ثبت نقد مالک برای مغازهٔ خودش) + پاسخ رسمی فروشنده.
3. سرویس و API پرسش‌وپاسخ عمومی (`GET/POST /api/v1/shops/{id}/qa`) با فیلتر ضداسپم و علامت `isOfficialMerchant`.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای نقد تأییدشده و پرسش‌وپاسخ.

## Verification

- تست جلوگیری از نقد تکراری روی یک مرجع و جلوگیری از خودامتیازدهی فروشنده؛
- تست تفکیک و محاسبهٔ دقیق نرخ نقدهای تأییدشده در پاسخ عمومی.

## Done when

- [x] نقدها با تفکیک `VERIFIED_PURCHASE` / `VERIFIED_VISIT` / `UNVERIFIED` و زیرمعیارهای شفاف ثبت و محاسبه می‌شوند.
- [x] پرسش‌وپاسخ عمومی با تفکیک پاسخ رسمی فروشنده کار می‌کند.
- [x] کلاینت KMP متصل و برای JVM و JS کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `40fd705`): `V29__verified_reviews_and_public_qa.sql`, `VerifiedReviewDomain.kt`, `VerifiedReviewEntities.kt`, `VerifiedReviewService.kt`, `VerifiedReviewController.kt`, `VerifiedReviewTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `VerifiedReviewModels.kt`, `VerifiedReviewApi.kt`, `VerifiedReviewRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- ترکیب پنهانی نظرات تأییدنشده با نظرات تأییدشده بدون نمایش تفکیک؛
- اجازهٔ حذف دلخواه نقد منفی توسط فروشنده (فقط از طریق صف moderation).
