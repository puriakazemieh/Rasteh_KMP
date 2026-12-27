# Task 13E — جستجوی ذخیره‌شده، هشدار هوشمند و فید کشف محلی

**Status:** DONE — 2026-12-27  
**Risk:** Low/Medium  
**Dependencies:** Tasks 08, 09, 13  
**Benchmark Sources:** دیوار (Divar)، رینگ (Ring.ir)

## Outcome

کاربر بتواند جستجوهای فیلترشدهٔ خود (مثل «کابل افشان ۲.۵ در لاله‌زار زیر ۳۰۰ هزار تومان») را ذخیره کند و هنگام ثبت آفر جدید یا موجودشدن کالا اعلان هوشمند بگیرد؛ همچنین فروشنده جریان ثبت سریع کم‌اصطکاک (Quick-Post) برای افزودن آفر جدید در کمتر از ۳۰ ثانیه داشته باشد.

## Core contract & invariants

- `saved_searches(id, user_id, query_normalized, filters_json, notify_enabled, last_notified_at, created_at)` — سقف تعداد per user (مثلاً ۲۰ جستجوی ذخیره‌شده) برای جلوگیری از abuse.
- matcher دوره‌ای که آفرهای جدید/تازه‌تأییدشده را با `saved_searches` تطبیق می‌دهد و از طریق `notification_outbox` (فاز ۱۳) با سقف اعلان روزانه (digest) ارسال می‌کند.
- Quick-Post فروشنده همچنان همهٔ invariantهای فاز ۰۷ (فروشگاه فعال، عضویت، `SaleMode`، `Long IRR`) را enforce می‌کند — اصطکاک کم به‌معنای دورزدن کیفیت نیست!

## Steps

1. مهاجرت DB برای `saved_searches` و `local_discovery_feed_items`.
2. API ذخیره، ویرایش، حذف و لیست جستجوهای ذخیره‌شده با سقف امن per user.
3. job تطبیق آفرهای جدید/موجودشده با جستجوهای ذخیره‌شده و ارسال digest از طریق `notification_outbox`.
4. API فید کشف محلی (`/api/v1/feed/local?cityId=&clusterId=`) شامل تازه‌ترین آفرهای تأییدشده، فروشگاه‌های تازه فعال‌شده و تخفیف‌های محلی (paginated).
5. جریان Quick-Post در پنل فروشنده (انتخاب از محصول مرجع + قیمت + حالت فروش + تأیید یک‌لمسی).
6. UI کلاینت برای ذخیرهٔ جستجو از `SearchScreen` و نمایش فید کشف محلی.

## Verification

- تست سقف تعداد جستجوهای ذخیره‌شده per user؛
- تست عدم ارسال اعلان تکراری (digest dedupe)؛
- تست Quick-Post که آفر `BUYABLE` بدون قیمت/موجودی را رد می‌کند.

## Done when

- [x] کاربر می‌تواند جستجوی فیلترشده ذخیره کند و اعلان موجودشدن بگیرد.
- [x] فید کشف محلی paginated و محدود به آفرهای معتبر و تازه است.
- [x] فروشنده می‌تواند در کمتر از ۳۰ ثانیه آفر جدید با رعایت invariantها ثبت کند.

## Execution evidence (2026-12-27)

- **Server commits:** `9611d37` (`V22__saved_searches_and_local_feed.sql`, `DiscoveryFeedDomain.kt`, `DiscoveryFeedDomainTest.kt`), `62f5880` (`DiscoveryFeedEntities.kt`, `DiscoveryFeedService.kt`, `DiscoveryFeedController.kt`, `SecurityConfig.kt`, `DiscoveryFeedServiceTest.kt`).
- **Server verification:** `.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.discovery.*"` -> `BUILD SUCCESSFUL`.
- **Client verification:** `:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL`.

## STOP conditions

- ارسال push/SMS اسپم برای هر تغییر جزئی بدون digest/dedupe؛
- اجازهٔ ثبت آگهی بدون اتصال به `ShopLocation` و `SaleMode` معتبر.

## Executor prompt

```text
Task 13E را اجرا کن. جستجوی ذخیره‌شده (saved_searches) با سقف per user و matcher دارای digest/dedupe روی notification_outbox، فید کشف محلی paginated، و جریان Quick-Post فروشنده با رعایت کامل invariantهای فاز ۰۷ را پیاده و تست کن.
```
