# Urii Shopping — Android App & Báo Cáo Bàn Giao

**Urii — Ủi cả thế giới** là ứng dụng thương mại điện tử Android dành cho hạt nhựa ủi Perler Beads, kit DIY thủ công, thư viện map mẫu, công cụ chuyển ảnh thành map hạt ủi, đặt làm theo yêu cầu, cộng đồng Blog, AI Chatbot và mini-game tích lũy **Xu Urii**.

Repository này hoàn toàn **độc lập**, gồm 2 phần tách biệt:
- **`:app`** — Ứng dụng Android (Kotlin + Jetpack Compose, xuất APK tên **`UriiShopping-debug.apk`**).
- **`backend/`** — Bản sao độc lập Backend Node.js / Express 5 + MongoDB Atlas + Socket.IO (không nằm trong Gradle build của Android, triển khai trực tiếp lên **Railway**).

---

## Liên kết nhanh

- **Railway Project Dashboard:** https://railway.com/project/e8e82456-ddb2-41ec-8f03-d693324802a6
- **Production Backend URL (HTTPS):** `https://urii-android-app-production.up.railway.app`
- **Healthcheck:** `https://urii-android-app-production.up.railway.app/?health=true`
- **Ảnh tĩnh trên Backend:**
  - `https://urii-android-app-production.up.railway.app/images/Urii-Logo.png`
  - `https://urii-android-app-production.up.railway.app/images/Logo.png`
- **APK Debug đầu ra:** `app/build/outputs/apk/debug/UriiShopping-debug.apk`

---

## 1. Công nghệ đã sử dụng

### Android (`:app`) — từ `gradle/libs.versions.toml` & `app/build.gradle.kts`
| Hạng mục | Công nghệ / Thư viện | Phiên bản |
| --- | --- | --- |
| Ngôn ngữ & Build | Kotlin, AGP, KSP | Kotlin `2.2.10`, AGP `9.5.3`, KSP `2.2.10-2.0.2` |
| SDK | `minSdk = 26` (Android 8.0), `compileSdk = 37`, `targetSdk = 37` | `versionName = 0.1.0` |
| Giao diện | Jetpack Compose (BOM `2026.02.01`), Material 3, Edge-to-Edge, `material-icons-extended` (`1.7.8`), font **Be Vietnam Pro / Nunito** | Compose Material 3 |
| Hệ thống màu & Theme | Cute Handmade – Retro Checkerboard – Warm & Playful (chế độ **Sáng** mặc định & **Tối** tông ấm) | `core/designsystem/Color.kt`, `Theme.kt` |
| Điều hướng & Kiến trúc | MVVM, Repository + cache in-memory, `navigation-compose` (`2.9.6`), `lifecycle` (`2.9.4`) | Kotlin Coroutines `1.9.0` |
| Dependency Injection | Dagger Hilt (`2.59.2`), `hilt-navigation-compose` (`1.3.0`) | Hilt + KSP |
| Kết nối API & Ảnh | Retrofit (`2.11.0`), OkHttp (`4.12.0`), Kotlinx Serialization (`1.7.3`), Coil 3 (`3.2.0`) | OkHttp disk cache + `encodeDefaults = true` |
| Realtime | Socket.IO Client (`2.1.2`) | Namespace `/user` |
| Lưu trữ cục bộ | Room (`2.8.1`), DataStore Preferences (`1.1.7`), `security-crypto` (`1.1.0-alpha07`), SharedPreferences (`commit = true` cho Xu/Ảnh bìa/Cài đặt) | Multi-user keyed prefs |
| Xác thực Google | Google Play Services Auth (`22.0.0`), Credential Manager (`1.5.0`), `googleid` (`1.1.1`) + Chrome Custom Tabs fallback | 2 lớp Native + Web OAuth |

