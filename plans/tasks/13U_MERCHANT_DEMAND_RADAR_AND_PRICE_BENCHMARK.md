# Task 13U — رادار تقاضای بی‌پاسخ و هوش رقابت قیمتی فروشنده

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 08, 10, 13A  
**Benchmark Sources:** Google Local Inventory Insights, idealo.de Merchant Analytics, ترب

## Outcome

به فروشندگان راسته یک مزیت داده‌ای واقعی داده شود: **رادار تقاضای بی‌پاسخ (Demand Radar)** که نشان می‌دهد مشتریان در راسته/محلهٔ آن‌ها دنبال چه کالاهایی گشته‌اند و موجودی کم یا صفر بوده است، همراه با **جایگاه رقابت قیمتی** هر آفر در مقایسه با میانهٔ بازار محلی — با رعایت سخت‌گیرانهٔ **k-anonymity** (بدون افشای هیچ دادهٔ شخصی کاربران).

## Core contract & invariants

- `local_demand_signals(id, city_id, cluster_id, normalized_query, search_count, zero_result_count, window_date)`
  - **قانون حریم خصوصی (`k-anonymity`):** هیچ کوئری با `search_count < 5` در رادار فروشنده نمایش داده نمی‌شود تا امکان شناسایی فردی جستجوکننده وجود نداشته باشد!
- `shop_price_competitiveness`: محاسبهٔ جایگاه قیمتی هر آفر فروشنده نسبت به حداقل و میانهٔ محلی (`BELOW_MEDIAN | AT_MEDIAN | ABOVE_MEDIAN` + درصد اختلاف دقیق با حساب `Long IRR`).

## Steps

1. مهاجرت DB (`V38`) برای `local_demand_signals`.
2. پیاده‌سازی `DemandRadarService` با اعمال اجباری `MIN_K_ANONYMITY = 5` و محاسبه‌گر `PriceCompetitivenessAnalyzer`.
3. API پنل فروشنده برای دریافت تقاضای بی‌پاسخ راسته و گزارش رقابت قیمتی (`GET /api/v1/shops/{id}/insights/demand-radar`).
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای رادار تقاضا و تحلیل قیمت.

## Verification

- تست فیلتر اجباری `k-anonymity` (کوئری‌های با `search_count < 5` هرگز برگردانده نشوند)؛
- تست محاسبهٔ دقیق درصد اختلاف قیمت با `Long IRR` و بدون تقسیم بر صفر.

## Done when

- [x] رادار تقاضای بی‌پاسخ با اعمال سخت‌گیرانهٔ `k-anonymity >= 5` آماده و تست شده است.
- [x] تحلیل رقابت قیمتی فروشنده در برابر بازار محلی کار می‌کند.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `8a21db5`): `V38__merchant_demand_radar.sql`, `DemandRadarDomain.kt`, `DemandRadarEntities.kt`, `DemandRadarService.kt`, `DemandRadarController.kt`, `DemandRadarTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `DemandRadarModels.kt`, `DemandRadarApi.kt`, `DemandRadarRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- نمایش کوئری‌های کم‌تکرار (`< 5`) یا هرگونه شناسهٔ کاربری در پنل فروشنده؛
- افشای آمار فروش یا قیمت داخلی رقبای خاص به تفکیک نام مغازه بدون دادهٔ عمومی.
