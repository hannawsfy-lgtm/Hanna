# Hanna — حارس شبكة الواي فاي المنزلية

تطبيق Android مبني بلغة **Kotlin** و**Jetpack Compose (Material Design 3)** لإدارة ومراقبة شبكة الواي فاي المنزلية، بهوية بصرية مستقلة تمامًا، ويدعم اللغتين **العربية (RTL)** و**الإنجليزية (LTR)**.

---

## الهوية البصرية (Brand Identity)
يمكنك تغيير الألوان بسهولة من الملف [`Color.kt`](app/src/main/java/com/hanna/netguard/ui/theme/Color.kt):
- **اللون الأساسي (Primary):** Electric Teal (`#00B894`) — يرمز للأمان والاتصال النشط.
- **اللون الثانوي (Secondary):** Deep Midnight Indigo (`#2D3A8C`) — يرمز للثقة والدقة التقنية.
- **ألوان الحالات:**
  - متصل: `#10B981`
  - محظور: `#F43F5E`
  - سرعة مقيّدة: `#F59E0B`
  - وضع الضيوف: `#8B5CF6`
  - جهاز جديد / تحذير: `#FB923C`
- **الشعار:** أيقونة درع مدمجة بموجات واي فاي وحرف **H** (Vector Drawable في `res/drawable/ic_launcher_foreground.xml` وCompose Canvas في [`HannaComponents.kt`](app/src/main/java/com/hanna/netguard/ui/components/HannaComponents.kt)).

---

## البنية التقنية
1. **مسح الشبكة المحلية (`NetworkDiscoveryEngine.kt`)**
   - Ping Sweep + TCP Probe متوازي لتنشيط جدول ARP داخل النظام.
   - قراءة `/proc/net/arp` مع بديل `ip neigh show` لأحدث إصدارات أندرويد.
   - اكتشاف خدمات mDNS عبر `NsdManager` (`_googlecast`, `_airplay`, `_http`, `_ipp`, `_hap`).
   - استعلام NetBIOS NBSTAT (UDP 137) لأسماء أجهزة Windows/SMB.
   - قاعدة بيانات OUI مدمجة تعمل أوفلاين (`MacVendorLookup.kt`) + كشف عنوان MAC العشوائي (`Private MAC`).
2. **التحكم المحلي عبر ARP Spoofing (`ArpControlEngine.kt`)**
   - على الأجهزة **المروتة (Rooted):** ينفّذ عزل الجهاز (`iptables DROP`) وتقييد السرعة (`tc HTB`) مع حلقة `arpspoof` (إن كانت متاحة) واستعادة جدول ARP عند فك الحظر.
   - على الأجهزة **بدون روت:** يعمل التطبيق في وضع المراقبة بشفافية كاملة (يوضح داخل الواجهة أن الحظر/التقييد الفعلي يتطلب Root على أندرويد) مع استمرار الفحص والتنبيهات وسجل الأجهزة.
3. **بروتوكولات الراوتر الاختيارية (`RouterProtocolClient.kt`)**
   - فحص SSDP لاكتشاف `UPnP` و`TR-064` ومحاولة قراءة الموديل وحالة WAN واستهلاك البايتات، مع تنبيه واضح في شاشة «راوتري» بأن الميزة غير متاحة لكل الراوترات.
4. **التخزين والعمل في الخلفية**
   - **Room Database** (`devices`, `connection_logs`, `traffic_samples`).
   - **DataStore Preferences** للإعدادات واللغة وحد الأجهزة ووضع الضيوف.
   - **WorkManager** (`NetworkScanWorker`) للفحص الدوري على الواي فاي وإطلاق إشعارات الأجهزة الجديدة (`NotificationHelper`).

---

## الشاشات الخمس
1. **OnboardingScreen:** شرح صلاحيات الشبكة المحلية والموقع/الأجهزة القريبة والإشعارات وشفافية Root.
2. **HomeScreen:** ملخص الشبكة + قائمة الأجهزة + شريط بحث وفلاتر + زر حظر/فك حظر فوري + مفتاح وضع الضيوف.
3. **DeviceDetailScreen:** تعديل الاسم والنوع + حظر/فك حظر + شريط تقييد السرعة + سياسة الضيوف + رسم بياني لاستهلاك الداتا التقريبي + سجل الاتصال.
4. **SettingsScreen:** الحد الأقصى للأجهزة + الحظر التلقائي + إشعارات الأجهزة الجديدة + فترة الفحص + جدولة الضيوف + تبديل اللغة (عربي/إنجليزي) + إعادة فحص Root.
5. **RouterScreen («راوتري»):** اسم الشبكة، قوة الإشارة، التردد، سرعة الربط، Gateway، DNS، Subnet، BSSID، وزر فحص UPnP/TR-064.

---

## ملاحظات حول التشغيل والبناء
- افتح مجلد `Hanna` في **Android Studio** (مع JDK 17+ وAndroid SDK 35).
- نفّذ `Sync Project with Gradle Files` ثم شغّله على جهاز Android حقيقي متصل بالواي فاي (أو عبر `./gradlew assembleDebug`).
- لاختبار حظر ARP الكامل فعليًا يلزم جهاز Android بصلاحية Root.
