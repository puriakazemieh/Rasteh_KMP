# بستهٔ راهبری و اجرای پروژهٔ «راسته»

این پوشه خروجی ممیزی فنی، محصولی، طراحی و آمادگی انتشار پروژه است. هدف آن فقط «پیشنهاد» نیست؛ هر مرحله به یک برنامهٔ مستقل، قابل‌آزمون و قابل‌تحویل تبدیل شده تا یک عامل هوش مصنوعی بتواند آن را به‌ترتیب اجرا کند، مدرک ارائه دهد و وضعیت را تیک بزند.

## خط مبنا

| مورد | مقدار |
|---|---|
| تاریخ ممیزی اولیه | 2026-08-02 |
| تاریخ آخرین هم‌ترازی وضعیت | 2026-12-28 |
| مخزن کلاینت | `C:\Users\p.kazemiyeh\StudioProjects\Rasteh_KMP` |
| SHA مبنای کلاینت (پیش از این کامیت) | `9ed63da` |
| مخزن سرور | `C:\Users\p.kazemiyeh\StudioProjects\Rasteh_Kotlin_Spring_Boot` |
| SHA سرور | `350510f` (توسعه‌یافته روی `66c83ed`) |
| وضعیت اعتبارسنجی کلاینت | **71/71 تست سبز** در **30** فایل تست روی **18** ماژول JVM (شامل `MockEngine` برای تمام **17/17** API و تست **17/17** ریپازیتوری بنچمارکی با `safeHttpCall`)؛ بیلد اندروید (`assembleDebug`): `31,207,779 B`؛ بیلد تولید وب با `splitChunks` (۵ چانک موازی) + `skiko.wasm` preload + Brotli-11 (`17m 25s` + `prune-web-dist.ps1`): `19,830,251 B` خام / `5,922,416 B` gzip / **`4,423,407 B` br (`~4.22 MiB`)**؛ `11` صفحهٔ `MasterDetailLayout`؛ `22/22` مسیر زندهٔ `CapabilitiesHub`؛ `ZERO_CARMILLA_REFS`؛ `ZERO_PERSIAN_LITERALS_IN_FEATURE_BAZAAR`؛ عملیات نوشتاری واقعی در `13H/13M/13Q/13T/13V` |
| وضعیت اعتبارسنجی سرور | **160/160 تست سبز** در **78** suite؛ Flyway **`V0`–`V40`** (۴۱ مهاجرت، `175` جدول public، `ddl-auto=validate`)؛ `ShopOwnershipGuard` + تست IDOR روی ۱۰ کنترلر فروشنده؛ `bootJar` RC: `85,615,431 B` (`SHA-256: 767A1FC8...`) |
| تمرین بازیابی محلی Docker PG | `postgres:16-alpine`؛ بوت سرور `16,404 ms`؛ `/actuator/health` و `/actuator/health/readiness` هر دو `200 UP` (رفع P0 `MailHealthIndicator`)؛ `pg_dump -Fc` در `350 ms` (`443,070 B`)؛ `pg_restore` با **`RTO=5.44 s`** (`5,444 ms`)؛ تطابق `175/175` جدول و checksumهای Flyway |
| محدودیت مهم | گیت‌های بیرونی همچنان باز هستند: فاز `11` (تست دستگاهی TalkBack/VoiceOver و UX پایلوت)، فاز `12` (`BLOCKED`؛ قرارداد حقوقی/مالی و سندباکس واقعی زرین‌پال، `live-payments-enabled=false`)، فاز `14` (DNS/TLS/HSTS، امضای AAB/iOS، PITR مدیریت‌شده، alertهای on-call و بیلد Docker در CI)، فاز `15` (مصاحبه‌های میدانی و ۲ cohort زندهٔ لاله‌زار) |

> هشدار: با وجود سبز بودن تمام تست‌های خودکار، تمرین `pg_restore` محلی و تکمیل مهاجرت‌های `V0`–`V40`، تا بسته شدن گیت‌های بیرونی (به‌ویژه فاز `12`، زیرساخت/امضای فاز `14` و پایلوت فاز `15`) حکم انتشار عمومی و دریافت پول واقعی همچنان **NO-GO** است.

