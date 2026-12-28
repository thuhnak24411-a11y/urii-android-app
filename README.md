# Urii Android App

**Urii — Ủi cả thế giới** là ứng dụng thương mại điện tử Android dành cho hạt nhựa ủi Perler Beads, kit DIY thủ công, thư viện map mẫu, đặt làm theo yêu cầu và công cụ Pixel Studio.

Repository này hoàn toàn **độc lập**, gồm 2 phần tách biệt:
- **`:app`** — Ứng dụng Android (Kotlin + Jetpack Compose).
- **`backend/`** — Bản sao độc lập Backend Node.js / Express + MongoDB Atlas + Socket.IO (không nằm trong Gradle build của Android, được triển khai trực tiếp lên **Railway**).

---

## Liên kết nhanh

- **Railway Project Dashboard:** https://railway.com/project/e8e82456-ddb2-41ec-8f03-d693324802a6
- **Production Backend URL (HTTPS):** `https://urii-android-app-production.up.railway.app`
- **Healthcheck:** `https://urii-android-app-production.up.railway.app/?health=true`
- **Logo tĩnh trên Backend:**
  - `https://urii-android-app-production.up.railway.app/images/Urii-Logo.png`
  - `https://urii-android-app-production.up.railway.app/images/Logo.png`

---

## Tính năng chính

- **Tài khoản & Xác thực:**
  - Đăng ký/đăng nhập Email, xác thực OTP 6 chữ số (hạn 60 giây), quên mật khẩu & đặt lại mật khẩu.
  - **Đăng nhập Google** hai lớp: ưu tiên native `AuthorizationClient` (`access_token`); nếu máy thiếu SHA-1 / gặp `DEVELOPER_ERROR` (mã `10`), mã `16` hoặc chưa có tài khoản Google trên Play Services thì **tự động chuyển sang trình duyệt (Chrome Custom Tabs)** qua Railway (`GET /api/auth/oauth/google?client=android&select=1` → deep link `urii://oauth/callback` → đổi ticket dùng 1 lần qua `POST /api/auth/oauth/mobile/exchange`).
  - **Đăng nhập Facebook** trực tiếp trong dialog WebView nội bộ (`GET /api/auth/oauth/facebook` → đọc `#oauth-payload` từ callback HTTPS trên Railway).
  - **Đổi tài khoản sau khi đăng xuất:** tự gọi `clearToken` + `revokeAccess` cho Google và xóa sạch cookie/storage WebView cho Facebook để lần đăng nhập sau luôn chọn lại tài khoản khác thay vì tự động vào tài khoản cũ.
  - Quản lý hồ sơ, sổ địa chỉ, thông báo, voucher và đánh giá.
- **Mua sắm & Thanh toán:** Trang chủ hiện đại (Adaptive Floating Bottom Navigation 5 tab, Hero Carousel, Quick Actions, Danh mục, Sản phẩm nổi bật, Map mẫu nổi bật), yêu thích, giỏ hàng, đặt hàng, thanh toán COD & VietQR tự động, theo dõi trạng thái đơn hàng realtime.
- **Map mẫu & Sáng tạo:** Thư viện map mẫu theo độ khó, lưu/đổi tên map, chuyển ảnh thành map Perler Beads, xuất PDF, Pixel Studio (Room local database) và đặt hàng theo yêu cầu (Custom Order).
- **Cộng đồng & Hỗ trợ:** Blog DIY, bình luận/phản hồi/reaction, chat hỗ trợ AI & CSKH realtime qua Socket.IO.

---

## Công nghệ sử dụng

