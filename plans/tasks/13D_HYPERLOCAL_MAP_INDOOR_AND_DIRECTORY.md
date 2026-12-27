# Task 13D — دایرکتوری غنی محلی، ساعت کاری و نقشهٔ محله‌ای

**Status:** NOT STARTED  
**Risk:** Medium  
**Dependencies:** Tasks 06, 08, 13  
**Benchmark Sources:** بهترینو (Behtarino)، نشان/بلد، Google Business Profile

## Outcome

صفحهٔ هر فروشگاه و هر محله/راسته به یک دایرکتوری محلی کامل تبدیل شود: وضعیت لحظه‌ای «الان باز است / تا X دقیقه دیگر می‌بندد»، ویژگی‌های فیزیکی (پارکینگ، نزدیکی مترو، کارت‌خوان، طبقه/راهرو)، جستجوی نقشه‌محور و صفحات سئوی indexable برای `شهر × محله × صنف`.

## Core contract & invariants

- `shop_opening_hours(shop_location_id, day_of_week 0..6, open_time, close_time, is_closed, special_note)` + تعطیلات خاص.
- `shop_amenities(shop_location_id, has_parking, near_metro, accepts_card, wheelchair_accessible, wholesale_available, retail_available)`.
- محاسبهٔ `openNow` در منطقهٔ زمانی `Asia/Tehran` (با پشتیبانی از شیفت دو‌تکه‌ای صبح/عصر بازارهای ایران!).
- فیلتر `openNow=true` در `GET /api/v1/search` و نمایش آن در `rankingReasons[]`.

## Steps

1. مهاجرت DB برای `shop_opening_hours` (با پشتیبانی چندبازه در روز) و `shop_amenities`.
2. سرویس محاسبهٔ دقیق `openNow` و `nextStateChangeAt` با timezone `Asia/Tehran` و تست زمان‌های مرزی/تعطیلات.
3. افزودن فیلتر `openNow` و `amenities` به `SearchQueryRepository` و `SearchScorer` (فاز ۰۸).
4. افزودن صفحات سئوی SSR جدید در `PublicSeoController`: `/p/cities/{cityId}/neighborhoods/{neighborhoodId}` و `/p/cities/{cityId}/categories/{categoryId}` همراه با `LocalBusiness` JSON-LD شامل `openingHoursSpecification`.
5. به‌روزرسانی UI فروشگاه و جستجو با چیپ «الان باز است»، نمایش ویژگی‌های مکانی و نمای نقشه/لیست محله‌ای.

## Verification

- تست شیفت دو‌تکه‌ای بازار (مثلاً ۹ تا ۱۳ و ۱۵ تا ۲۰) و نیمه‌شب/تعطیلات با `Clock` ثابت؛
- تست فیلتر `openNow=true` در جستجو؛
- تست خروجی HTML و `openingHoursSpecification` JSON-LD در صفحات SSR بدون JS.

## Done when

- [ ] ساعت کاری دو‌تکه‌ای و وضعیت لحظه‌ای «الان باز است» دقیق کار می‌کند.
- [ ] فیلتر `openNow` و ویژگی‌های مکانی در جستجو و رتبه‌بندی فعال‌اند.
- [ ] صفحات سئوی `شهر × محله × صنف` با JSON-LD کامل و sitemap تولید می‌شوند.
- [ ] نمای نقشه/لیست و چیپ‌های مکانی در کلاینت در دسترس‌اند.

## STOP conditions

- فرض timezone سرور به‌جای `Asia/Tehran` برای ساعات کاری بازارهای ایران؛
- ساخت صفحات سئوی خالی (thin pages) برای محله‌های بدون فروشگاه.

## Executor prompt

```text
Task 13D را اجرا کن. ساعات کاری دوتکه‌ای با timezone Asia/Tehran، ویژگی‌های مکانی فروشگاه (shop_amenities)، فیلتر openNow در جستجو، و صفحات SSR سئوی محله/دسته با openingHoursSpecification JSON-LD را پیاده کن. تست با Clock ثابت برای بازه‌های مرزی الزامی است.
```
