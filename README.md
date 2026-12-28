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

# URL HTTPS cho Staging / Production (mặc định đã trỏ về Railway):
URII_STAGING_API_BASE_URL=https://urii-android-app-production.up.railway.app/
URII_RELEASE_API_BASE_URL=https://urii-android-app-production.up.railway.app/

# Google OAuth Web Client ID (không hardcode trong mã nguồn):
URII_GOOGLE_WEB_CLIENT_ID=<your-web-client-id>.apps.googleusercontent.com
```

### 3. Phân biệt 3 môi trường build

| Build Type | Giao thức | Mục đích |
| --- | --- | --- |
| `debug` | Cho phép HTTP | Dev trên Emulator (`10.0.2.2`), máy thật cùng Wi-Fi, hoặc test trực tiếp với Railway HTTPS |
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

Backend đang chạy trực tiếp trên **Railway**:
- **Production URL:** `https://urii-android-app-production.up.railway.app`
- **Healthcheck:** `https://urii-android-app-production.up.railway.app/?health=true`
- **Webhook SePay:** `https://urii-android-app-production.up.railway.app/api/webhooks/sepay`
- **Phiên bản Node.js:** `>=22.0.0` (đã cố định qua `backend/package.json#engines` và `backend/.node-version` = `22` để tương thích thư viện native `sharp`).