### Android (`:app`)
- **UI:** Jetpack Compose, Material 3, Edge-to-Edge, font **Nunito** bo tròn (hỗ trợ đầy đủ tiếng Việt)
- **Màu thương hiệu chính:** Đỏ đô `#840001`, Hồng kem `#FFEDEA`, Kem sáng `#FFFAF8`, Kem vàng `#FDEDBF` (chi tiết tại `app/src/main/java/com/urii/app/core/designsystem/Color.kt`)
- **Kiến trúc & DI:** MVVM, Repository + cache in-memory (TTL 60s), Hilt, KSP
- **Mạng & Realtime:** Retrofit, OkHttp (disk cache 10MB), Kotlinx Serialization, Coil 3, Socket.IO v4 (`/user`)
- **Lưu trữ & Xác thực:** Room, DataStore Preferences, EncryptedSharedPreferences (`security-crypto`), Google Play Services Auth (`play-services-auth`)
- **Cấu hình SDK:** `minSdk = 26`, `targetSdk = 37`, `compileSdk = 37`, JVM 17

### Backend độc lập (`backend/`)
- Node.js (`>=22.0.0`), Express 5, Mongoose / MongoDB Atlas, Socket.IO v4, Nodemailer, JWT

---

## Cấu trúc thư mục

```text
urii-android-app/
├── app/                         # Module Android chính (:app)
│   └── src/
│       ├── main/
│       │   ├── java/com/urii/app/
│       │   │   ├── core/        # Common, DataStore, DesignSystem, Navigation, Network
│       │   │   ├── data/        # Retrofit APIs, DTOs, Repository
│       │   │   ├── di/          # Hilt modules
│       │   │   ├── domain/      # Models, Repository interfaces, Validators
│       │   │   └── feature/     # auth, home, catalog, create, maps, commerce, blog, account, support, pixelstudio, splash
│       │   └── res/             # Font Nunito, drawables (logo, Google/Facebook vector, Hero banner), strings, themes
│       └── debug/res/xml/       # network_security_config cho phép HTTP khi dev local
├── backend/                     # Backend Node.js/Express độc lập (deploy Railway)
│   ├── config/
│   ├── controllers/
│   ├── data/
│   ├── middleware/
│   ├── models/
│   ├── public/images/           # Chứa Logo.png, Urii-Logo.png và ảnh tĩnh
│   ├── routes/
│   ├── services/
│   ├── test/
│   ├── utils/
│   ├── .env.example             # Mẫu biến môi trường (không chứa secret thật)
│   ├── .node-version            # Cố định Node 22 cho Railway/sharp
│   ├── app.js
│   ├── index.js
│   ├── package.json
│   └── railway.toml
├── gradle/libs.versions.toml    # Version catalog
├── local.properties.example     # Mẫu cấu hình cục bộ (tùy chọn)
└── keystore.properties.example  # Mẫu cấu hình ký bản Release
```

---

## Chạy nhanh trên bất kỳ máy nào (không cần Backend local)

### 1. Yêu cầu
- Android Studio mới nhất (kèm JDK 17+ / JBR)
- Android SDK API 37
- Điện thoại thật hoặc Emulator (Android 8.0 / API 26 trở lên)

### 2. Clone & Run
1. `git clone` repository về máy.
2. Mở thư mục `urii-android-app` bằng **Android Studio** (Android Studio sẽ tự tạo `local.properties` chứa `sdk.dir` riêng cho máy đó — không cần cấu hình thủ công).
3. Mặc định cả 3 build type **`debug`, `staging`, `release`** đều trỏ thẳng về Backend HTTPS chung trên Railway (`https://urii-android-app-production.up.railway.app/`).
4. Bấm **Run** là dùng được ngay trên Windows, macOS hoặc Linux (kể cả **Đăng nhập Google** qua cơ chế dự phòng Chrome Custom Tabs và **Đăng nhập Facebook**).

### 3. *(Tùy chọn)* Khi muốn chạy Backend ở máy local
Nếu muốn test với Backend Node.js chạy trên máy cá nhân, tạo/chỉnh `local.properties` (file này đã được `.gitignore`, tham khảo [local.properties.example](local.properties.example)):

```properties
# Android Emulator kết nối backend chạy ở máy tính cổng 3002:
URII_DEBUG_API_BASE_URL=http://10.0.2.2:3002/
# Hoặc điện thoại thật cùng Wi-Fi với máy tính:
# URII_DEBUG_API_BASE_URL=http://<IP_LAN_MAY_TINH>:3002/

# Google OAuth Web Client ID (tùy chọn, không hardcode trong mã nguồn):
# URII_GOOGLE_WEB_CLIENT_ID=<your-web-client-id>.apps.googleusercontent.com
```

