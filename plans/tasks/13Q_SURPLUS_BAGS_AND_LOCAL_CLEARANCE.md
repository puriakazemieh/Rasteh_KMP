# Task 13Q — بسته‌های مازاد و حراج پایان روز محلی

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 06, 09, 13A, 13J  
**Benchmark Sources:** Too Good To Go (Surprise Bags Germany), تخفیفان

## Outcome

فروشگاه‌های محلی (نانوایی، شیرینی‌فروشی، پروتئینی، میوه، پوشاک ته‌فصل، یا کالای ویترینی/جعبهٔ باز) بتوانند **بسته‌های مازاد یا حراج پایان روز** را با قیمت واقعی بسیار پایین‌تر (`Long IRR`)، پنجرهٔ زمانی مشخص تحویل حضوری، شمارش معکوس موجودی و افشای اجباری وضعیت کالا (`FRESH_SURPLUS | SEASONAL_CLEARANCE | OPEN_BOX`) عرضه کنند.

## Core contract & invariants

- `surplus_local_bags(id, shop_location_id, title_fa, condition_type: FRESH_SURPLUS|SEASONAL_CLEARANCE|OPEN_BOX, condition_disclosure_fa, original_value_minor_units BIGINT, bag_price_minor_units BIGINT, quantity_total, quantity_remaining, pickup_window_start, pickup_window_end, active, created_at)`
  - قیمت بسته باید حداقل **۳۰٪ ارزان‌تر** از `original_value_minor_units` باشد (`Long IRR` دقیق).
  - برای `OPEN_BOX` متن شفاف افشای وضعیت (`condition_disclosure_fa`) اجباری است.
  - رزرو بسته (`surplus_bag_reservations`) باید به‌صورت اتمیک `quantity_remaining` را کاهش دهد (جلوگیری از oversell) و پس از `pickup_window_end` منقضی شود.

## Steps

1. مهاجرت DB (`V34`) برای `surplus_local_bags` و `surplus_bag_reservations`.
2. سرویس انتشار بستهٔ مازاد با اعتبارسنجی حداقل تخفیف ۳۰٪، افشای وضعیت و رزرو اتمیک با جلوگیری از oversell.
3. API عمومی کشف بسته‌های مازاد فعال امروز در محله/شهر و API رزرو و تحویل حضوری.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای بسته‌های مازاد محلی.

## Verification

- تست رد بسته با تخفیف کمتر از ۳۰٪ یا `OPEN_BOX` بدون افشای وضعیت؛
- تست جلوگیری از oversell هنگام رسیدن `quantity_remaining` به صفر و انقضای پس از پنجرهٔ تحویل.

## Done when

- [x] بسته‌های مازاد و حراج پایان روز با افشای شفاف وضعیت و حداقل تخفیف واقعی کار می‌کنند.
- [x] رزرو اتمیک بدون oversell و با پنجرهٔ تحویل حضوری تست شده است.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `ac09eb5`): `V34__surplus_bags_and_local_clearance.sql`, `SurplusBagDomain.kt`, `SurplusBagEntities.kt`, `SurplusBagService.kt`, `SurplusBagController.kt`, `SurplusBagTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `SurplusBagModels.kt`, `SurplusBagApi.kt`, `SurplusBagRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- فروش کالای ویترینی/دست‌دوم بدون برچسب و توضیح اجباری `OPEN_BOX`؛
- امکان رزرو بیش از `quantity_remaining`.