### Backend (`backend/`) — từ `backend/package.json`
| Hạng mục | Công nghệ / Thư viện | Phiên bản |
| --- | --- | --- |
| Runtime & Web | Node.js (`>=22.0.0`), Express | Express `^5.3.0` |
| Cơ sở dữ liệu | MongoDB Atlas + Mongoose | Mongoose `^9.11.2` |
| Realtime & Upload ảnh | Socket.IO (`^4.8.4`), Sharp (`^0.35.5` — xử lý ảnh/upload) | Lưu fallback MongoDB `UploadedImage` |
| Xác thực & Bảo mật | JWT (`jsonwebtoken ^9.0.3`), `bcryptjs ^3.0.3`, `cors ^2.8.6`, `dotenv ^18.0.8` | HTTPS + Token |
| Email OTP | Google Apps Script Web App (HTTPS 443) → Gmail REST API (HTTPS 443) → Nodemailer (`^10.4.0`, SMTP fallback local) | `backend/services/emailService.js` |
| Tiện ích dữ liệu | `xlsx` (`0.20.3`), `yauzl` (`^3.4.0`) | Import/export dữ liệu |

---

## 2. Danh sách API & dịch vụ cần cấu hình kèm file liên quan

> **Nguyên tắc bảo mật:** Không lưu secret thật trong Git. Trên máy local dùng `local.properties` và `backend/.env` (đã `.gitignore`). Trên Production dùng **Railway → Service → Variables → Raw Editor**.

| Dịch vụ / API | Biến môi trường cần cấu hình | Bắt buộc | File sử dụng (Backend / Android) |
| --- | --- | --- | --- |
| **MongoDB Atlas** | `MONGO_URI` | Có | `backend/config/db.js` (hoặc `backend/index.js`), `backend/.env.example` |
| **JWT & Core Server** | `JWT_SECRET`, `NODE_ENV`, `CORS_ORIGINS`, `OAUTH_FRONTEND_ORIGIN`, `ALLOW_PUBLIC_USER_READS` | Có | `backend/app.js`, `backend/controllers/authController.js`, `backend/.env.example` |
| **Backend Base URL (Android)** | `URII_DEBUG_API_BASE_URL`, `URII_STAGING_API_BASE_URL`, `URII_RELEASE_API_BASE_URL` | Mặc định đã trỏ Railway | `local.properties.example`, `app/build.gradle.kts`, `app/src/main/java/com/urii/app/core/network/NetworkModule.kt` |
| **Google OAuth (Đăng nhập Google)** | `GOOGLE_OAUTH_CLIENT_ID`, `GOOGLE_OAUTH_CLIENT_SECRET`, `GOOGLE_OAUTH_CALLBACK_URL`, *(Android tùy chọn: `URII_GOOGLE_WEB_CLIENT_ID`)* | Có (nếu dùng Google Login) | `backend/controllers/authController.js`, `backend/utils/oauthProviders.js`, `backend/routes/authRoutes.js`, `app/src/main/java/com/urii/app/feature/auth/GoogleCredentialHelper.kt` |
| **Facebook OAuth (Đăng nhập Facebook)** | `FACEBOOK_OAUTH_CLIENT_ID`, `FACEBOOK_OAUTH_CLIENT_SECRET`, `FACEBOOK_OAUTH_CALLBACK_URL`, `FACEBOOK_GRAPH_VERSION` | Có (nếu dùng Facebook Login) | `backend/controllers/authController.js`, `backend/utils/oauthProviders.js`, `app/src/main/java/com/urii/app/feature/auth/FacebookOAuthDialog.kt` |
| **Email OTP (Apps Script / Gmail API / SMTP)** | Ưu tiên 1 (Railway): `EMAIL_WEBHOOK_URL`, `EMAIL_WEBHOOK_SECRET`, `EMAIL_FROM_NAME`<br>Ưu tiên 2 (Gmail REST): `EMAIL_USER`, `GMAIL_REFRESH_TOKEN`, `GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`<br>Ưu tiên 3 (Local SMTP): `EMAIL_APP_PASSWORD`, `SMTP_HOST`, `SMTP_PORT` | Có (để gửi OTP & quên mật khẩu) | `backend/services/emailService.js`, `backend/controllers/authController.js`, `backend/.env.example` |
| **AI Support Chat (Gemini)** | `GEMINI_API_KEY` | Tùy chọn (có fallback trả lời) | `backend/routes/chatRoutes.js`, `backend/controllers/chatController.js`, `app/src/main/java/com/urii/app/feature/support/SupportChatScreen.kt` |
| **VietQR / SePay Webhook** | `SEPAY_WEBHOOK_API_KEY`, `SEPAY_WEBHOOK_SECRET`, `SEPAY_WEBHOOK_TOLERANCE_SECONDS`, `PAYMENT_QR_BANK_CODE`, `PAYMENT_QR_ACCOUNT_NUMBER`, `PAYMENT_QR_ACCOUNT_NAME`, `PAYMENT_QR_TEMPLATE` | Tùy chọn (khi bật tự động đối soát QR) | `backend/routes/webhookRoutes.js`, `backend/services/paymentService.js`, `backend/services/paymentLifecycleService.js`, `app/src/main/java/com/urii/app/feature/commerce/CartCheckoutScreens.kt` |
| **Seed Admin (tùy chọn)** | `SEED_ADMIN_EMAIL`, `SEED_ADMIN_PASSWORD`, `SEED_ADMIN_NAME` | Tùy chọn | `backend/seedAdmin.js`, `backend/.env.example` |
| **Release Signing Keystore** | `storeFile`, `storePassword`, `keyAlias`, `keyPassword` *(hoặc `URII_KEYSTORE_*`)* | Khi build Release | `keystore.properties.example`, `app/build.gradle.kts` |

