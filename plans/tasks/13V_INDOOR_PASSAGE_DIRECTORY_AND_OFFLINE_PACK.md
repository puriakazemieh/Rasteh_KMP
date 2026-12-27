# Task 13V — نقشهٔ داخلی چندطبقهٔ پاساژ و راهنمای آفلاین بازار

**Status:** DONE  
**Risk:** Medium  
**Dependencies:** Tasks 06, 13D  
**Benchmark Sources:** Google Indoor Maps, نشان/بلد, پاساژها و بازارهای مسقف ایران (علاءالدین، چارسو، بازار بزرگ، پایتخت)

## Outcome

بزرگ‌ترین چالش خرید حضوری در پاساژهای چندطبقه و بازارهای مسقف ایران، **پیداکردن دقیق طبقه، راهرو و پلاک مغازه در محیط‌های با آنتن‌دهی ضعیف** است. در این فاز ساختار **دایرکتوری چندطبقهٔ داخلی (Building → Floor → Corridor → Unit/Pelak)**، راهنمای مسیریابی داخلی (نزدیک‌ترین ورودی/آسانسور/پله‌برقی) و **بستهٔ راهنمای آفلاین پاساژ (Offline Directory Pack)** با نسخه‌گذاری و checksum ساخته می‌شود.

## Core contract & invariants

- `indoor_buildings(id, cluster_id, name_fa, floors_count, entrances_json, pack_version, updated_at)`
- `indoor_unit_locations(id, building_id, shop_location_id UNIQUE, floor_number, corridor_name_fa, unit_number, nearest_entrance_fa, has_elevator_access, notes_fa)`
- **بستهٔ آفلاین (`OfflineBuildingPack`):**
  - شامل فهرست فشردهٔ طبقات، راهروها، پلاک‌ها و ساعات کاری با `packVersion` و `sha256Checksum` برای کش مطمئن روی گوشی در زمان قطع یا ضعف اینترنت داخل پاساژ؛
  - بدون هیچ دادهٔ خصوصی یا توکن در بستهٔ عمومی آفلاین.

## Steps

1. مهاجرت DB (`V39`) برای `indoor_buildings` و `indoor_unit_locations`.
2. سرویس مدیریت نقشهٔ داخلی چندطبقه، جستجو بر اساس طبقه/پلاک و تولید بستهٔ آفلاین نسخه‌دار با checksum.
3. API عمومی دایرکتوری داخلی پاساژ (`GET /api/v1/indoor/buildings/{id}/offline-pack` و جستجوی واحدها).
4. لایهٔ کلاینت KMP (`domain`/`network`/`data`) و DI برای نقشهٔ داخلی و دانلود بستهٔ آفلاین.

## Verification

- تست تولید بستهٔ آفلاین با `sha256Checksum` معتبر و به‌روزرسانی `packVersion` هنگام تغییر واحدها؛
- تست فیلتر صحیح بر اساس طبقه (`floorNumber`) و جستجوی پلاک (`unitNumber`).

## Done when

- [x] ساختار چندطبقهٔ پاساژ (ساختمان، طبقه، راهرو، پلاک، ورودی نزدیک) پیاده و تست شده است.
- [x] بستهٔ راهنمای آفلاین نسخه‌دار با checksum آماده و عمومی است.
- [x] کلاینت KMP متصل و کامپایل شده است.

## Execution evidence

- Server (`Rasteh_Kotlin_Spring_Boot`, commit `e51c57d`): `V39__indoor_passage_directory_and_offline_pack.sql`, `IndoorDirectoryEntities.kt`, `IndoorDirectoryService.kt`, `IndoorDirectoryController.kt`, `IndoorDirectoryTest.kt` -> `BUILD SUCCESSFUL`.
- Client (`Rasteh_KMP`): `IndoorDirectoryModels.kt`, `IndoorDirectoryApi.kt`, `IndoorDirectoryRepositoryImpl.kt`, Koin wiring (`:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`).

## STOP conditions

- گنجاندن PII یا اطلاعات خصوصی فروشنده در بستهٔ آفلاین عمومی؛
- نمایش موقعیت پلاک بدون تفکیک طبقه (`floor_number`).