### 4. Phân biệt 3 môi trường build

| Build Type | Mặc định URL | Giao thức | Mục đích |
| --- | --- | --- | --- |
| `debug` | Railway HTTPS (ghi đè được sang `10.0.2.2` / IP LAN) | Cho phép HTTP | Phát triển & kiểm thử trên mọi máy |
| `staging` | Railway HTTPS | **Chỉ HTTPS** | Kiểm thử trước phát hành (`applicationIdSuffix = ".staging"`) |
| `release` | Railway HTTPS | **Chỉ HTTPS** | Bản phát hành Production (R8 minify + shrink resources) |

---

## Xem & sao chép biến môi trường (`.env`) từ Railway

Tất cả khóa bí mật (MongoDB URI, JWT Secret, Google/Facebook OAuth Secret, Gmail App Password, Gemini, SePay) **không lưu trong Git**. Để lấy hoặc kiểm tra mã cấu hình trên Railway:

1. Mở Railway Project tại: https://railway.com/project/e8e82456-ddb2-41ec-8f03-d693324802a6
2. Trên màn hình sơ đồ project, bấm vào **service** **`urii-android-app`**.
3. Chọn tab **`Variables`**.
4. Bấm nút **`Raw Editor`**.
5. **Sao chép** toàn bộ nội dung trong khung `Raw Editor` để xem mã hoặc dán vào file `backend/.env` cục bộ trên máy bạn *(khi chạy Backend local)*.
   - **Nếu chỉnh sửa biến trên Railway:** nhớ kiểm tra thanh **`Staged | Deploy`** ở góc dưới phải và bấm **`Deploy`** để Railway nạp biến mới và khởi động lại service.
   - **Cảnh báo bảo mật:** tuyệt đối **không** commit `backend/.env`, không đăng nội dung copy từ `Raw Editor` lên GitHub hoặc gửi vào nhóm chat công khai. *(Nếu lỡ lộ Secret nào, hãy vào Google Cloud Console / Meta for Developers / MongoDB Atlas để tạo lại key mới rồi cập nhật lại vào `Raw Editor`.)*

---

## Cấu hình OAuth (Google & Facebook)

### 1. Google Sign-In
- **Dự án hiện hỗ trợ cả 2 đường đăng nhập:**
  1. **Native (`AuthorizationClient`):** cần tạo OAuth Client ID loại **Android** trên Google Cloud Console với package `com.urii.app` *(và `com.urii.app.staging` nếu test staging)* kèm **Debug SHA-1** của từng máy phát triển (hoặc **Release SHA-1** cho bản phát hành).
  2. **Dự phòng qua trình duyệt (Chrome Custom Tabs):** tự kích hoạt khi máy khác chưa thêm SHA-1 (`DEVELOPER_ERROR` mã `10`, mã `16` hoặc không có Google Play account). Chỉ cần cấu hình **Web Application OAuth Client** một lần trên Google Cloud Console + Railway:
     - **Authorized redirect URIs:**
       ```text
       https://urii-android-app-production.up.railway.app/api/auth/oauth/google/callback
       ```
     - **Biến trên Railway (`Variables → Raw Editor`):**
       - `GOOGLE_OAUTH_CLIENT_ID` *(lưu ý đúng tên có chữ **`_OAUTH_`**, không phải `GOOGLE_CLIENT_ID`)*
       - `GOOGLE_OAUTH_CLIENT_SECRET`
       - `GOOGLE_OAUTH_CALLBACK_URL=https://urii-android-app-production.up.railway.app/api/auth/oauth/google/callback`
- Nếu **OAuth Consent Screen / Audience** còn ở chế độ **Testing**, nhớ thêm Gmail của thành viên test vào danh sách **Test users**.