### Danh sách 22 nhóm REST API Backend (`backend/app.js` & `backend/routes/`)
| Nhóm API | Route prefix | File route |
| --- | --- | --- |
| Xác thực & OAuth & OTP | `/api/auth` | `backend/routes/authRoutes.js` |
| Người dùng & Hồ sơ (Avatar/Cover/Bio) | `/api/users`, `/api/user` | `backend/routes/userRoutes.js` |
| Sản phẩm & Danh mục | `/api/products`, `/api/categories` | `backend/routes/productRoutes.js`, `categoryRoutes.js` |
| Sản phẩm yêu thích | `/api/liked-products` | `backend/routes/likedProductRoutes.js` |
| Giỏ hàng | `/api/cart` | `backend/routes/cartRoutes.js` |
| Đơn hàng (Hủy, Trả hàng, Hoàn xu, Địa chỉ) | `/api/orders`, `/api/order` | `backend/routes/orderRoutes.js` |
| Đánh giá sản phẩm | `/api/reviews` | `backend/routes/reviewRoutes.js` |
| Đặt làm theo yêu cầu (Custom Order) | `/api/custom-orders` | `backend/routes/customOrderRoutes.js` |
| Voucher & Kho voucher người dùng | `/api/vouchers`, `/api/user-vouchers`, `/api/saved-vouchers` | `voucherRoutes.js`, `userVoucherRoutes.js`, `savedVoucherRoutes.js` |
| Thư viện map mẫu & Map đã lưu | `/api/gallery`, `/api/maps`, `/api/saved-maps` | `galleryRoutes.js`, `savedMapRoutes.js` |
| Blog, Bình luận & Lượt thích | `/api/blogs`, `/api/comments`, `/api/liked-blogs` | `blogRoutes.js`, `commentRoutes.js`, `likedBlogRoutes.js` |
| Upload & Lưu trữ ảnh | `/api/upload`, `/api/uploads`, `/images/uploads/*` | `backend/routes/uploadRoutes.js` |
| Xu Urii, Điểm danh & Thưởng game | `/api/rewards` | `backend/routes/rewardsRoutes.js` |
| Chat hỗ trợ AI & CSKH | `/api/chat`, `/api/chatbot` | `backend/routes/chatRoutes.js` |
| Thông báo | `/api/notifications` | `backend/routes/notificationRoutes.js` |
| Webhook thanh toán & Dashboard | `/api/webhooks`, `/api/dashboard` | `webhookRoutes.js`, `dashboardRoutes.js` |

---

## 3. Xem & sao chép biến môi trường (`.env`) từ Railway

1. Mở Railway Project: https://railway.com/project/e8e82456-ddb2-41ec-8f03-d693324802a6
2. Bấm vào **service** **`urii-android-app`**.
3. Chọn tab **`Variables`**.
4. Bấm nút **`Raw Editor`**.
5. **Sao chép** toàn bộ nội dung để xem mã cấu hình hoặc dán vào file `backend/.env` cục bộ khi chạy Backend trên máy cá nhân.
   - Nếu chỉnh sửa biến trên Railway, bấm **`Deploy`** ở góc dưới phải (*Staged | Deploy*) để server khởi động lại với cấu hình mới.
   - Tuyệt đối **không** commit `backend/.env` hoặc chia sẻ giá trị khóa bí mật lên GitHub/nhóm chat công khai.

---

## 4. Kết quả bàn giao — Các chức năng đã hoàn thiện

