# Task 08 — جستجو، کشف محلی و SEO

**Status:** DONE — 2026-12-27 (operational validation noted in server `docs/phase-08-manual-validation.md`)  
**Planned at:** client `2a53bcf` / server `66c83ed`  
**Risk:** Medium/High  
**Dependencies:** Tasks 06 and 07

## Outcome

کاربر با عبارت فارسی و context مکانی به فروشگاه/محصول تازه برسد، علت رتبه را بفهمد و صفحات عمومی از Web قابل index باشند.

## Current evidence

- server queryهای unbounded و `%query%` دارد؛
- marketplace APIها اغلب `List` بدون pagination هستند؛
- shop lat/lng و PostGIS کامل نیست؛
- Web development JS artifact است و indexability واقعی اثبات نشده؛
- search UI freshness/ranking explanation کامل ندارد.

## Search contract

ورودی:

- normalized query؛
- city/cluster/location یا lat/lng + radius؛
- entity type shop/product؛
- category، offer mode، open now، freshness، price range؛
- cursor/page size سقف‌دار.

خروجی هر result:

- relevance identifiers؛
- distance؛
- open state؛
- verification/freshness؛
- available modes؛
- `rankingReasons[]` قابل‌نمایش؛
- sponsored flag صریح.

## Persian normalization

- `ی/ي`, `ک/ك`؛
- اعداد فارسی/عربی/لاتین؛
- نیم‌فاصله و فاصله؛
- diacritics؛
- brand aliases و typo dictionary با audit؛
- حفظ original برای نمایش.

## Steps

1. search intent/query schema و zero-result taxonomy تعریف کن.
2. PostgreSQL FTS/`pg_trgm` + PostGIS index و ranking v1.
3. projection query paginated و query plan budget.
4. ranking signals: relevance, distance, open, verified, freshness, response/stock health و exploration.
5. sponsored نتیجه جدا، label و سقف سهم.
6. search analytics privacy-aware: query، result count، click/high-intent/outcome.
7. UI map/list، filter قابل‌فهم، reason chip و stale/no-result recovery.
8. Web SEO spike: بررسی کن Compose Web فعلی semantic/indexable هست یا خیر.
9. اگر نیست، ADR برای SSR/prerender/public catalog shell بساز؛ API canonical را reuse کن.
10. URL hierarchy: city/cluster/category/shop/product؛ canonical، sitemap، robots، noindex.
11. structured data مناسب و valid؛ thin page تولید نشود.
12. performance/load test با dataset pilot و رشد 10x.

## SEO acceptance

- page HTML بدون اجرای JavaScript باید title/description/heading/content اصلی و لینک canonical داشته باشد؛
- shop/product URL پایدار و shareable؛
- `LocalBusiness`, `Product`, `Offer`, `BreadcrumbList` فقط با داده واقعی؛
- unavailable/stale state صادقانه؛
- private/account/admin pages noindex؛
- filter combinations محدود و allowlisted.

## Verification

- normalization golden corpus فارسی؛
- relevance regression query set؛
- geo distance/cluster boundary؛
- pagination stability؛
- sponsored separation؛
- no-result fallback؛
- EXPLAIN/index budget؛
- rendered HTML/structured-data validation؛
- Web performance and accessibility smoke.

## Done when

- [x] search paginated و indexed است.
- [x] ranking reasons در API/UI قابل‌مشاهده‌اند.
- [x] freshness و verified signals رتبه را اثر می‌دهند.
- [x] zero-result و search analytics تعریف شده‌اند.
- [x] public Web pages بدون JS indexable و canonical هستند.
- [x] sponsored placement شفاف و جداست.

## Execution evidence (2026-12-27)

- **Server commits:** `2e20b33` (PersianTextNormalizer + V12 migration), `23be481` (paginated `/api/v1/search`, SearchScorer, sponsored cap, search_events analytics), `d48d9a1` (ADR 0006 + `/p/products/{id}`, `/p/shops/{id}`, `/robots.txt`, `/sitemap.xml` + `docs/phase-08-manual-validation.md`).
- **Server verification:** `.\gradlew.bat --no-daemon test --tests "com.kazemieh.rasteh.search.*"` -> `BUILD SUCCESSFUL`.
- **Client verification:** `:core:data:compileKotlinJvm :core:data:compileKotlinJs` -> `BUILD SUCCESSFUL` (including fixed pre-existing `PageMetadata` mapping in `CanonicalMarketplaceRepositoryImpl.kt`).
- **Web SEO decision:** ADR 0006 accepted — server-rendered public catalog shell from Spring Boot for no-JS indexability with escaped HTML/JSON-LD and `robots.txt` disallowing private/admin/account routes.
- **Follow-up hardening (2026-12-27):** server `6a395ec` (V13 city/cluster columns, SQL push-down `SearchQueryRepository`, normalization backfill in `V13` & `CanonicalMarketplaceBackfillService`), `b4afa6d` (`BreadcrumbList` JSON-LD + `/p/cities/{id}` & `/p/clusters/{id}` SSR pages + sitemap), and `PersianSearchGoldenCorpusTest` (13/13 search tests green); client `b54440d` (`SearchScreen.kt` fresh-only chip, ranking-reason chips, zero-result recovery & pagination), `bef4729` (Koin DI wiring in `networkModule.kt`/`dataModule.kt` + `PersianNormalizerTest`). Client `:core:common:jvmTest :core:data:compileKotlinJvm :feature:bazaar:compileKotlinJvm :feature:bazaar:compileKotlinJs` -> `BUILD SUCCESSFUL`.

## STOP conditions

- اگر Compose Web فعلی indexability را برآورده نمی‌کند، SEO را با meta tag نمایشی DONE نکن؛ SSR/prerender decision لازم است.
- اگر location consent نیست، precise geo را اجبار نکن.
- اگر search quality dataset نیست، ML/recommendation اضافه نکن.

## Executor prompt

```text
Task 08 را اجرا کن. PostgreSQL FTS/pg_trgm/PostGIS، normalization فارسی، pagination و ranking قابل‌توضیح بساز. freshness/verification/distance را در result و UI نشان بده و sponsored را جدا برچسب بزن. indexability Web را با HTML بدون JavaScript اثبات کن؛ اگر Compose Web کافی نیست ADR و public SSR/prerender shell بساز، نه ترفند meta. relevance corpus، query plan و structured-data tests را اجرا کن.
```