Cách lấy Debug SHA-1 trên máy dev *(nếu muốn dùng thêm chế độ native nhanh)*:
```powershell
# Windows (PowerShell)
keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```
```bash
# macOS / Linux
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```
*(Hoặc chạy `.\gradlew.bat :app:signingReport` / `./gradlew :app:signingReport`.)*

### 2. Facebook Login
- App Android mở luồng Web OAuth của Railway trong dialog WebView nội bộ (`GET /api/auth/oauth/facebook`). Không cần thêm Key Hash/SHA-1 từng máy để test luồng Web OAuth.
- Trên **Meta for Developers → Facebook Login → Settings → Valid OAuth Redirect URIs**, điền đúng:
  ```text
  https://urii-android-app-production.up.railway.app/api/auth/oauth/facebook/callback
  ```
- Trên **Railway (`Variables → Raw Editor`)**, đảm bảo có đủ 3 biến:
  - `FACEBOOK_OAUTH_CLIENT_ID`
  - `FACEBOOK_OAUTH_CLIENT_SECRET`
  - `FACEBOOK_OAUTH_CALLBACK_URL=https://urii-android-app-production.up.railway.app/api/auth/oauth/facebook/callback`
- **Lưu ý cài đặt nền tảng Android trên Meta:** nếu app chưa phát hành lên Google Play, Meta có thể báo lỗi xác minh `Tên gói` (`com.urii.app`) và yêu cầu xóa trống `Tên lớp` nếu giữ tên gói chưa xác minh. Với luồng Web OAuth hiện tại, chỉ cần `Valid OAuth Redirect URIs` là chạy được.
- **Lưu ý nghiệp vụ Backend:** hiện `authController.js` yêu cầu tài khoản Facebook **đã được liên kết với tài khoản Urii trước đó** (nếu chưa liên kết sẽ trả `403` *"Tài khoản Facebook này chưa được liên kết với tài khoản Urii. Vui lòng đăng nhập và liên kết Facebook trước."*).

---

## Triển khai Backend lên Railway (Production)

