# Task 13J — ابزارهای دیده‌شدن شفاف، تخفیف محلی و اکوسیستم پلاگین

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 08, 10, 12, 13H  
**Benchmark Sources:** دیوار (نردبان/فوری/کنار دیوار)، شیپور (ویتامین)، تخفیفان (تخفیف محلی)

## Outcome

زیرساخت درآمدزایی سالم و اکوسیستم باز راسته ساخته شود: (۱) ابزارهای دیده‌شدن شفاف برای فروشندگان (نردبان/فوری/تخفیف محلی زمان‌دار) با برچسب واضح و سقف سهم در نتایج جستجو؛ (۲) درگاه پلاگین و پارتنرهای بیرونی (**«کنار راسته»** مشابه «کنار دیوار») با OAuth scoped، webhook و audit کامل.

## Core contract & invariants

- **ابزارهای دیده‌شدن (`sponsored_placements` & `local_flash_deals`):**
  - فقط فروشگاه‌های فعال، تأییدشده و با `stale = false` مجاز به خرید/فعال‌سازی boost هستند (فروشگاه بی‌کیفیت یا کالای ناموجود نمی‌تواند با پول بالا بیاید!).
  - سقف سهم اسپانسری در هر صفحهٔ جستجو (`MAX_SPONSORED_SHARE = 0.2` از فاز ۰۸) و برچسب اجباری `SPONSORED` هرگز نقض نشود.
  - تخفیف محلی زمان‌دار باید قیمت پایهٔ ثبت‌شده در `offer_price_history` (فاز `13A`) را واقعی نشان دهد (ضد تخفیف صوری!).
- **اکوسیستم پلاگین («کنار راسته»):**
  - `ecosystem_partners(id, name, client_id, client_secret_hash, scopes_json, webhook_url, active)`
  - `partner_installations(id, partner_id, shop_location_id, granted_scopes_json, consented_by_user_id, revoked_at)`
  - اصل least privilege: هر پارتنر فقط به scopeهایی که مالک فروشگاه صریحاً تأیید کرده دسترسی دارد و هر فراخوانی audit می‌شود.

## Steps

1. مهاجرت DB برای `sponsored_placements`، `local_flash_deals`، `ecosystem_partners` و `partner_installations`.
2. سرویس boost/تخفیف محلی با گیت کیفیت فروشنده (`verified && !stale`)، بررسی ضد تخفیف صوری با `offer_price_history`، و اتصال به `SearchService`.
3. سرویس مدیریت پارتنرها و نصب پلاگین توسط مالک فروشگاه (consent ledger + revocation فوری).
4. API مدیریت boost و تخفیف محلی در پنل فروشنده + گزارش شفاف تعداد نمایش و کلیک معتبر (بدون افشای PII کاربران).
5. UI کلاینت: بخش «تخفیف‌های امروز راسته» با برچسب شفاف و مدیریت پلاگین‌های متصل در تنظیمات فروشگاه.

## Verification

- تست رد فعال‌سازی boost برای فروشگاه تأییدنشده یا آفر `stale`؛
- تست حفظ سقف `20%` اسپانسری و برچسب `SPONSORED` در جستجو؛
- تست جلوگیری از تخفیف صوری (قیمت قبل از تخفیف غیرواقعی)؛
- تست revocation فوری دسترسی پارتنر و ثبت audit.

## Done when

- [x] ابزارهای نردبان/تخفیف محلی فقط برای عرضهٔ تازه و تأییدشده و با برچسب شفاف فعال‌اند.
- [x] مکانیزم ضد تخفیف صوری با تاریخچهٔ قیمت (`13A`) کار می‌کند.
- [x] زیرساخت پلاگین («کنار راسته») با OAuth scoped، رضایت مالک، revocation و audit آماده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `2b4d7aa`): `V27__promotions_and_kenar_rasteh.sql`, `EcosystemPromotionDomain.kt` (`PromotionEligibilityGuard`, `AntiFakeDiscountValidator`, `PartnerScopeGuard`), `EcosystemPromotionEntities.kt`, `EcosystemPromotionService.kt`, `EcosystemPromotionController.kt`, `EcosystemPromotionTest.kt` (`.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.ecosystem.*"` -> `BUILD SUCCESSFUL`).
- Client (`Rasteh_KMP`): `EcosystemPromotionModels.kt`, `EcosystemPromotionApi.kt`, `EcosystemPromotionRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- نمایش نتیجهٔ اسپانسری بدون برچسب شفاف یا شکستن سقف `20%`؛
- اعطای دسترسی سراسری (unscoped) به پارتنر بیرونی.

## Executor prompt

```text
Task 13J را اجرا کن. ابزارهای دیده‌شدن شفاف (sponsored_placements و local_flash_deals مقید به verified & !stale و ضد تخفیف صوری با offer_price_history) و زیرساخت اکوسیستم پلاگین «کنار راسته» (scoped OAuth، consent، revocation و audit) را پیاده و تست کن.
```
