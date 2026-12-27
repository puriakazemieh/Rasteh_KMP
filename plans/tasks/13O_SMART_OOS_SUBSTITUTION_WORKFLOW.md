# Task 13O — جایگزین هوشمند کالای ناموجود با تأیید زمان‌دار خریدار

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 09, 12, 13I  
**Benchmark Sources:** Instacart (Out-of-Stock Replacements), دیجی‌کالا جت

## Outcome

هنگامی که یک قلم از رزرو یا سفارش محلی در مغازه تمام می‌شود، به‌جای لغو ناگهانی کل سفارش یا جایگزینی خودسرانه، فروشنده **جایگزین دقیق با اختلاف قیمت شفاف `Long IRR`** پیشنهاد دهد و خریدار در پنجرهٔ زمانی مشخص آن را تأیید یا رد کند (یا طبق ترجیح پیش‌فرض خریدار عمل شود).

## Core contract & invariants

- `order_substitution_preferences(order_id PK, buyer_user_id, policy: ASK_BUYER|CLOSEST_SPEC_SAME_OR_LOWER_PRICE|CANCEL_ITEM)`
- `substitution_proposals(id, order_id, shop_location_id, original_offer_id, proposed_offer_id, proposed_title_fa, original_price_minor_units BIGINT, proposed_price_minor_units BIGINT, price_delta_minor_units BIGINT, status: PENDING|APPROVED|REJECTED|EXPIRED, expires_at, decided_at, created_at)`
  - محاسبهٔ `price_delta_minor_units = proposed - original` با عدد صحیح `Long IRR` (بدون `Float/Double`).
  - هیچ جایگزینی با قیمت بالاتر هرگز بدون تأیید صریح خریدار (`APPROVED`) مجاز نیست!
  - پس از عبور از `expires_at`، پیشنهاد به‌طور خودکار `EXPIRED` می‌شود و تغییر قیمت اعمال نمی‌شود.

## Steps

1. مهاجرت DB (`V32`) برای `order_substitution_preferences` و `substitution_proposals`.
2. پیاده‌سازی ماشین حالت پیشنهاد جایگزین با قید «عدم افزایش قیمت بدون تأیید صریح» و انقضای زمان‌دار.
3. API ثبت ترجیح جایگزینی، ثبت پیشنهاد توسط فروشنده و تأیید/رد توسط خریدار.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای جریان جایگزینی هوشمند.

## Verification

- تست محاسبهٔ دقیق `priceDeltaMinorUnits` با `Long IRR`؛
- تست جلوگیری از اعمال خودکار جایگزین گران‌تر و انقضای خودکار پس از `expiresAt`.

## Done when

- [x] جریان پیشنهاد و تأیید جایگزین کالای ناموجود با پنجرهٔ زمانی و `Long IRR` پیاده و تست شده است.
- [x] هیچ جایگزین گران‌تری بدون تأیید صریح خریدار اعمال نمی‌شود.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `fd6cbe1`): `V32__smart_oos_substitution.sql`, `SubstitutionDomain.kt`, `SubstitutionEntities.kt`, `SubstitutionService.kt`, `SubstitutionController.kt`, `SubstitutionTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `SubstitutionModels.kt`, `SubstitutionApi.kt`, `SubstitutionRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- جایگزینی خودکار کالای گران‌تر بدون رضایت صریح خریدار؛
- تغییر مبلغ سفارش بدون ثبت رکورد audit در `substitution_proposals`.
