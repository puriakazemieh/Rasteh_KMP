# Task 13P — حلقهٔ محله‌ای تأییدشده و منتخب همسایه‌ها

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 06, 13D, 13H  
**Benchmark Sources:** Nebenan.de (Neighborhood Circles), Nextdoor (Neighborhood Faves)

## Outcome

اعتماد محلی با لایهٔ **حلقهٔ محله‌ای (Neighborhood Circle)** تقویت شود: کاربران هر محله بتوانند بهترین فروشگاه‌ها و متخصصان محلهٔ خود را نامزد و انتخاب کنند («منتخب همسایه‌ها») و اطلاعیه‌های رسمی بازار/محله را بدون نویز و اسپم دریافت کنند.

## Core contract & invariants

- `neighborhood_circles(id, city_id, district_slug UNIQUE, name_fa, active)`
- `neighborhood_fave_votes(id, circle_id, category_slug, shop_location_id, voter_user_id, season_key, created_at)`
  - هر کاربر در هر `(circle_id, category_slug, season_key)` حداکثر **یک رأی** دارد (ضد دست‌کاری و تقلب).
  - مالک فروشگاه نمی‌تواند به فروشگاه خودش رأی دهد.
- `neighborhood_bulletins(id, circle_id, author_user_id, title_fa, body_fa, bulletin_type: BAZAAR_HOURS|LOCAL_EVENT|HOLIDAY_NOTICE, published_at, expires_at)` — بدون افشای شماره تلفن یا آدرس منزل کاربران.

## Steps

1. مهاجرت DB (`V33`) برای `neighborhood_circles`، `neighborhood_fave_votes` و `neighborhood_bulletins`.
2. سرویس رأی‌گیری «منتخب همسایه‌ها» با قید یک رأی در هر فصل/دسته و مسدودسازی خودرأیی فروشنده + لیدربورد شفاف.
3. API عمومی لیست حلقه‌های محله، نتایج منتخب همسایه‌ها و اطلاعیه‌های فعال محله/بازار.
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای حلقهٔ محله‌ای و منتخب همسایه‌ها.

## Verification

- تست جلوگیری از رأی تکراری در یک فصل و جلوگیری از رأی مالک به مغازهٔ خودش؛
- تست فیلترشدن اطلاعیه‌های منقضی‌شده در فید محله.

## Done when

- [x] رأی‌گیری «منتخب همسایه‌ها» با محافظت ضدتقلب و رتبه‌بندی فصلی کار می‌کند.
- [x] اطلاعیه‌های محله‌ای بدون افشای PII کاربران ارائه می‌شوند.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `7ecf7f5`): `V33__neighborhood_circles_and_local_faves.sql`, `NeighborhoodEntities.kt`, `NeighborhoodService.kt`, `NeighborhoodController.kt`, `NeighborhoodTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `NeighborhoodModels.kt`, `NeighborhoodApi.kt`, `NeighborhoodRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- افشای آدرس دقیق یا هویت خصوصی رأی‌دهندگان در پاسخ عمومی؛
- امکان رأی چندباره توسط یک کاربر در یک فصل/دسته.
