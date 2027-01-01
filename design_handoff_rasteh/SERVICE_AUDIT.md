# وضعیت سرویس‌های راسته

نسخهٔ محلی سرور با مهاجرت V41 و رابط‌های جدید به KMP متصل شده است. [سیاست‌های قابل تنظیم و مسیرها](../../Rasteh_Kotlin_Spring_Boot/docs/exchange.md) و [آزمون‌های سرور](evidence/SERVER_TESTS.md) جزئیات را ثبت می‌کنند.

|ردیف|ورود از برنامه|پوشش و محدودیت|
|---|---|---|
|۴۴، ۸۱ تا ۸۸|حساب، ثبت و آگهی‌های من|ثبت، ارسال عکس، مشاهده، پیام و پیشنهاد، ویرایش، سه ارتقا و پایان|
|۱۰۲ تا ۱۰۴|محصول و اقساط من|ثبت سفارش اعتباری، کسر قسط اول، پرداخت و یادآور. تخصیص سقف از نقش مدیر ارشد|
|۱۰۸ تا ۱۱۰|بررسی مدیر و آگهی ردشدهٔ مالک|صف، تاریخچه، گزارش، بررسی، اعتراض و عکس جایگزین|
|۱۱۱ و ۱۱۲|تسویهٔ فروشنده و برداشت‌های مدیریت|ثبت خالص وصولی در کیف پول، برداشت انتخابی، رد و برگشت. واریز واقعی در اختیار بانک و مدیر است|

[آزمون HTTP محلی](integration/README.md) با حساب‌های آزمایشی اجرا شده است. سرویس‌ها در محیط عملیاتی مستقر نشده‌اند. گزارش زیر مربوط به بررسی پیش از تغییر سرور است. نتیجهٔ فعلی برای ردیف‌های جدول بالا جایگزین نتیجهٔ قدیمی می‌شود.

## گزارش تاریخی

##### بررسی ۱۴ مانع در پروژهٔ سرور

این گزارش بر پایهٔ کد محلی Rasteh_Kotlin_Spring_Boot در نسخهٔ `350510f` است. فقط کد و مستندات بررسی شدند. نبودن مسیر در این نسخه دربارهٔ سرویس‌های دیگر یا محیط عملیاتی چیزی را ثابت نمی‌کند. هیچ تغییری در پروژه یا داده‌های سرور انجام نشد.

|ردیف و کلید|آنچه در سرور پیدا شد|رفتار برنامه و نیاز باقی‌مانده|
|---|---|---|
|۴۰ permissions|[مجوزها و اعضا](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/identity/membership/api/IdentityAdminController.kt) با شناسهٔ عددی کاربر و فروشگاه|مجوز جاری، فهرست، دعوت با نقش و لغو عضویت متصل‌اند. فهرست مدیران پلتفرم، تاریخچه و جست‌وجوی مجاز بر اساس تلفن لازم است. تغییر نقش سراسری خودکار انجام نمی‌شود. جست‌وجوی کاربر در [مدیریت کیف پول](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/wallet/api/controller/AdminWalletController.kt) دادهٔ مالی برمی‌گرداند و به این صفحه متصل نشده است.|
|۴۲ shopEdit|[فروشگاه‌های من](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/marketplace/api/ShopController.kt) برای خواندن|ویرایش حافظه‌ای نام، دسته، نشانی، ساعت و تلفن در حساب فروشنده. انتشار به قرارداد به‌روزرسانی مالک، اعتبارسنجی ساعات و کنترل هم‌زمانی نیاز دارد.|
|۴۳ shopQr|[نشانی عمومی](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/search/api/PublicSeoController.kt) بر اساس UUID مکان فروشگاه|QR، کپی و خروجی از شناسهٔ فضای کاری تولید می‌شوند. نشانی از دامنهٔ پیش‌فرض سرور استفاده می‌کند. خواندن تصویر آزموده شد. باز شدن دامنهٔ انتشار آزموده نشد.|
|۴۸ perks|[سبد](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/cart/api/CartController.kt) و [کارت‌های مهر](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/loyalty/api/LoyaltyController.kt) در دسترس مشتری هستند. [مدیریت تخفیف](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/discount/api/AdminDiscountController.kt) مخصوص مدیر است.|نمایش و کپی کد اعمال‌شده و مشاهدهٔ پیشرفت مهر. فهرست کدهای قابل دریافت، تاریخ اعتبار، سقف و حداقل خرید هر پیشنهاد نیاز به پاسخ مخصوص مشتری دارد.|
|۸۵ adPending|[درخواست فروشگاه](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/marketplace/onboarding/OnboardingController.kt) مربوط به ثبت فروشگاه است.|آگهی ارسال نمی‌شود. ثبت یکتا، کد پیگیری و وضعیت بررسی آگهی لازم است.|
|۸۶ activeAd|عملیات کالای فروشگاه به مالک آگهی شخصی تعمیم داده نشد.|فهرست آگهی مالک، ویرایش نسخه‌دار، بازدید، پیشنهاد و ارتباط با پیام‌ها لازم است.|
|۸۷ promoteAd|[پرداخت](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/payment/api/PaymentController.kt) به‌تنهایی ارتقای آگهی را تعریف نمی‌کند.|تعرفه و مدت معتبر، پیش‌فاکتور، تأیید پرداخت و وضعیت اعمال ارتقا لازم است.|
|۸۸ closeAd|قرارداد پایان آگهی شخصی پیدا نشد.|بررسی مالک، دلیل پایان و توقف دریافت پیام‌های تازه باید از سرور تأیید شوند.|
|۱۰۲ credit|[کیف پول](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/wallet/api/controller/WalletController.kt) مانده و برداشت را ارائه می‌دهد.|پرداخت اعتباری غیرفعال است. صلاحیت، سقف و رزرو اعتبار برای سفارش لازم است.|
|۱۰۳ installments|برای سفارش طرح اقساطی پیدا نشد.|مبلغ قطعی، کارمزد، پیش‌پرداخت، موعدها و تأیید شرایط باید از سرور دریافت شوند.|
|۱۰۴ myInstallments|تاریخچهٔ پرداخت کیف پول بیانگر بدهی قسطی نیست.|فهرست بدهی کاربر، وضعیت هر سررسید و پرداخت یکتای قسط با استعلام تأیید لازم است.|
|۱۰۸ moderationQueue|[گزارش‌ها](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/marketplace/api/AdminReportController.kt) و درخواست فروشندگی دو جریان مجزا هستند.|صف صفحه‌بندی‌شدهٔ آگهی و اعتراض‌ها با مجوز داوری لازم است.|
|۱۰۹ moderationDetail|جزئیات بررسی آگهی و شواهد پیدا نشد.|رکورد بررسی، مجوز مشاهدهٔ مدارک و ثبت تصمیم و دلیل روی نسخهٔ جاری لازم است.|
|۱۱۰ appeal|اعتراض به درخواست فروشگاه فقط برای همان درخواست است.|دلیل رد، ثبت اعتراض مالک با شواهد و تاریخچهٔ نتیجه برای آگهی لازم است.|