### A. Xác thực & Chào mừng (`feature/splash/`, `feature/auth/`)
- **Splash & Welcome Screen:** Tối ưu bố cục vừa màn hình (không cần cuộn vẫn thấy nút Đăng nhập/Đăng ký), 3 thẻ giới thiệu minh họa mới, logo và nhận diện Urii nổi bật.
- **Đăng nhập / Đăng ký / OTP:** Email + mật khẩu, OTP 6 số (60s), quên & đặt lại mật khẩu, cảnh báo lỗi ngay dưới từng ô nhập liệu.
- **Google Sign-In 2 lớp** (`GoogleCredentialHelper.kt`): Ưu tiên native `AuthorizationClient`; nếu thiếu SHA-1 / lỗi `DEVELOPER_ERROR` thì tự mở Chrome Custom Tabs qua Railway (`/api/auth/oauth/google` → `urii://oauth/callback` → `/api/auth/oauth/mobile/exchange`).
- **Facebook Sign-In** (`FacebookOAuthDialog.kt`): WebView nội bộ qua callback HTTPS trên Railway.
- **Đổi tài khoản sau đăng xuất:** Xóa token Google (`clearToken`/`revokeAccess`) và cookie WebView Facebook để luôn chọn lại tài khoản khác; có popup xác nhận khi đăng xuất/xóa dữ liệu.

### B. Trang chủ, Tìm kiếm & Danh mục (`feature/home/`, `feature/search/`, `feature/catalog/`)
- **Home Screen** (`HomeScreen.kt`): Hero Carousel với nền gradient đỏ thương hiệu phủ lên ảnh nhân vật (`bg_character_1/2/3`), lối tắt nhanh, danh mục, sản phẩm & map mẫu nổi bật, popup điểm danh nhận Xu Urii hằng ngày (nút `X` đóng).
- **Tìm kiếm toàn cục** (`GlobalSearchScreen.kt`): Chỉ lưu & hiển thị từ khóa tìm kiếm gần đây của người dùng (không gợi ý từ khóa cứng), lọc `Tất cả` / `Sản phẩm` / `Map mẫu`, hỗ trợ song ngữ Việt / Anh.
- **Danh sách & Chi tiết sản phẩm** (`CatalogScreens.kt`):
  - Popup lọc theo danh mục, giá và **đánh giá sao** (kế thừa từ web).
  - Giao diện chi tiết sản phẩm kiểu Shopee: thanh trên có tìm kiếm/giỏ hàng/home, phóng to ảnh sản phẩm, thanh dưới có icon chat chatbot + thêm giỏ + mua ngay, danh sách đánh giá (avatar, ảnh/video, thích đánh giá), gợi ý sản phẩm tương tự.

### C. Giỏ hàng, Thanh toán, Xu Urii & Đơn hàng (`feature/commerce/`)
- **Giỏ hàng** (`CartCheckoutScreens.kt`): Bấm vào sản phẩm xem chi tiết, thanh tiến trình Freeship, chọn/bỏ chọn sản phẩm.
- **Thanh toán kiểu Shopee** (`CartCheckoutScreens.kt`):
  - Chọn địa chỉ đã lưu / thêm địa chỉ mới, bỏ nhãn thừa *"Yêu thích / Urii Handmade Store"*, mục **Voucher của tôi** rõ ràng.
  - **Áp dụng Xu Urii khi thanh toán (1 xu = 1₫):** Nút gạt bật/tắt giống Shopee ngay dưới *Voucher của tôi*; cho dùng tối đa bằng số xu hiện có **nhưng dừng đúng ở mức đơn còn `0₫`**. Khi `0 xu` hoặc đơn đã `0₫` hiển thị mờ *"Không thể sử dụng Xu"*.
  - Backend (`backend/models/Order.js`, `backend/controllers/orderController.js`) tự kiểm tra số dư `User.coins` thật trong MongoDB, trừ xu nguyên tử (atomic), lưu `coinsUsed`/`coinDiscount`/`coinsRefunded`, tự đánh dấu *Đã thanh toán bằng Xu Urii* khi đơn `0₫` (bỏ qua quét QR), và **tự hoàn xu** nếu hủy đơn chờ xác nhận.
  - Hỗ trợ **COD** và **chuyển khoản VietQR** (mã QR cố định theo cấu hình).
