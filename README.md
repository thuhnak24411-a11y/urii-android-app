# Urii Android App

**Urii — Ủi cả thế giới** là ứng dụng thương mại điện tử Android dành cho hạt nhựa ủi Perler Beads, kit DIY thủ công, thư viện map mẫu, đặt làm theo yêu cầu và công cụ Pixel Studio.

Repository này hoàn toàn **độc lập**, gồm 2 phần tách biệt:
- **`:app`** — Ứng dụng Android (Kotlin + Jetpack Compose).
- **`backend/`** — Bản sao độc lập Backend Node.js / Express + MongoDB Atlas + Socket.IO (không nằm trong Gradle build của Android, dùng để triển khai lên Cloud Hosting như Railway).

---

## Tính năng chính

- **Tài khoản & Xác thực:** Đăng ký/đăng nhập Email, xác thực OTP, quên mật khẩu, đăng nhập Google OAuth (`access_token` qua `AuthorizationClient`), quản lý hồ sơ, sổ địa chỉ, thông báo, voucher và đánh giá.
- **Mua sắm & Thanh toán:** Trang chủ tìm kiếm nhanh, danh mục sản phẩm, yêu thích, giỏ hàng, đặt hàng, thanh toán COD & VietQR tự động, theo dõi trạng thái đơn hàng realtime.
- **Map mẫu & Sáng tạo:** Thư viện map mẫu theo độ khó, lưu/đổi tên map, chuyển ảnh thành map Perler Beads, xuất PDF, Pixel Studio (Room local database) và đặt hàng theo yêu cầu (Custom Order).
- **Cộng đồng & Hỗ trợ:** Blog DIY, bình luận/phản hồi/reaction, chat hỗ trợ AI & CSKH realtime qua Socket.IO.

---

## Công nghệ sử dụng

### Android (`:app`)
- **UI:** Jetpack Compose, Material 3, Edge-to-Edge, font **Nunito** bo tròn (hỗ trợ đầy đủ tiếng Việt)
- **Kiến trúc & DI:** MVVM, Repository + cache in-memory (TTL 60s), Hilt, KSP
- **Mạng & Realtime:** Retrofit, OkHttp (disk cache 10MB), Kotlinx Serialization, Coil 3, Socket.IO v4 (`/user`)
- **Lưu trữ & Xác thực:** Room, DataStore Preferences, Encrypted storage (`security-crypto`), Google Play Services Auth (`play-services-auth`)
- **Cấu hình SDK:** `minSdk = 26`, `targetSdk = 37`, `compileSdk = 37`, JVM 17

### Backend độc lập (`backend/`)
- Node.js, Express 5, Mongoose / MongoDB Atlas, Socket.IO v4, Nodemailer (Gmail SMTP), JWT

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
│       │   │   └── feature/     # auth, home, catalog, maps, commerce, blog, account, support, pixelstudio, splash
│       │   └── res/             # Font Nunito, drawables, strings, themes, network_security_config (HTTPS)
│       └── debug/res/xml/       # network_security_config cho phép HTTP khi dev
├── backend/                     # Backend Node.js/Express độc lập (deploy Railway)
│   ├── config/
│   ├── controllers/
│   ├── data/
│   ├── middleware/
│   ├── models/
│   ├── public/images/
│   ├── routes/
│   ├── services/
│   ├── utils/
│   ├── app.js
│   ├── index.js
│   ├── package.json
│   └── railway.toml
├── gradle/libs.versions.toml    # Version catalog
├── local.properties.example     # Mẫu cấu hình cục bộ (URL API, Google Web Client ID)
└── keystore.properties.example  # Mẫu cấu hình ký bản Release
```

---

## Cài đặt & chạy môi trường phát triển (Android)

### 1. Yêu cầu
- Android Studio mới nhất (có JDK 17+ / JBR)
- Android SDK API 37
- Thiết bị thật hoặc Emulator (Android 8.0 / API 26 trở lên)

### 2. Cấu hình `local.properties`
Sao chép các dòng cần thiết từ `local.properties.example` vào `local.properties` (file này đã được `.gitignore`):

```properties
sdk.dir=<đường dẫn Android SDK trên máy bạn>

# Chọn 1 trong 2 cho bản debug:
# 1) Android Emulator kết nối backend chạy ở máy tính cổng 3002:
URII_DEBUG_API_BASE_URL=http://10.0.2.2:3002/
# 2) Điện thoại thật cùng Wi-Fi với máy tính:
# URII_DEBUG_API_BASE_URL=http://<IP_LAN_MAY_TINH>:3002/

# URL HTTPS cho Staging / Production:
# URII_STAGING_API_BASE_URL=https://staging-api.your-domain.com/
# URII_RELEASE_API_BASE_URL=https://api.your-domain.com/