## نتیجهٔ راهبردی در یک جمله

راسته باید «لایهٔ دیجیتال یک بازار واقعی» باشد: فروشگاه فیزیکی تأییدشده، مکان دقیق، کالای واقعاً قابل‌مشاهده، قیمت/موجودی زمان‌دار، و انتخاب روشن میان `SHOWCASE`، `RESERVABLE` و `BUYABLE`؛ نه نسخهٔ کوچک‌تر دیوار، ترب یا باسلام.

## ترتیب خواندن

1. [گزارش وضعیت فعلی](./CURRENT_STATE_AUDIT.md)
2. [استراتژی محصول و تحلیل رقبا](./PRODUCT_AND_COMPETITIVE_STRATEGY.md)
3. [بنچمارک عمیق رقبای ایرانی (دیوار، شیپور، بهترینو، رینگ، ترب، آچاره، سنجاق)](./COMPETITIVE_BENCHMARK_DEEP_DIVE.md)
4. [معماری هدف](./TARGET_SYSTEM_DESIGN.md)
4. [ممیزی طراحی و تجربه کاربری](./DESIGN_AUDIT.md)
5. [آمادگی انتشار](./RELEASE_READINESS.md)
6. [پرامپت مادر اجرا](./MASTER_EXECUTION_PROMPT.md)
7. برنامه‌های مستقل داخل [`tasks/`](./tasks/)

## قرارداد وضعیت

- `[ ] NOT STARTED`: هیچ پیاده‌سازی پذیرفته‌شده‌ای انجام نشده است.
- `[-] IN PROGRESS`: یک عامل در حال اجراست؛ لینک branch/commit و مدرک باید ثبت شود.
- `[?] BLOCKED`: مانع بیرونی یا تصمیم محصولی وجود دارد؛ دلیل و مالک تصمیم باید نوشته شود.
- `[x] DONE`: تمام معیارهای پذیرش، تست‌ها، مهاجرت و مستندات تکمیل شده‌اند.

عامل اجراکننده فقط پس از ثبت شواهد قابل‌بازتولید مجاز است وضعیت را `DONE` کند. «کد نوشته شد»، «بیلد روی دستگاه من پاس شد» یا «به نظر درست است» معیار اتمام نیست.
checkbox این جدول و فیلد `Status` داخل فایل همان task باید در هر تغییر به‌صورت هم‌زمان به‌روزرسانی شوند؛ اختلاف این دو وضعیت، خود یک مانع اجراست.

## نقشهٔ اجرایی