### Cấu hình Service `urii-android-app`
1. Mở project trên [Railway](https://railway.com/project/e8e82456-ddb2-41ec-8f03-d693324802a6) (hoặc tạo mới → **Deploy from GitHub repo** → chọn `urii-android-app`).
2. Trong tab **Settings**:
   - **Source → Branch:** `develop` *(hoặc `main` sau khi merge)*
   - **Source → Root Directory:** `/backend` *(bắt buộc — nếu để trống Railway sẽ nhận nhầm là dự án Java/Gradle)*
   - **Scale → Replicas:** `1` *(bắt buộc giữ `1` để Socket.IO và `mobileOAuthTickets` hoạt động đồng bộ)*
   - **Scale → Region:** khuyến nghị `Asia Southeast (Singapore)` nếu gói hỗ trợ để giảm độ trễ từ Việt Nam
   - **Build → Builder:** `Railpack` (mặc định; Railway dùng Node 22/24 theo `.node-version` & `engines`)
   - **Build → Watch Paths (khuyên dùng):** `/backend/**`
   - **Deploy → Custom Start Command:** để trống hoặc `npm run start` / `node index.js`
   - **Deploy → Healthcheck:** `/?health=true`
   - **Deploy → Restart Policy:** `On Failure` (10 retries)
   - **Deploy → Enable Serverless:** **Tắt (OFF)** *(để Socket.IO và worker xử lý thanh toán hết hạn chạy liên tục)*
   - **Networking:** Generate Domain HTTPS công khai
3. Gắn **2 Persistent Volumes** (`Ctrl + K` → `Volume`, tránh mất file khi redeploy):
   - `/app/public/images/uploads` *(ảnh upload sản phẩm, đơn hàng, blog, custom order)*
   - `/app/private/chat-attachments` *(file đính kèm chat hỗ trợ)*
4. Khai báo **Environment Variables** trong tab **Variables → Raw Editor** *(xem mẫu đầy đủ tại [backend/.env.example](backend/.env.example); **không đặt `PORT`** để Railway tự cấp)*:
   - Cơ bản: `NODE_ENV=production`, `JWT_SECRET`, `ALLOW_PUBLIC_USER_READS=false`, `MONGO_URI`, `CORS_ORIGINS`, `OAUTH_FRONTEND_ORIGIN`
   - Seed Admin: `SEED_ADMIN_EMAIL`, `SEED_ADMIN_PASSWORD`, `SEED_ADMIN_NAME`
   - Google OAuth: `GOOGLE_OAUTH_CLIENT_ID`, `GOOGLE_OAUTH_CLIENT_SECRET`, `GOOGLE_OAUTH_CALLBACK_URL`
   - Facebook OAuth: `FACEBOOK_OAUTH_CLIENT_ID`, `FACEBOOK_OAUTH_CLIENT_SECRET`, `FACEBOOK_OAUTH_CALLBACK_URL`, `FACEBOOK_GRAPH_VERSION`
   - Email OTP (Gmail REST API qua HTTPS 443 — khuyến nghị trên Railway): `EMAIL_USER`, `EMAIL_FROM_NAME`, `GMAIL_REFRESH_TOKEN` *(dùng chung `GOOGLE_OAUTH_CLIENT_ID`/`GOOGLE_OAUTH_CLIENT_SECRET` hoặc đặt riêng `GMAIL_CLIENT_ID`/`GMAIL_CLIENT_SECRET`)*; fallback SMTP local: `EMAIL_APP_PASSWORD` *(tùy chọn `SMTP_HOST`, `SMTP_PORT`)*
   - AI Chat: `GEMINI_API_KEY`
   - VietQR / SePay: `SEPAY_WEBHOOK_API_KEY`, `SEPAY_WEBHOOK_SECRET`, `SEPAY_WEBHOOK_TOLERANCE_SECONDS`, `PAYMENT_QR_BANK_CODE`, `PAYMENT_QR_ACCOUNT_NUMBER`, `PAYMENT_QR_ACCOUNT_NAME`, `PAYMENT_QR_TEMPLATE`
5. Trong **MongoDB Atlas → Network Access**, cho phép IP từ Railway kết nối (`0.0.0.0/0` kèm mật khẩu DB mạnh).
6. Khi push code mới trong `backend/` lên nhánh `develop`, Railway tự động build & deploy lại (nhớ push thì các thay đổi như `/api/auth/oauth/mobile/exchange` và `emailService.js` mới có hiệu lực trên Production).

### Endpoint chính đã kiểm chứng
- `GET /?health=true` → `200 OK`
- `GET /api/products`, `GET /api/maps`, `GET /api/categories`, `GET /api/blogs` → `200 OK`
- `HEAD /api/images/Urii-Logo.png`, `HEAD /api/images/Logo.png` → `200 OK (image/png)`
- `GET /api/auth/oauth/google` → `302 OK` (redirect tới `accounts.google.com`)
- `GET /api/auth/oauth/facebook` → `302 OK` (redirect tới `www.facebook.com/v26.0/dialog/oauth`)
- `POST /api/auth/google` → đang hoạt động (kiểm tra `access_token` qua Google `userinfo`)
- `POST /api/auth/verify-otp`, `POST /api/auth/resend-otp`, `POST /api/auth/forgot-password` → đang hoạt động

### Kiểm tra Email OTP
- `backend/services/emailService.js` ưu tiên **Gmail REST API (HTTPS port 443)** khi có `GMAIL_REFRESH_TOKEN` (không bị tường lửa SMTP của Railway chặn), tự cache `access_token` và tự làm mới khi gặp `401`. Khi không đặt `GMAIL_REFRESH_TOKEN`, dịch vụ fallback về **Gmail SMTP (`smtp.gmail.com:587`, `secure: false`, STARTTLS)** với một transporter dùng chung (phù hợp chạy local).
- Trên Railway, mở **Deploy Logs** ngay sau khi bấm gửi OTP để kiểm tra:
  - Thấy `[URII OTP EMAIL] Email đã được gửi thành công qua Gmail API` → gửi mail bình thường qua HTTPS 443.
  - Thấy `GMAIL_API_AUTH_FAILED` → kiểm tra lại `GMAIL_REFRESH_TOKEN` (scope `https://www.googleapis.com/auth/gmail.send`) và `GOOGLE_OAUTH_CLIENT_ID`/`GOOGLE_OAUTH_CLIENT_SECRET`.
  - Thấy `SMTP_BLOCKED_OR_TIMEOUT` → Railway chưa có `GMAIL_REFRESH_TOKEN` và đang chặn cổng SMTP 587; hãy cấu hình `GMAIL_REFRESH_TOKEN`.

### Xử lý lỗi thường gặp trên Railway
| Triệu chứng | Nguyên nhân | Cách khắc phục |
| --- | --- | --- |
| Build log hiện `Detected Java / Using Gradle` | Chưa đặt Root Directory | Vào **Settings → Source → Root Directory**, nhập `/backend`, lưu và Redeploy |
| `sharp` báo `Found 18.20.5 / Requires >=20.9.0` | Railpack chạy Node 18 mặc định | Đã cố định Node `>=22.0.0` trong `backend/package.json` và `backend/.node-version` |
| `Thiếu MONGO_URI trong cấu hình môi trường` | Chưa dán biến vào tab **Variables** | Vào **Variables → Raw Editor** dán đủ biến rồi bấm **Deploy** |
| `/api/auth/oauth/google` trả `503` | Thiếu/sai tên biến `GOOGLE_OAUTH_CLIENT_ID` | Kiểm tra đúng tên có `_OAUTH_` (không phải `GOOGLE_CLIENT_ID`), kèm `GOOGLE_OAUTH_CLIENT_SECRET` & `GOOGLE_OAUTH_CALLBACK_URL` |
| Sửa Variables xong nhưng server vẫn dùng giá trị cũ | Chưa áp dụng *Staged changes* | Bấm nút **`Deploy`** màu tím ở góc dưới phải màn hình Railway |
| Hộp thoại `Destructive Changes` khi bấm Deploy | Có thao tác xóa service thừa đang chờ trong *Staged* | Bấm **Cancel** để kiểm tra trước; nếu là service tạo nhầm không dùng tới mới xác nhận xóa, hoặc *Discard* riêng thao tác xóa đó |
| `◇ injected env (0) from .env` | Bình thường trên Railway | Railway nạp biến trực tiếp từ tab **Variables**, không đọc file `.env` trong container |

### Giám sát liên tục (khuyến nghị)
- Thiết lập [UptimeRobot](https://uptimerobot.com) hoặc dịch vụ tương tự ping `https://urii-android-app-production.up.railway.app/?health=true` mỗi 5 phút để nhận cảnh báo ngay nếu backend gặp sự cố.

---

## Build bản Release Android

1. Tạo file keystore phát hành (`urii-release.jks`) và giữ bí mật **ngoài Git**.
2. Sao chép `keystore.properties.example` thành `keystore.properties` (đã được `.gitignore`) và điền 4 thông tin:
   - `storeFile`, `storePassword`, `keyAlias`, `keyPassword`
   *(Hoặc truyền qua biến môi trường: `URII_KEYSTORE_PATH`, `URII_KEYSTORE_PASSWORD`, `URII_KEY_ALIAS`, `URII_KEY_PASSWORD`.)*
3. `URII_RELEASE_API_BASE_URL` mặc định đã trỏ về `https://urii-android-app-production.up.railway.app/`.
4. Build APK / AAB Release:
   ```powershell
   .\gradlew.bat :app:assembleRelease
   .\gradlew.bat :app:bundleRelease
   ```

---

## Bảo mật

Các file chứa thông tin nhạy cảm **không bao giờ được commit lên Git** và đã được chặn trong `.gitignore`:
- `local.properties`
- `keystore.properties`, `*.jks`, `*.keystore`
- `backend/.env`, `backend/.seed-user-credentials.json*`
- `backend/node_modules/`, `backend/private/chat-attachments/`
