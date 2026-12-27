# Task 13R — عمده‌فروشی B2B، نرخ پلکانی (MOQ) و پیش‌فاکتور رسمی

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 07, 10, 13B  
**Benchmark Sources:** Faire (US B2B Wholesale), بازارهای عمده‌فروشی ایران (بازار بزرگ، لاله‌زار، چارسو، صالح‌آباد)

## Outcome

بخش عظیمی از بازارهای واقعی ایران عمده‌فروشی و خرید همکار (B2B) است. فروشگاه‌ها بتوانند **جدول نرخ پلکانی (Tiered MOQ Pricing)** با اعداد صحیح `Long IRR` تعریف کنند و خریداران تجاری/سازمانی **پیش‌فاکتور رسمی دارای مهلت اعتبار (Proforma Invoice)** دریافت و در صورت نیاز تکرار سفارش کنند.

## Core contract & invariants

- `wholesale_price_tiers(id, offer_id, shop_location_id, min_quantity, unit_price_minor_units BIGINT)`
  - پلکان‌ها باید نزولی در قیمت واحد باشند (تعداد بیشتر ← قیمت واحد کمتر یا مساوی) و `min_quantity >= 2`.
- `b2b_proforma_invoices(id, invoice_number UNIQUE, shop_location_id, buyer_user_id, buyer_business_name, lines_json, subtotal_minor_units BIGINT, tax_minor_units BIGINT, total_minor_units BIGINT, status: ISSUED|ACCEPTED|EXPIRED|CANCELLED, valid_until, created_at)`
  - تمام محاسبات سطرها، مالیات و جمع کل صرفاً با `Long` (ریال) و `Math.multiplyExact` / `Math.addExact` انجام می‌شود.

## Steps

1. مهاجرت DB (`V35`) برای `wholesale_price_tiers` و `b2b_proforma_invoices`.
2. موتور محاسبهٔ قیمت پلکانی (`WholesalePricingEngine`) و سرویس صدور/قبول پیش‌فاکتور با مهلت اعتبار (`validUntil`).
3. API مدیریت پلکان‌های عمده برای فروشنده و API صدور/مشاهده/قبول پیش‌فاکتور برای خریدار B2B.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای عمده‌فروشی و پیش‌فاکتور.

## Verification

- تست انتخاب صحیح پلکان قیمتی بر اساس تعداد و رد پلکان غیرنزولی؛
- تست محاسبهٔ دقیق جمع پیش‌فاکتور با `Long IRR` و رد قبول پیش‌فاکتور منقضی‌شده.

## Done when

- [x] قیمت‌گذاری پلکانی عمده (MOQ) با صحت ریاضی `Long IRR` پیاده و تست شده است.
- [x] صدور و مدیریت چرخهٔ حیات پیش‌فاکتور رسمی B2B با انقضای زمان‌دار کار می‌کند.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `10e0b04`): `V35__b2b_wholesale_tiers_and_proforma.sql`, `WholesaleDomain.kt`, `WholesaleEntities.kt`, `WholesaleService.kt`, `WholesaleController.kt`, `WholesaleTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `WholesaleModels.kt`, `WholesaleApi.kt`, `WholesaleRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- استفاده از `Float/Double` در محاسبهٔ سطرها یا مالیات پیش‌فاکتور؛
- اجازهٔ قبول پیش‌فاکتور پس از عبور از `valid_until`.
