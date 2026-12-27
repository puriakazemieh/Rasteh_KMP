# Task 13C — بازارچهٔ خدمات محلی، تعرفهٔ شفاف و نوبت‌دهی

**Status:** DONE — 2026-12-27  
**Risk:** Medium/High  
**Dependencies:** Tasks 05, 06, 09, 13B  
**Benchmark Sources:** آچاره (Achareh)، سنجاق (Sanjagh)

## Outcome

راسته علاوه بر کالا، **خدمات تخصصی وابسته به بازار** (مثل برق‌کاری و نصب روشنایی در لاله‌زار، تعمیر موبایل، نصب/حمل مبل) را با ویزارد ساختاریافته، تعرفهٔ پایهٔ شفاف، پروفایل متخصص تأییدشده و نوبت‌دهی (Time-Slot) پوشش دهد.

## Core contract & invariants

- `service_catalog_items(id, category_id, title, base_tariff_minor_units, pricing_type: FIXED|ESTIMATE|QUOTE_ONLY, warranty_days)`
- `specialist_profiles(id, user_id, shop_location_id NULLABLE, verified, skills_json, service_areas_json)`
- `service_bookings(id, user_id, service_item_id, specialist_id, slot_start, slot_end, status, estimated_minor_units, completion_code_hash, idempotency_key)`
  - وضعیت‌ها: `REQUESTED → ASSIGNED → IN_PROGRESS → COMPLETED | CANCELLED | DISPUTED`.
  - کد تأیید اتمام کار یک‌بارمصرف (مشابه کد بازدید فاز ۰۹) برای ثبت `WVLO` و فعال‌سازی ضمانت پیگیری.
  - پرداخت آنلاین خدمت تا تکمیل گیت PSP فاز ۱۲ غیرفعال (تسویه حضوری/ثبت رسید).

## Steps

1. مدل و مهاجرت DB برای کاتالوگ خدمات، تعرفهٔ پایه، پروفایل متخصص و نوبت‌دهی.
2. ویزارد چندمرحله‌ای تعریف خدمت (دسته → زیرخدمت → جزئیات/عکس → بازهٔ زمانی → برآورد شفاف تعرفه).
3. موتور تطبیق متخصصان تأییدشده بر اساس شهر/محله و ظرفیت زمانی بدون double-booking.
4. کد یک‌بارمصرف اتمام کار + ثبت ضمانت پیگیری (`warranty_days`) و اتصال به صف پشتیبانی فاز ۱۳.
5. اتصال صفحهٔ محصول به خدمات مکمل (مثلاً زیر خرید لوستر/کابل: «نیاز به نصاب تأییدشده دارید؟»).
6. UI کلاینت برای ثبت خدمت، انتخاب بازهٔ زمانی، و پنل متخصص.

## Verification

- تست جلوگیری از double-booking برای یک بازهٔ زمانی متخصص؛
- تست محاسبهٔ تعرفهٔ پایه با `Long IRR`؛
- تست یک‌بارمصرف بودن کد اتمام خدمت و تولید `WVLO`؛
- تست دسترسی متخصص فقط به سفارش‌های خودش.

## Done when

- [x] کاتالوگ خدمات محلی با تعرفهٔ پایهٔ شفاف و ویزارد ثبت فعال است.
- [x] نوبت‌دهی بدون تداخل زمانی و با پروفایل متخصص تأییدشده کار می‌کند.
- [x] اتمام کار با کد یک‌بارمصرف، ضمانت پیگیری و امتیاز تأییدشده ثبت می‌شود.
- [x] پیشنهاد خدمت مکمل روی صفحات کالای مرتبط نمایش داده می‌شود.

## Execution evidence (2026-12-27)

- **Server commits:** `d9058c9` (`V20__local_services_and_bookings.sql`, `LocalServicesDomain.kt`, `LocalServicesDomainTest.kt`), `17d0dd1` (`LocalServicesEntities.kt`, `LocalServicesService.kt`, `LocalServicesController.kt`, `SecurityConfig.kt`, `LocalServicesServiceTest.kt`).
- **Server verification:** `.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.localservice.*"` -> `BUILD SUCCESSFUL`.
- **Client verification:** `:core:data:compileKotlinJvm :core:data:compileKotlinJs :feature:bazaar:compileKotlinJvm :feature:bazaar:compileKotlinJs` -> `BUILD SUCCESSFUL`.

## STOP conditions

- نمایش متخصص بدون احراز هویت در نتایج عمومی؛
- دریافت آنلاین اجرت خدمت قبل از گیت حقوقی/PSP فاز ۱۲.

## Executor prompt

```text
Task 13C را اجرا کن. لایه خدمات محلی وابسته به بازار (الهام از آچاره و سنجاق) شامل کاتالوگ خدمات با تعرفه پایه Long IRR، پروفایل متخصص تأییدشده، نوبت‌دهی بدون double-booking، کد یک‌بارمصرف اتمام کار و اتصال به صفحات محصول را بساز. تست تداخل زمان، دسترسی و کد یک‌بارمصرف الزامی است.
```