- **Đơn hàng & Chi tiết đơn hàng** (`OrdersScreens.kt`):
  - Bấm sản phẩm trong đơn xem chi tiết, số lượng góc phải trên thẻ, đổi địa chỉ từ sổ địa chỉ.
  - Kế thừa đầy đủ logic web: **Popup Hủy đơn hàng** (7 lý do chuẩn web, bắt buộc ghi chú với `CANCEL_OTHER`) và **Popup Trả hàng / Hoàn tiền 2 bước** (chọn tình huống → 6 lý do chuẩn web, mô tả & upload ảnh minh chứng).

### D. Sáng tạo, Thư viện Map, Tạo Map từ ảnh & Đặt làm theo yêu cầu (`feature/create/`, `feature/maps/`, `feature/customorder/`)
- **Không gian sáng tạo** (`CreateHubScreen.kt`): Lối tắt tới thư viện map, tạo map từ ảnh, đặt theo yêu cầu và Urii Game (hỗ trợ tiếng Anh).
- **Thư viện Map mẫu & Chi tiết** (`MapsScreens.kt`): Tìm kiếm trực tiếp, phóng to ảnh map, nút **"Xem hướng dẫn"** mở popup 4 trang vuốt lật (`InAppMapGuideDialog` kèm ảnh minh họa `guide_step_1/2/3.webp`).
- **Tạo Map từ ảnh** (`MapsScreens.kt`, `BeadPaletteData.kt`): Đọc file ảnh ổn định (`UriiImageDecoder`), giữ nguyên map đã tạo khi chuyển màn hình (`CreateMapSessionCache`), popup giới thiệu, gợi ý mã màu Perler & sản phẩm hạt màu tương ứng (ưu tiên sản phẩm có sẵn).
- **Đặt làm theo yêu cầu** (`CustomOrderScreens.kt`): Tên thuần Việt, popup giới thiệu quy trình, hàng nhập Rộng × Cao kèm chọn đơn vị, dropdown chọn loại hạt (3 kích thước `2.6mm`, `5mm`, `10mm` × 4 hãng `MARD`, `Artkal`, `Perler`, `Hama`), lịch sử đặt hiển thị đầy đủ ảnh.

### E. Urii Game & Hệ thống Xu Urii (`feature/pixelstudio/`, `core/datastore/UriiRewardsStore.kt`)
- **Urii Game Hub** (`UriiGameScreen.kt`): Logo sạch không viền vuông, tag tách riêng, giới hạn lượt chơi/ngày, thưởng xu tăng dần theo cấp độ, nhạc nền `bgm_game.mp3` chỉ phát khi vào chơi.
- **2 Mini-Game hoàn chỉnh:**
  1. **Lật Thẻ Tìm Cặp** (`UriiGameScreen.kt`): Thẻ mặt trước logo Urii, mặt sau sticker/mascot, tính giờ, hiệu ứng, âm thanh, gợi ý/xáo bài, nhiều cấp độ.
  2. **Hứng Hạt Nhựa** (`CatchBeadsGameScreen.kt`): Cây hạt, chùm hạt, hạt đơn, vật phẩm hỗ trợ (Ngôi sao, Đồng hồ thêm giờ, Nam châm, Xu x2), né đá nứt, giỏ đầy dần, hiệu ứng mượt trên GPU (`graphicsLayer`).
- **Popup hướng dẫn lật trang 4 bước** (`GameGuidePagerDialog`): Tích hợp 8 ảnh hướng dẫn (`guide_flip_1..4.webp`, `guide_catch_1..4.webp`), mở khi chọn game ở Hub hoặc bấm nút **`?`** trong khi đang chơi (tự tạm dừng game Hứng Hạt Nhựa).

### F. Cộng đồng Blog & AI Chatbot (`feature/blog/`, `feature/support/`)
- **Blog cộng đồng** (`BlogScreens.kt`): Thanh tìm kiếm, lọc danh mục, phóng to ảnh bài viết, trình soạn thảo viết bài có xem trước ảnh bìa, thanh tổng hợp tương tác (icon mắt lượt xem, like, bình luận, popup ai đã like), **bình luận phân cấp kiểu Facebook**, lọc bình luận (mặc định mới nhất trước, tô nền vàng bình luận vừa gửi), chặn ngôn từ nhạy cảm, gửi & hiển thị **bộ sticker Urii**, bấm avatar xem popup trang cá nhân thành viên.
- **AI Chatbot & CSKH** (`SupportChatScreen.kt`): Kế thừa chatbot web, sửa vùng nhập tin nhắn luôn nhìn thấy chữ đang gõ, lưu lịch sử phiên chat cũ, icon `urii_mascot_face`, hỗ trợ tiếng Anh.