| وضعیت | شناسه | برنامه | وابسته به | خروجی اصلی |
|---|---:|---|---|---|
| [x] | 00 | [قفل تصمیم‌ها و خط مبنا](./tasks/00_DECISIONS_AND_BASELINE.md) | — | ADR، قرارداد API، دامنهٔ MVP، baseline |
| [x] | 01 | [رفع فوری نقص‌های امنیتی و مالی](./tasks/01_CRITICAL_SECURITY_AND_FINANCE.md) | 00 | مالکیت سفارش، مبلغ پرداخت، callback، هم‌زمانی |
| [x] | 02 | [محیط‌ها، secrets، session و logging](./tasks/02_ENVIRONMENTS_SECRETS_AND_SESSIONS.md) | 00 | dev/stage/prod، HTTPS، secure storage، redaction |
| [x] | 03 | [مهاجرت DB، تست و observability پایه](./tasks/03_DATABASE_TESTS_AND_OBSERVABILITY.md) | 00 | Flyway، Testcontainers، CI gates، tracing/metrics |
| [x] | 04 | [یکپارچه‌سازی دامنهٔ marketplace](./tasks/04_UNIFY_MARKETPLACE_DOMAIN.md) | 01،03 | حذف دوگانگی محصول/سفارش/نظر/ذخیره |
| [x] | 05 | [هویت، عضویت فروشگاه و بازاریاب](./tasks/05_IDENTITY_MEMBERSHIP_AND_FIELD_AGENT.md) | 01،04 | نقش‌های پلتفرم و فروشگاه، maker-checker، audit |
| [x] | 06 | [مکان، فروشگاه، claim و onboarding](./tasks/06_LOCATION_SHOP_AND_ONBOARDING.md) | 05 | گراف بازار/پاساژ/واحد، تأیید و claim |
| [x] | 07 | [کاتالوگ، Offer، واریانت و موجودی](./tasks/07_CATALOG_OFFERS_AND_INVENTORY.md) | 04،06 | سه mode فروش، freshness SLA، import و media |
| [x] | 08 | [جستجو، کشف محلی و SEO](./tasks/08_SEARCH_DISCOVERY_AND_SEO.md) | 06،07 | رتبه‌بندی قابل‌توضیح، صفحات indexable، Persian normalization |
| [x] | 09 | [تجربهٔ مصرف‌کننده و اعتماد](./tasks/09_CONSUMER_TRUST_AND_RESERVATION.md) | 05،07،08 | save/follow، رزرو/quote، review معتبر، report |
| [x] | 10 | [پنل فروشنده، ادمین و بازاریاب](./tasks/10_VENDOR_ADMIN_AND_AGENT_WORKSPACES.md) | 05،06،07 | workspace نقش‌محور با least privilege |
| [-] | 11 | [بازطراحی، RTL، responsive و accessibility](./tasks/11_DESIGN_RESPONSIVE_ACCESSIBILITY.md) | 00 | design system منسجم و UX واقعی هر پلتفرم |
| [?] | 12 | [خرید تک‌فروشگاهی، پرداخت و تسویه](./tasks/12_SINGLE_SHOP_COMMERCE.md) | 01،04،07،09 | order state machine، idempotency، pickup/refund/dispute |
| [x] | 13 | [رسانه، اعلان، پشتیبانی و moderation](./tasks/13_MEDIA_NOTIFICATIONS_AND_MODERATION.md) | 05،07،09 | storage/CDN، notification، queue پشتیبانی و abuse |
| [x] | 13A | [هوش قیمت، مقایسهٔ چندفروشگاهی و تاریخچهٔ قیمت](./tasks/13A_PRICE_INTELLIGENCE_AND_COMPARISON.md) | 07،08،13 | مقایسه قیمت (ترب)، نمودار قیمت، هشدار افت قیمت |
| [x] | 13B | [استعلام قیمت گروهی (RFQ) و پیشنهاد رقابتی](./tasks/13B_MULTI_QUOTE_RFQ_AND_REVERSE_BIDDING.md) | 06،09،13 | یک درخواست ← چند پیشنهاد قیمت در راسته (سنجاق) |
| [x] | 13C | [بازارچهٔ خدمات محلی، تعرفهٔ شفاف و نوبت‌دهی](./tasks/13C_LOCAL_SERVICES_TARIFFS_AND_BOOKING.md) | 05،06،09،13B | خدمات نصب/تعمیر با تعرفه پایه و Time-Slot (آچاره) |
| [x] | 13D | [دایرکتوری غنی محلی، ساعت کاری و نقشهٔ محله‌ای](./tasks/13D_HYPERLOCAL_MAP_INDOOR_AND_DIRECTORY.md) | 06،08،13 | «الان باز است»، امکانات مکانی، سئوی محله (بهترینو) |
| [x] | 13E | [جستجوی ذخیره‌شده، هشدار هوشمند و فید کشف محلی](./tasks/13E_SMART_ALERTS_SAVED_SEARCHES_AND_FEED.md) | 08،09،13 | ذخیره جستجو، هشدار موجودشدن، Quick-Post (دیوار/رینگ) |
| [x] | 13F | [حریم خصوصی تماس، ضدکلاهبرداری چت و پرداخت امن](./tasks/13F_CHAT_PRIVACY_ANTI_SCAM_AND_SAFE_DEAL.md) | 09،12،13 | ضدکلاهبرداری چت، مسدودسازی، Safe Deal پارتنری (دیوار/شیپور) |
| [x] | 13G | [اتصال خودکار فید فروشگاه/POS و ویترین حرفه‌ای](./tasks/13G_MERCHANT_FEED_SYNC_AND_STOREFRONT_PRO.md) | 07،10،13 | sync خودکار سایت/POS، کلکسیون، پورتفولیو، QR (ترب/شیپور/باسلام) |
| [x] | 13H | [کارت امتیاز فروشنده، نشان‌های اعتماد و ضمانت](./tasks/13H_SELLER_SCORECARD_TRUST_AND_GUARANTEE.md) | 06،07،09،13 | Seller Scorecard واقعی، نشان‌های چندلایه، پیگیری شکایت (ترب/باسلام) |
| [x] | 13I | [لجستیک محلی همان‌روز و اتصال پیک همکار](./tasks/13I_LOCAL_LOGISTICS_PICKUP_AND_DISPATCH.md) | 06،09،12،13 | پیک محلی، بازه زمانی، POD یک‌بارمصرف، آداپتور پیک (شیپور/آچاره) |
| [x] | 13J | [ابزارهای دیده‌شدن شفاف، تخفیف محلی و اکوسیستم پلاگین](./tasks/13J_PROMOTIONS_BOOSTS_AND_OPEN_ECOSYSTEM.md) | 08،10،12،13H | نردبان/تخفیف ضدتقلب + پلاگین «کنار راسته» (دیوار/شیپور/تخفیفان) |
| [x] | 13K | [فیلترهای پارامتریک تخصصی و بهینه‌ساز سبد چندکالایی](./tasks/13K_PARAMETRIC_FILTERS_AND_BASKET_OPTIMIZER.md) | 07،08،13A | فیلتر فنی پارامتریک + بهینه‌ساز سبد (Geizhals.de / ایمالز) |
| [x] | 13L | [نقد و بررسی تأییدشده و پرسش‌وپاسخ عمومی مغازه و کالا](./tasks/13L_VERIFIED_REVIEWS_AND_PUBLIC_QA.md) | 09،13،13H | نقد تأییدشده معامله/مراجعه + Q&A رسمی (Check24.de / Google Q&A) |
| [x] | 13M | [نقاط تحویل امن بازار/پاساژ و چک‌لیست ملاقات حضوری](./tasks/13M_SAFE_MEETUP_SPOTS_AND_HANDOVER.md) | 06،09،13F | نقاط تحویل امن پاساژ + قرار حضوری (OfferUp / Kleinanzeigen) |
| [x] | 13N | [صف زندهٔ مغازه (Waitlist) و پیشنهادهای Check-In حضوری](./tasks/13N_SHOP_WAITLIST_AND_CHECKIN_OFFERS.md) | 06،09،13D | صف نوبت زنده + پیشنهاد Check-In با QR (Yelp / Thumbtack) |
| [x] | 13O | [جایگزین هوشمند کالای ناموجود با تأیید زمان‌دار خریدار](./tasks/13O_SMART_OOS_SUBSTITUTION_WORKFLOW.md) | 09،12،13I | جایگزینی شفاف بدون افزایش قیمت خودسرانه (Instacart / دیجی‌کالا جت) |
| [x] | 13P | [حلقهٔ محله‌ای تأییدشده و منتخب همسایه‌ها](./tasks/13P_NEIGHBORHOOD_CIRCLES_AND_LOCAL_FAVES.md) | 06،13D،13H | حلقه محله‌ای و رأی فصلی ضدتقلب (Nebenan.de / Nextdoor) |
| [x] | 13Q | [بسته‌های مازاد و حراج پایان روز محلی](./tasks/13Q_SURPLUS_BAGS_AND_LOCAL_CLEARANCE.md) | 06،09،13A،13J | بسته مازاد/ته‌انباری با پنجره تحویل (Too Good To Go / تخفیفان) |
| [x] | 13R | [عمده‌فروشی B2B، نرخ پلکانی (MOQ) و پیش‌فاکتور رسمی](./tasks/13R_B2B_WHOLESALE_TIERS_AND_PROFORMA.md) | 07،10،13B | نرخ پلکانی MOQ و پیش‌فاکتور رسمی بازار عمده (Faire / لاله‌زار) |
| [x] | 13S | [باشگاه وفاداری محله‌ای، کارت مهر دیجیتال و معرفی همسایه](./tasks/13S_LOCAL_LOYALTY_STAMP_CARDS_AND_REFERRALS.md) | 09،13N | کارت مهر دیجیتال غیرپولی + معرفی ضدتقلب (Square/Yelp / باسلام) |
| [x] | 13T | [ابزارهای چت تجاری، کارت آفر درون‌چت و پاسخ خودکار](./tasks/13T_STRUCTURED_COMMERCE_CHAT_AND_AUTOMATION.md) | 09،13D،13F | پاسخ آماده، Auto-Away تهران و کارت آفر چت (Kleinanzeigen / باسلام) |
| [x] | 13U | [رادار تقاضای بی‌پاسخ و هوش رقابت قیمتی فروشنده](./tasks/13U_MERCHANT_DEMAND_RADAR_AND_PRICE_BENCHMARK.md) | 08،10،13A | تقاضای بی‌پاسخ محلی با k-anonymity (Google LIA / idealo) |
| [x] | 13V | [نقشهٔ داخلی چندطبقهٔ پاساژ و راهنمای آفلاین بازار](./tasks/13V_INDOOR_PASSAGE_DIRECTORY_AND_OFFLINE_PACK.md) | 06،13D | دایرکتوری طبقه/راهرو/پلاک + بسته آفلاین (Google Indoor / نشان) |
| [-] | 14 | [زیرساخت تولید، تطبیق و انتشار چهار پلتفرم](./tasks/14_PRODUCTION_AND_PLATFORM_RELEASES.md) | 02،03،11،12،13،13A–13V | production runbook و انتشار gated |
| [-] | 15 | [پایلوت، analytics، رشد و درآمد](./tasks/15_PILOT_GROWTH_AND_MONETIZATION.md) | 08،09،10،14 | اجرای یک micro-cluster، WVLO و go/no-go |

