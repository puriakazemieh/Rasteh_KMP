# Task 13B — استعلام قیمت گروهی (RFQ) و پیشنهاد رقابتی

**Status:** DONE — 2026-12-27  
**Risk:** Medium  
**Dependencies:** Tasks 06, 09, 13  
**Benchmark Sources:** سنجاق (Sanjagh)، آچاره (Achareh)

## Outcome

کاربر بتواند برای یک کالا یا لیست اقلام (به‌ویژه کالاهای سفارشی، عمده یا بدون قیمت ثابت) **یک درخواست استعلام قیمت (RFQ)** در یک راسته/خوشه ثبت کند و از چندین فروشگاه تأییدشدهٔ نزدیک پیشنهاد قیمت زمان‌دار دریافت، مقایسه و یکی را انتخاب کند.

## Core contract & invariants

- `rfq_requests(id, user_id, city_id, cluster_id, category_id, title, description, quantity, status, expires_at, idempotency_key)`
  - وضعیت‌ها: `OPEN → QUOTED → ACCEPTED | EXPIRED | CANCELLED`.
- `rfq_quotes(id, rfq_id, shop_location_id, responder_user_id, price_minor_units, availability_note, valid_until, status)`
  - یک فروشگاه حداکثر یک پیشنهاد فعال برای هر RFQ (`UNIQUE(rfq_id, shop_location_id)`).
  - فروشنده نمی‌تواند روی RFQ خودش پیشنهاد دهد (self-quote guard).
- پذیرش یک پیشنهاد (`ACCEPTED`) سایر پیشنهادهای همان RFQ را به‌صورت اتمیک `DECLINED` می‌کند و می‌تواند به یک `quote_reservation` (فاز ۰۹) تبدیل شود.

## Steps

1. مهاجرت DB برای `rfq_requests`، `rfq_quotes` و `rfq_attachments` (با استفاده از `media_upload_intents` خصوصی فاز ۱۳).
2. موتور توزیع هدفمند (Fan-out) برای ارسال اعلان RFQ فقط به فروشگاه‌های فعال و تأییدشدهٔ همان خوشه/دسته (با سقف تعداد برای جلوگیری از اسپم).
3. ماشین حالت RFQ و پیشنهادها با تست مالکیت فروشگاه و زمان انقضا.
4. API مشتری: ثبت RFQ (idempotent)، مشاهدهٔ پیشنهادها کنار هم، چت با پیشنهاددهنده، پذیرش یک پیشنهاد.
5. API فروشنده: صندوق ورودی RFQهای خوشه، ارسال/ویرایش پیشنهاد قیمت.
6. UI کلاینت: فرم سادهٔ استعلام گروهی، صفحهٔ مقایسهٔ پیشنهادها و صندوق ورودی فروشنده.
7. رویداد `WVLO` فقط پس از پذیرش پیشنهاد و تأیید بازدید/تحویل (نه صرفاً ارسال پیشنهاد).

## Verification

- تست idempotency ثبت RFQ و محدودیت یک پیشنهاد per shop؛
- تست مسدودسازی self-quote و دسترسی فروشندهٔ غیرمالک؛
- تست اتمیک پذیرش یک پیشنهاد و رد بقیه؛
- تست انقضای خودکار RFQ.

## Done when

- [x] کاربر می‌تواند یک RFQ در راسته/خوشه ثبت کند و چند پیشنهاد قیمت بگیرد.
- [x] فروشندگان تأییدشدهٔ همان خوشه اعلان هدفمند دریافت می‌کنند.
- [x] پذیرش یک پیشنهاد به‌صورت اتمیک و بدون race condition انجام می‌شود.
- [x] چرخهٔ RFQ به تایم‌لاین فعالیت مشتری و WVLO واقعی متصل است.

## Execution evidence (2026-12-27)

- **Server commits:** `b0f1780` (`V19__multi_quote_rfq.sql`, `RfqDomain.kt`, `RfqDomainTest.kt`), `813bf7f` (`RfqEntities.kt`, `RfqService.kt`, `RfqController.kt`, `RfqServiceTest.kt`).
- **Server verification:** `.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.rfq.*"` -> `BUILD SUCCESSFUL`.
- **Client verification:** `:core:data:compileKotlinJvm :core:data:compileKotlinJs :feature:bazaar:compileKotlinJvm :feature:bazaar:compileKotlinJs` -> `BUILD SUCCESSFUL`.

## STOP conditions

- ارسال RFQ به فروشگاه‌های نامرتبط/تأییدنشده به‌صورت اسپم؛
- دریافت بیعانه در جریان RFQ قبل از گیت فاز ۱۲.

## Executor prompt

```text
Task 13B را اجرا کن. سیستم استعلام قیمت گروهی (RFQ) با الهام از سنجاق بساز: ثبت یک درخواست در خوشه/دسته، توزیع هدفمند به فروشگاه‌های تأییدشده، دریافت و مقایسه چند پیشنهاد قیمت با Long IRR، پذیرش اتمیک یک پیشنهاد و اتصال به reservation فاز ۰۹. تست مالکیت، self-quote، idempotency و concurrency بنویس.
```