### G. Tài khoản, Cài đặt, Thông báo, Voucher, About & Chính sách (`feature/account/`)
- **Trang Tài khoản (`AccountHubScreen`):** Thẻ hồ sơ đặt `bg_character_4` góc phải dưới; thẻ **Xu Urii** nổi bật với `ic_urii_coin` mờ góc phải dưới và chú thích xuống dòng rõ ràng.
- **Trang cá nhân (`ProfileEditScreen`):** Giao diện như mạng xã hội, xem/phóng to & đổi ảnh đại diện + **ảnh bìa lưu đồng bộ theo từng `userId`** (`UriiSettingsStore.kt` với `commit = true`), sửa lỗi validation giới tính và URL ảnh đại diện.
- **Sổ địa chỉ (`AddressBookScreen`):** Tự nạp cả địa chỉ đã dùng trong thanh toán/đơn hàng cũ, thêm/xóa địa chỉ (có popup cảnh báo).
- **Voucher của tôi (`VoucherTicketCard.kt`):** Dạng thẻ ticket nhỏ gọn, phân biệt màu voucher đã nhận / chưa nhận, kho voucher của bạn nằm trên cùng, bấm xem điều kiện chi tiết.
- **Đánh giá của tôi & Thông báo:** Đơn chưa đánh giá bấm mở chi tiết đơn; thông báo phân loại 7 tab, nhấn vào điều hướng thẳng tới trang tương ứng.
- **Cài đặt (`SettingsScreen.kt`):** Chế độ **Sáng** (mặc định) / **Tối** (tông ấm), chuyển đổi ngôn ngữ **Tiếng Việt / English** (`UriiStrings.kt` áp dụng cho toàn bộ màn hình chính, tìm kiếm, Blog, Không gian sáng tạo, Chatbot, Game, About, Chính sách & Tài khoản), âm thanh game, xóa tài khoản.
- **Giới thiệu (`AboutScreen`) & Chính sách (`PoliciesScreen`):** Tách riêng 2 trang kế thừa web; trang About dùng nền `bg_character_2` phủ đỏ thương hiệu và thiết kế lại 3 thẻ tròn *"Ý nghĩa tên gọi \"Urii\""* (`Ủi`, `우리`, `♥`); trang Chính sách có 6 tab đầy đủ song ngữ Việt / Anh.

---

## 5. Hướng dẫn cài đặt & chạy dự án

### Yêu cầu
- Android Studio mới nhất (JDK đi kèm Android Studio)
- Thiết bị thật hoặc Emulator Android 8.0 (API 26) trở lên
- *(Chỉ khi chạy Backend local)* Node.js `>= 22.0.0`

