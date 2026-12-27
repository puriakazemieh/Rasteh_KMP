# Task 13I — لجستیک محلی همان‌روز و اتصال پیک همکار

**Status:** DONE  
**Risk:** Medium/High  
**Dependencies:** Tasks 06, 09, 12, 13  
**Benchmark Sources:** شیپور (ارسال همکار)، آچاره (بازهٔ زمانی)، اسنپ‌باکس/الوپیک

## Outcome

در کنار مدل پیش‌فرض «تحویل حضوری در مغازه (Pickup-First)»، فروشگاه‌های واجد شرایط بتوانند **ارسال محلی همان‌روز** (پیک خود فروشگاه یا آداپتور پیک همکار درون‌شهری) را با بازهٔ زمانی شفاف، هزینهٔ دقیق `IRR` و کد یک‌بارمصرف تحویل (POD) ارائه دهند.

## Core contract & invariants

- `fulfillment_shipments(id, order_id, shop_location_id, mode: SHOP_PICKUP|MERCHANT_COURIER|PARTNER_COURIER, partner_name, partner_tracking_id, delivery_fee_minor_units, slot_start, slot_end, status, pod_code_hash, pod_verified_at, created_at)`
  - وضعیت‌ها: `CREATED → DISPATCH_REQUESTED → PICKED_UP → IN_TRANSIT → DELIVERED | FAILED | RETURNED`.
- رابط `CourierPartnerAdapter` با پیاده‌سازی پیش‌فرض fail-closed تا زمان اتصال قرارداد شریک ارسال (مثلاً اسنپ‌باکس/الوپیک).
- کد تحویل یک‌بارمصرف (`pod_code_hash`) مانع ثبت تحویل صوری می‌شود و پس از تحویل، سفارش به `COMPLETED` می‌رود.

## Steps

1. مهاجرت DB برای `fulfillment_shipments` و `shop_delivery_zones` (شعاع/محله و هزینهٔ دقیق `Long IRR`).
2. سرویس محاسبهٔ هزینهٔ ارسال بر اساس محله/فاصله (بدون `Float/Double` در مبلغ نهایی).
3. ماشین حالت `fulfillment_shipments` + تأیید تحویل با کد یک‌بارمصرف (`pod_code_hash`) بدون replay.
4. رابط پلاگینی `CourierPartnerAdapter` + آداپتور webhook امن با اعتبارسنجی امضا و idempotency.
5. UI انتخاب روش تحویل (حضوری رایگان در مغازه / پیک محلی همان‌روز با بازهٔ زمانی) و ردیابی وضعیت تحویل.

## Verification

- تست ماشین حالت ارسال و جلوگیری از replay کد تحویل؛
- تست محاسبهٔ هزینهٔ ارسال با `Long IRR`؛
- تست idempotency webhook وضعیت پیک همکار.

## Done when

- [x] تحویل حضوری (Pickup) و ارسال محلی همان‌روز با هزینهٔ دقیق و بازهٔ زمانی پشتیبانی می‌شوند.
- [x] تأیید تحویل با کد یک‌بارمصرف و بدون امکان replay کار می‌کند.
- [x] آداپتور پیک همکار به‌صورت پلاگین fail-closed و با webhook idempotent آماده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `e4c045e`): `V26__local_logistics_and_dispatch.sql`, `LocalLogisticsDomain.kt`, `LocalLogisticsEntities.kt`, `LocalLogisticsService.kt`, `LocalLogisticsController.kt`, `app.logistics.partner-courier-enabled=false`, `LocalLogisticsTest.kt` (`.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.logistics.*"` -> `BUILD SUCCESSFUL`).
- Client (`Rasteh_KMP`): `LocalLogisticsModels.kt`, `LocalLogisticsApi.kt`, `LocalLogisticsRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- افزودن ارسال چندمرسولهٔ سراسری (خارج از تمرکز محلی/همان‌روز)؛
- اعتماد به webhook پیک بدون اعتبارسنجی امضا و idempotency.

## Executor prompt

```text
Task 13I را اجرا کن. لجستیک محلی همان‌روز شامل shop_delivery_zones با Long IRR، ماشین حالت fulfillment_shipments، کد یک‌بارمصرف تحویل (POD) بدون replay، و رابط fail-closed CourierPartnerAdapter با webhook idempotent را پیاده و تست کن.
```