# Google OAuth Web Client ID (không hardcode trong mã nguồn):
URII_GOOGLE_WEB_CLIENT_ID=<your-web-client-id>.apps.googleusercontent.com
```

### 3. Phân biệt 3 môi trường build

| Build Type | Giao thức | Mục đích |
| --- | --- | --- |
| `debug` | Cho phép HTTP | Dev trên Emulator (`10.0.2.2`) hoặc máy thật cùng Wi-Fi |
| `staging` | **Chỉ HTTPS** | Kiểm thử trước phát hành (`applicationIdSuffix = ".staging"`) |
| `release` | **Chỉ HTTPS** | Bản phát hành Production (R8 minify + shrink resources) |

### 4. Thiết lập Đăng nhập Google
Trong Google Cloud Console (cùng project với `URII_GOOGLE_WEB_CLIENT_ID`), tạo thêm OAuth Client ID loại **Android** với:
- **Package name:** `com.urii.app`
- **SHA-1:** thêm cả **Debug SHA-1** (khi dev) và **Release SHA-1** (khi phát hành).

Lấy Debug SHA-1 trên Windows:
```powershell
keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```

---

## Triển khai Backend lên Railway (Production)

1. Tạo project mới trên [Railway](https://railway.app) → **Deploy from GitHub repo** → chọn `urii-android-app`.
2. Trong **Settings**:
   - **Branch:** `develop` (hoặc `main` sau khi merge)
   - **Root Directory:** `backend`
   - **Replicas:** `1` *(bắt buộc giữ `1` để Socket.IO hoạt động đồng bộ)*
   - **Serverless:** **Tắt (OFF)** *(để Socket.IO và worker kiểm tra hết hạn thanh toán chạy liên tục)*
   - **Custom Start Command:** `npm run start` *(hoặc `node index.js`)*
   - **Healthcheck:** bấm `+ Healthcheck` → nhập `/?health=true`
   - **Watch Paths (khuyên dùng):** `/backend/**`
   - **Networking:** bấm **Generate Domain** để lấy URL HTTPS công khai
3. Gắn **2 Persistent Volumes** (tránh mất file khi redeploy):
   - `/app/public/images/uploads`
   - `/app/private/chat-attachments`
4. Khai báo **Variables** (chỉ nhập trên Railway dashboard, **không commit `.env`**):
   - `NODE_ENV=production`
   - `JWT_SECRET` *(sinh ngẫu nhiên tối thiểu 32–48 byte)*
   - `MONGO_URI` *(connection string MongoDB Atlas)*
   - `CORS_ORIGINS` *(domain HTTPS web User/Admin nếu dùng chung backend)*
   - `ALLOW_PUBLIC_USER_READS=false` *(tùy nhu cầu)*
   - `GOOGLE_CLIENT_ID`, `GOOGLE_OAUTH_CLIENT_SECRET`, `GOOGLE_OAUTH_CALLBACK_URL`
   - `FACEBOOK_OAUTH_CLIENT_ID`, `FACEBOOK_OAUTH_CLIENT_SECRET`, `FACEBOOK_OAUTH_CALLBACK_URL`, `FACEBOOK_GRAPH_VERSION`, `OAUTH_FRONTEND_ORIGIN`
   - `EMAIL_USER`, `EMAIL_APP_PASSWORD`
   - `GEMINI_API_KEY`
   - `SEPAY_WEBHOOK_API_KEY`, `SEPAY_WEBHOOK_SECRET`, `SEPAY_WEBHOOK_TOLERANCE_SECONDS`
   - `PAYMENT_QR_BANK_CODE`, `PAYMENT_QR_ACCOUNT_NUMBER`, `PAYMENT_QR_ACCOUNT_NAME`, `PAYMENT_QR_TEMPLATE`
5. Trong **MongoDB Atlas → Network Access**, thêm IP cho phép Railway kết nối (thường `0.0.0.0/0` kèm mật khẩu DB mạnh).
6. Kiểm tra sức khỏe backend:
   `https://<domain-railway>/?health=true` → `{"status":"OK","message":"Urii Backend đang chạy!"}`

---

## Build bản Release Android

1. Tạo file keystore phát hành (`urii-release.jks`) và giữ bí mật **ngoài Git**.
2. Sao chép `keystore.properties.example` thành `keystore.properties` (đã được `.gitignore`) và điền 4 thông tin:
   - `storeFile`, `storePassword`, `keyAlias`, `keyPassword`
   *(Hoặc truyền qua biến môi trường: `URII_KEYSTORE_PATH`, `URII_KEYSTORE_PASSWORD`, `URII_KEY_ALIAS`, `URII_KEY_PASSWORD`.)*
3. Đặt `URII_RELEASE_API_BASE_URL=https://<domain-railway>/` trong `local.properties` (hoặc truyền `-PURII_RELEASE_API_BASE_URL=...`).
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