### Chạy ứng dụng Android
1. `git clone` repository về máy và mở bằng **Android Studio**.
2. Android Studio tự tạo `local.properties` chứa `sdk.dir`. Mặc định cả 3 bản `debug`, `staging`, `release` đều kết nối tới **Railway HTTPS Production**.
3. Bấm **Run** hoặc build APK bằng lệnh:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat :app:assembleDebug
   ```
   APK xuất ra tại: `app/build/outputs/apk/debug/UriiShopping-debug.apk`.

### *(Tùy chọn)* Chạy Backend cục bộ
```powershell
cd backend
copy .env.example .env    # Dán biến từ Railway -> Variables -> Raw Editor
npm install
npm run dev               # Chạy cổng 3002
```
Sau đó thêm vào `local.properties` (không commit):
```properties
URII_DEBUG_API_BASE_URL=http://10.0.2.2:3002/
# Hoặc IP LAN máy tính khi test trên điện thoại thật:
# URII_DEBUG_API_BASE_URL=http://<IP_LAN_MAY_TINH>:3002/
```

---

## 6. Cấu trúc thư mục chính

```text
urii-android-app/
├── app/
│   ├── build.gradle.kts                   # SDK 37, archivesName=UriiShopping, BuildConfig
│   └── src/main/
│       ├── java/com/urii/app/
│       │   ├── core/                      # datastore (Session/Settings/Rewards), designsystem (Color/Theme/UriiStrings/Dialogs), network
│       │   ├── data/                      # UriiApi.kt, UriiModels.kt, UriiRepository.kt
│       │   ├── di/                        # Hilt modules
│       │   └── feature/
│       │       ├── splash/                # SplashScreen.kt
│       │       ├── auth/                  # Welcome, Login, Register, OTP, ForgotPassword, Google/Facebook
│       │       ├── home/                  # HomeScreen.kt
│       │       ├── search/                # GlobalSearchScreen.kt
│       │       ├── catalog/               # CatalogScreens.kt (Danh sách, Lọc, Chi tiết Shopee)
│       │       ├── commerce/              # CartCheckoutScreens.kt (Xu Urii, VietQR), OrdersScreens.kt (Hủy/Trả hàng web)
│       │       ├── create/                # CreateHubScreen.kt
│       │       ├── maps/                  # MapsScreens.kt, BeadPaletteData.kt
│       │       ├── customorder/           # CustomOrderScreens.kt
│       │       ├── pixelstudio/           # UriiGameScreen.kt, CatchBeadsGameScreen.kt, PixelStudioScreen.kt
│       │       ├── blog/                  # BlogScreens.kt
│       │       ├── support/               # SupportChatScreen.kt
│       │       └── account/               # AccountScreens.kt (Hub, Profile, Address, Reviews, Notif, About, Policies), SettingsScreen.kt, VoucherTicketCard.kt
│       └── res/drawable-nodpi/            # Logo, mascot, bg_character_1..4, ic_urii_coin, guide_step_1..3, guide_flip_1..4, guide_catch_1..4, stickers
├── backend/                               # Node.js / Express 5 độc lập (deploy Railway)
│   ├── app.js, index.js, package.json, .env.example
│   ├── models/                            # User, Product, Order (có coinsUsed/coinDiscount/coinsRefunded), Blog, Review, UploadedImage...
│   ├── controllers/                       # auth, order, cart, rewards, blog, review, chat...
│   ├── routes/                            # 22 file route REST API
│   └── services/                          # emailService.js, paymentService.js, paymentLifecycleService.js
├── local.properties.example
├── keystore.properties.example
└── gradle/libs.versions.toml
```

---

## 7. Xử lý lỗi thường gặp trên Railway

| Triệu chứng | Nguyên nhân | Cách khắc phục |
| --- | --- | --- |
| Build log hiện `Detected Java / Using Gradle` | Chưa đặt Root Directory | **Settings → Source → Root Directory** → nhập `/backend` và Redeploy |
| `sharp` báo Node version thấp | Railpack dùng Node 18 | Đã cố định `engines.node >= 22.0.0` trong `backend/package.json` |
| `Thiếu MONGO_URI` | Chưa cấu hình biến | Vào **Variables → Raw Editor** dán biến và bấm **Deploy** |
| `/api/auth/oauth/google` trả `503` | Sai tên biến | Kiểm tra đúng `GOOGLE_OAUTH_CLIENT_ID`, `GOOGLE_OAUTH_CLIENT_SECRET`, `GOOGLE_OAUTH_CALLBACK_URL` |
| Sửa biến xong nhưng chưa có hiệu lực | Chưa bấm Deploy | Bấm **`Deploy`** màu tím ở góc dưới phải (*Staged | Deploy*) |
| OTP không gửi được trên Railway | Chặn cổng SMTP 587 | Cấu hình `EMAIL_WEBHOOK_URL` + `EMAIL_WEBHOOK_SECRET` (Apps Script HTTPS 443) hoặc `GMAIL_REFRESH_TOKEN` |

---

## 8. Build bản Release & Bảo mật

1. Tạo keystore phát hành (`.jks`) và giữ **ngoài Git**.
2. Sao chép `keystore.properties.example` → `keystore.properties` và điền `storeFile`, `storePassword`, `keyAlias`, `keyPassword`.
3. Chạy `.\gradlew.bat :app:assembleRelease` hoặc `.\gradlew.bat :app:bundleRelease`.
4. Các file tuyệt đối **không commit lên Git** (đã có trong `.gitignore`): `local.properties`, `keystore.properties`, `*.jks`, `*.keystore`, `backend/.env`, `backend/node_modules/`.
