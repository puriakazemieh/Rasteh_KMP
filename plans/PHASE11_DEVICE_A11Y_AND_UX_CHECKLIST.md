# فاز 11 — چک‌لیست QA دستگاهی، دسترسی‌پذیری (a11y) و UX پایلوت

> وضعیت: **در انتظار اجرای دستی/CI** (workflow خودکار [.github/workflows/visual-matrix.yml](file:///c:/Users/p.kazemiyeh/StudioProjects/Rasteh_KMP/.github/workflows/visual-matrix.yml) به‌روزرسانی شده و اکنون پیش از سرو وب `scripts/prune-web-dist.sh web` را برای تزریق چانک‌های `splitChunks` اجرا می‌کند).

## 1. ماتریس اسکرین‌شات روی CI (`fa/en × light/dark × compact/medium/expanded`)
- [ ] اجرای دستی workflow `Visual Matrix (Phase 11)` در GitHub Actions (`workflow_dispatch`).
- [ ] دانلود artifact `phase-11-visual-matrix` و بررسی ۶۰ اسکرین‌شات (`5 routes × 2 locales × 2 themes × 3 viewports`).
- [ ] تأیید عدم بریدگی متن فارسی/انگلیسی، RTL صحیح در `fa`، LTR در `en`، و دوپنی درست در `expanded (1280x800)`.

## 2. تست دستگاهی TalkBack (Android) / VoiceOver (iOS) / Keyboard-Tab (Web)
| سناریو | TalkBack (Android) | VoiceOver (iOS) | Keyboard Tab (Web) | وضعیت |
| --- | --- | --- | --- | --- |
| ناوبری خانه → جست‌وجو → جزئیات فروشگاه | خواندن دکمه‌ها و قیمت | خواندن دکمه‌ها و قیمت | فوکوس قابل‌مشاهده + Enter | [ ] |
| `CapabilitiesHub` → `13M SafeMeetupSpots` | خواندن دیالوگ زمان ملاقات | خواندن دیالوگ | Tab/Escape بدون trap | [ ] |
| `ChatList` ↔ `ChatThread` (دوپنی وب) | انتخاب گفتگو + دکمه ارسال | انتخاب گفتگو | حرکت بین ۲ پنل با Tab | [ ] |
| `MyOrders` → `13O Substitutions` / `13H TrustCard` | برچسب‌های واضح | برچسب‌های واضح | فعال‌سازی با Space/Enter | [ ] |
| خطای فرم پرداخت / ورود | اعلام خطا (`liveRegion`) | اعلام خطا | انتقال فوکوس به فیلد خطا | [ ] |

## 3. تست UX با کاربران پایلوت (حداقل ۵ کاربر واقعی)
- [ ] وظیفه ۱: یافتن یک کالای برقی در لاله‌زار و بررسی تازگی موجودی و کارت اعتماد فروشنده.
- [ ] وظیفه ۲: ارسال پیام به فروشنده و ثبت پیشنهاد ملاقات حضوری امن (`13M`).
- [ ] وظیفه ۳: مقایسهٔ قیمت عمده (`13R`) و بررسی سبد خرید تک‌فروشگاهی.
- [ ] ثبت زمان تکمیل، تعداد خطاها و امتیاز سهولت (۱ تا ۵).