## مسیرهای مرتبط

- در ردیف ۳۷ [ویرایش راسته](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/marketplace/api/AdminMarketplaceController.kt) با PUT انجام می‌شود. کلاینت رنگ، آیکون و ترتیب پیشین را هنگام تغییر نام حفظ می‌کند.
- در ردیف ۴۱ مسیر پیشین ثبت فروشگاه پاسخ ۴۱۰ دارد. [سرویس پذیرش](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/marketplace/onboarding/OnboardingService.kt) ترتیب پیش‌نویس، رضایت و ارسال را کنترل می‌کند. در همین نشست، تکرار همان درخواست از کلید قبلی استفاده می‌کند. تأیید مدیر به مرحلهٔ مطالبهٔ مالکیت می‌رسد. مالکیت نهایی، بازیابی پس از بستن برنامه و مدارک جداگانه هنوز بررسی عملیاتی می‌خواهند.
- در ردیف ۱۱۱ موجودی قابل تسویهٔ فروشنده، تفکیک کارمزد و مبلغ معلق از موجودی عادی قابل استنتاج نیستند. مسیر موجود برداشت کیف پول حفظ شد.
- [آزمون قراردادها](../core/data/src/commonTest/kotlin/com/kazemieh/data/StoreManagementTest.kt) از Ktor MockEngine استفاده می‌کند. ارتباط واقعی با حساب‌ها، پرداخت و اعمال تغییر روی سرور آزموده نشد.

## انتشار فروشنده و سبد کالا

ردیف‌های ۲۶ و ۲۷ به [رابط انتشار](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/canonical/api/MarketplacePublicationController.kt) و [فرایند تراکنشی ثبت پیشنهاد](../../Rasteh_Kotlin_Spring_Boot/src/main/kotlin/com/kazemieh/rasteh/canonical/application/MarketplacePublicationService.kt) متصل شدند. توضیح محدودیت‌ها و واحد مبلغ در [سند سرور](../../Rasteh_Kotlin_Spring_Boot/docs/exchange.md) آمده است. مسیرهای قدیمی نوشتن بازنشسته مانده‌اند.

ردیف ۷ در صورت وجود نگاشت تأییدشدهٔ محصول و گونه به کاتالوگ سبد، برابری قیمت مؤثر، فعال بودن اقلام و موجودی کافی، شناسهٔ گونه می‌گیرد. کلاینت پیش از افزودن، محصول را دوباره می‌خواند. محصول تازهٔ فروشنده خودکار به یک گونه در کاتالوگ سبد نگاشت نمی‌شود. [آزمون تراکنشی](../../Rasteh_Kotlin_Spring_Boot/src/test/kotlin/com/kazemieh/rasteh/shared/migration/ExchangeIntegrationTest.kt) حالت‌های نبود تأیید، اختلاف قیمت، اتمام موجودی و افزودن موفق را پوشش می‌دهد.