## وابستگی کلان

```mermaid
flowchart LR
  A["00 تصمیم‌ها و baseline"] --> B["01 امنیت و مالی"]
  A --> C["02 محیط و session"]
  A --> D["03 DB، تست، مشاهده‌پذیری"]
  B --> E["04 دامنه واحد"]
  D --> E
  E --> F["05 هویت و عضویت"]
  F --> G["06 مکان و onboarding"]
  G --> H["07 catalog/offer/inventory"]
  H --> I["08 search/SEO"]
  I --> J["09 trust/reservation"]
  H --> K["10 workspaceها"]
  A --> L["11 design/accessibility"]
  J --> M["12 commerce"]
  J --> P["13 media/notification/moderation"]
  M --> N["14 production/release"]
  P --> Q["13A-13J قابلیت‌های بنچمارک بازار ایران"]
  Q --> N
  C --> N
  D --> N
  L --> N
  I --> O["15 pilot/growth"]
  J --> O
  K --> O
  N --> O
```

## قواعد تغییر این برنامه

1. هر تصمیمی که قرارداد دامنه، پول، نقش‌ها یا مسئولیت حقوقی پلتفرم را عوض می‌کند باید ADR جدید داشته باشد.
2. هیچ task پایین‌دستی با دورزدن وابستگی‌ها شروع نشود، مگر با waiver مکتوب شامل ریسک و rollback.
3. تغییرات کاربر در worktree متعلق به کاربر است؛ عامل نباید آن‌ها را حذف یا بازنویسی کند.
4. هر migration باید forward-only، قابل rehearsal و دارای برنامهٔ rollback/roll-forward باشد.
5. secrets، credentialهای دمو و دادهٔ شخصی نباید در log، prompt، screenshot یا commit بازتولید شوند.
6. هر فاز با معیار نتیجه بسته می‌شود، نه با تاریخ تقویمی یا تعداد فایل تغییرکرده.