### Cấu hình trên Railway
1. Tạo project trên [Railway](https://railway.app) → **Deploy from GitHub repo** → chọn `urii-android-app`.
2. Trong tab **Settings**:
   - **Source → Branch:** `develop` *(hoặc `main` sau khi merge)*
   - **Source → Root Directory:** `/backend` *(bắt buộc — nếu để trống Railway sẽ nhận nhầm là dự án Java/Gradle)*
   - **Scale → Replicas:** `1` *(bắt buộc giữ `1` để Socket.IO hoạt động đồng bộ)*
   - **Scale → Region:** khuyến nghị `Asia Southeast (Singapore)` nếu gói hỗ trợ để giảm độ trễ từ Việt Nam
   - **Build → Builder:** `Railpack` (mặc định; Railway dùng Node 22/24 theo `.node-version` & `engines`)
   - **Build → Watch Paths (khuyên dùng):** `/backend/**` *(chỉ rebuild backend khi có thay đổi trong `backend/`)*
   - **Deploy → Custom Start Command:** để trống hoặc `npm run start` / `node index.js`
   - **Deploy → Healthcheck:** bấm `+ Healthcheck` → nhập `/?health=true`
   - **Deploy → Restart Policy:** `On Failure` (10 retries)
   - **Deploy → Enable Serverless:** **Tắt (OFF)** *(để Socket.IO và worker xử lý thanh toán hết hạn chạy liên tục)*
   - **Config-as-code:** bỏ trống *(Railway đã deprecate Config-as-code cho service mới; `backend/railway.toml` giữ lại để tham khảo)*
   - **Networking:** bấm **Generate Domain** để tạo URL HTTPS công khai
3. Gắn **2 Persistent Volumes** (`Ctrl + K` → `Volume`, tránh mất file khi redeploy):
   - `/app/public/images/uploads` *(ảnh upload sản phẩm, đơn hàng, blog, custom order)*
   - `/app/private/chat-attachments` *(file đính kèm chat hỗ trợ)*
4. Khai báo **26 Environment Variables** trong tab **Variables → Raw Editor** *(tạo `backend/.env` cục bộ đã được `.gitignore`, tuyệt đối **không commit `.env`** và **không đặt `PORT`** để Railway tự cấp)*:
   - `NODE_ENV=production`
   - `JWT_SECRET` *(chuỗi ngẫu nhiên mới tối thiểu 32–48 byte)*
   - `ALLOW_PUBLIC_USER_READS=false`
   - `MONGO_URI` *(connection string MongoDB Atlas)*
   - `CORS_ORIGINS` *(domain HTTPS web User/Admin nếu dùng chung backend)*
   - `SEED_ADMIN_EMAIL`, `SEED_ADMIN_PASSWORD`, `SEED_ADMIN_NAME`
   - `GOOGLE_CLIENT_ID`, `GOOGLE_OAUTH_CLIENT_SECRET`, `GOOGLE_OAUTH_CALLBACK_URL`
   - `FACEBOOK_OAUTH_CLIENT_ID`, `FACEBOOK_OAUTH_CLIENT_SECRET`, `FACEBOOK_OAUTH_CALLBACK_URL`, `FACEBOOK_GRAPH_VERSION`, `OAUTH_FRONTEND_ORIGIN`
   - `EMAIL_USER`, `EMAIL_APP_PASSWORD`
   - `GEMINI_API_KEY`
   - `SEPAY_WEBHOOK_API_KEY`, `SEPAY_WEBHOOK_SECRET`, `SEPAY_WEBHOOK_TOLERANCE_SECONDS`
   - `PAYMENT_QR_BANK_CODE`, `PAYMENT_QR_ACCOUNT_NUMBER`, `PAYMENT_QR_ACCOUNT_NAME`, `PAYMENT_QR_TEMPLATE`
5. Trong **MongoDB Atlas → Network Access**, thêm IP cho phép Railway kết nối (`0.0.0.0/0` kèm mật khẩu DB mạnh).
6. Khi sửa Settings hoặc Variables, nếu Railway hiện thanh **`Staged | Deploy`** ở góc dưới phải thì bấm **`Deploy`** để áp dụng.

### Endpoint đã kiểm chứng hoạt động (HTTPS)
- `GET /?health=true` → `200 OK` (`{"status":"OK","message":"Urii Backend đang chạy!"}`)
- `GET /api/products`, `GET /api/maps`, `GET /api/categories`, `GET /api/blogs` → `200 OK`
- `HEAD /api/images/gallery_assets/mau-bach-tuoc.webp` → `200 OK`

### Xử lý lỗi thường gặp trên Railway
| Triệu chứng | Nguyên nhân | Cách khắc phục |
| --- | --- | --- |
| Build log hiện `Detected Java / Using Gradle` | Chưa đặt Root Directory | Vào **Settings → Source → Root Directory**, nhập `/backend`, lưu và Redeploy |
| `sharp` báo `Found 18.20.5 / Requires >=20.9.0` | Railpack chạy Node 18 mặc định | Đã cố định Node `>=22.0.0` trong `backend/package.json` và `backend/.node-version` |
| `Thiếu MONGO_URI trong cấu hình môi trường` | Chưa dán biến vào tab **Variables** | Dán đủ biến vào **Variables → Raw Editor** rồi bấm **Deploy** |
| Domain trả `404 Application not found` | Container chưa khởi động thành công hoặc sai Target Port | Mở **Deploy Logs** xem backend đã chạy ở cổng nào và kiểm tra lại cổng trong **Settings → Networking** |
| `◇ injected env (0) from .env` | Bình thường trên Railway | Railway nạp biến trực tiếp từ tab **Variables**, không đọc file `.env` trong container |

### Giám sát liên tục (khuyến nghị)
- Thiết lập [UptimeRobot](https://uptimerobot.com) hoặc dịch vụ tương tự ping `https://urii-android-app-production.up.railway.app/?health=true` mỗi 5 phút để nhận cảnh báo ngay nếu backend gặp sự cố.

---

## Build bản Release Android

1. Tạo file keystore phát hành (`urii-release.jks`) và giữ bí mật **ngoài Git**.
2. Sao chép `keystore.properties.example` thành `keystore.properties` (đã được `.gitignore`) và điền 4 thông tin:
   - `storeFile`, `storePassword`, `keyAlias`, `keyPassword`
   *(Hoặc truyền qua biến môi trường: `URII_KEYSTORE_PATH`, `URII_KEYSTORE_PASSWORD`, `URII_KEY_ALIAS`, `URII_KEY_PASSWORD`.)*
3. `URII_RELEASE_API_BASE_URL` mặc định đã trỏ về `https://urii-android-app-production.up.railway.app/` (có thể ghi đè trong `local.properties` hoặc `-PURII_RELEASE_API_BASE_URL=...`).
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
