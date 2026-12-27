# Task 13K — فیلترهای پارامتریک تخصصی و بهینه‌ساز سبد چندکالایی

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 07, 08, 13A  
**Benchmark Sources:** Geizhals.de (Parametric Filters & Merklisten), idealo.de, ایمالز

## Outcome

خریدار در دسته‌های فنی و تخصصی (الکتریکی، ابزار، قطعات، دیجیتال، لوازم خانگی) بتواند بر اساس **مشخصات پارامتریک دقیق** (مثلاً توان، ولتاژ، ابعاد، سایز، جنس) جستجو کند و لیست خرید چندقلمی خود را در **بهینه‌ساز سبد محلی (Basket Optimizer)** وارد کند تا کم‌هزینه‌ترین تک‌مغازه یا ترکیب حداکثر ۲ مغازه در همان راسته با مبلغ دقیق `Long IRR` محاسبه شود.

## Core contract & invariants

- `category_spec_definitions(id, category_id, spec_key, label_fa, data_type: NUMBER|ENUM|BOOLEAN, unit_fa, filterable)`
- `offer_spec_values(id, offer_id, spec_key, numeric_value, text_value)`
- `shopping_lists(id, user_id, title, items_json, updated_at)`
- **بهینه‌ساز سبد (`LocalBasketOptimizer`):**
  - محاسبهٔ هزینهٔ کل صرفاً با `Long` (ریال) — هرگز `Float/Double` در جمع مبالغ؛
  - مقایسهٔ دو حالت: (۱) **خرید یکجا از یک مغازه** (کمترین رفت‌وآمد) و (۲) **تقسیم حداکثر بین ۲ مغازه در یک راسته** (کمترین قیمت کل) با نمایش دقیق اقلام ناموجود.

## Steps

1. مهاجرت DB (`V28`) برای `category_spec_definitions`، `offer_spec_values` و `shopping_lists`.
2. پیاده‌سازی موتور فیلتر پارامتریک و `LocalBasketOptimizer` با آزمون دقیق روی لیست‌های چندقلمی و حالت‌های ناقص.
3. API مدیریت لیست خرید و اجرای بهینه‌ساز سبد (`POST /api/v1/basket-optimizer/evaluate`).
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای فیلتر پارامتریک و بهینه‌ساز سبد.

## Verification

- تست فیلتر پارامتریک بازه‌ای (`min..max`) و مقادیر گسسته بدون خطای نوع داده؛
- تست `LocalBasketOptimizer` روی سبد چندقلمی با بررسی دقیق `Long IRR` و گزارش اقلام ناموجود.

## Done when

- [x] فیلتر پارامتریک تخصصی برای دسته‌های فنی آماده و تست شده است.
- [x] بهینه‌ساز سبد چندکالایی (تک‌مغازه در برابر دو مغازه در یک راسته) با محاسبهٔ دقیق `Long IRR` کار می‌کند.
- [x] کلاینت KMP به APIهای لیست خرید و بهینه‌ساز متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `1ee7521`): `V28__parametric_filters_and_basket_optimizer.sql`, `BasketOptimizerDomain.kt`, `BasketOptimizerEntities.kt`, `BasketOptimizerService.kt`, `BasketOptimizerController.kt`, `BasketOptimizerTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `BasketOptimizerModels.kt`, `BasketOptimizerApi.kt`, `BasketOptimizerRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- استفاده از `Float/Double` در جمع قیمت‌های سبد؛
- پیشنهاد مغازه‌های `stale` یا ناموجود به‌عنوان گزینهٔ بهینه بدون هشدار صریح.
