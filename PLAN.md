# Kế hoạch triển khai – Maox Auth Android

Nguồn: `maox-auth/api` (FastAPI, prefix `/api/v1`), wireframe `wireframes/index.html`.
Dev API: `http://10.0.2.2:8011` (docker-compose.local: api 8011 → 8010).

## 0. Phát hiện từ API (ảnh hưởng thiết kế)

| # | Phát hiện | Hệ quả |
|---|---|---|
| 1 | `/auth/login` và `/auth/refresh` trả `access_token` + `refresh_token` trong **body** | Không cần sửa API cho mobile |
| 2 | Đăng ký **bắt buộc xác minh email bằng mã 6 số** (`verification_required`) | Wireframe thiếu màn **Xác minh email** |
| 3 | `TokenOut.must_change_password` | Thiếu màn **Bắt buộc đổi mật khẩu** sau đăng nhập |
| 4 | `signup_mode` = `public` / `invite` / `closed`; trạng thái app = `active` / `paused` | Sửa nhãn trong wireframe (đang ghi "Mở/Đóng") |
| 5 | Đăng nhập chỉ gửi `login` (email) + `password`; `app_code` mặc định là Core | Mobile không cần gửi `app_code` |
| 6 | Có `GET /overview` (số liệu gộp) và `GET /apps` | Màn Tổng quan dùng `/apps`; `/overview` để dành cho thống kê |
| 7 | `PUT /me/avatar` (thân là file ảnh, tối đa 1 MB, web nén 256px) | Màn Tài khoản có thể có đổi ảnh đại diện |
| 8 | Port dev là **8011**, không phải 8000 | Đã sửa trong `app/build.gradle.kts` |

## 1. Nền tảng (làm trước, mọi trang dùng chung)

| Việc | Chi tiết | Xong khi |
|---|---|---|
| Thư viện | Navigation Compose, ViewModel-Compose, DataStore, Keystore (mã hoá token) | Build được; **lần sync đầu cần mạng** (các lib này chưa có trong cache Gradle) |
| `ApiClient` | Retrofit + interceptor gắn `Authorization: Bearer` | Gọi được `/me` |
| Tự refresh | Gặp 401 → gọi `/auth/refresh` một lần, thử lại request; refresh lỗi → về Đăng nhập. Khoá chống refresh song song | Giả lập hết hạn access token vẫn dùng tiếp được |
| Lưu phiên | Lưu access/refresh token mã hoá bằng Keystore | Tắt mở app vẫn còn đăng nhập |
| Xử lý lỗi | Map lỗi API (`code` + `message`) sang thông báo tiếng Việt, dùng chung | Mọi màn hiển thị lỗi cùng một kiểu |
| UI chung | Theme xám theo wireframe, ô nhập, nút, thẻ, trạng thái loading/trống/lỗi | Có component dùng lại |
| Điều hướng | NavHost: nhóm Auth và nhóm Chính (thanh dưới Tổng quan/Tài khoản); cổng vào theo phiên | Chưa đăng nhập không vào được nhóm Chính |

## 2. Từng trang

Thứ tự = thứ tự làm. Mỗi trang: API → việc cần làm → tiêu chí xong.

| # | Trang | API | Việc cần làm | Xong khi |
|---|---|---|---|---|
| 1 | **Splash** | đọc phiên đã lưu, `GET /me` | Có token → thử `/me` → vào Tổng quan; không thì Đăng nhập | Mở app tự vào đúng chỗ |
| 2 | **Đăng nhập** | `POST /auth/login` | Form email/mật khẩu, kiểm tra rỗng, lưu token; `must_change_password` → trang 5 | Đăng nhập thật với tài khoản dev, sai mật khẩu hiện lỗi |
| 3 | **Đăng ký** | `POST /auth/signup` | Họ tên, email, mật khẩu (≥ 8), nhập lại; xong sang trang 4 | Tạo được tài khoản, có mã gửi mail |
| 4 | **Xác minh email** *(mới)* | `POST /auth/verify-email`, `/auth/resend-otp` | Nhập mã 6 số, gửi lại mã có đếm ngược | Xác minh xong đăng nhập được |
| 5 | **Bắt buộc đổi mật khẩu** *(mới)* | `POST /me/password` | Chặn mọi màn khác tới khi đổi xong | Cờ về false, vào được app |
| 6 | **Quên mật khẩu** | `/auth/forgot-password` → `/auth/check-reset-code` → `/auth/reset-password` | 3 bước trong một màn: email → mã → mật khẩu mới. Luôn báo "đã gửi" dù email có tồn tại hay không | Đặt lại xong đăng nhập bằng mật khẩu mới |
| 7 | **Tổng quan (danh sách app)** | `GET /apps` | Danh sách, tìm kiếm phía app, kéo để tải lại, trạng thái trống/lỗi | Khớp số app trên web |
| 8 | **Tạo ứng dụng** | `POST /apps` (`code`, `name`, `description`) | Bottom sheet, kiểm tra mã `^[a-z][a-z0-9_]*$` | App mới hiện trong danh sách |
| 9 | **Chi tiết app + hàng tab** | `GET /apps/{code}`, `/apps/{code}/stats` | Khung có 10 chip vuốt ngang; chỉ hiện tab người dùng được phép | Chuyển tab không mất trạng thái |
| 10 | **Tab Tổng quan** | `/apps/{code}`, `/stats`, `PATCH /apps/{code}` | Thông tin app; sửa trạng thái, `signup_mode`, vai trò mặc định nếu có quyền | Sửa xong web thấy đúng |
| 11 | **Tab Người dùng** | `GET /apps/{code}/users`, `PATCH`, `PUT .../role` | Danh sách + tìm, khoá/mở, đổi vai trò. **Không xoá user** (quyết định Core) | Khớp web |
| 12 | **Tab Tài nguyên** | `GET /apps/{code}/entities` | Cây chỉ xem. **Không sửa/xoá** | Mở được nhánh con |
| 13 | **Tab Phân quyền** | `/entities/{id}/access`, `/members` | Xem và thêm/sửa/bỏ quyền theo người dùng, theo nút | Khớp web |
| 14 | **Tab Nhật ký** | `GET /apps/{code}/audit` | Danh sách, phân trang | Cuộn tải thêm |
| 15 | **Tab Loại tài nguyên, Vai trò, Chính sách** | `/types`, `/roles`, `/permissions`, `/policies` | Danh sách trước, sửa sau | Xem được đủ |
| 16 | **Tab Hệ thống, Manifest** | `/apps/{code}/keys`, `/managers`, `/invitations`, `/manifest` | Key chỉ hiện đúng một lần khi tạo; manifest chỉ xem | Tạo/thu hồi key được |
| 17 | **Tài khoản (Me)** | `GET /me`, `POST /auth/logout` | Thông tin, nút đăng xuất (thu hồi refresh token rồi xoá phiên cục bộ) | Đăng xuất xong dùng lại token cũ bị từ chối |
| 18 | **Hồ sơ** | `GET /me`, `PUT/DELETE /me/avatar` | Xem tên/email, đổi ảnh đại diện. **Chưa thấy endpoint sửa tên**, cần xác nhận | Đổi ảnh được |
| 19 | **Đổi mật khẩu** | `POST /me/password` | Mật khẩu hiện tại, mới, nhập lại | Đăng nhập lại bằng mật khẩu mới |

## 3. Các mốc

| Mốc | Gồm | Kết quả |
|---|---|---|
| M1 | Nền tảng + trang 1–6 | Đăng ký, đăng nhập, quên mật khẩu chạy thật với API dev |
| M2 | Trang 7–10, 17, 19 | Xem danh sách app, tạo app, tài khoản, đổi mật khẩu |
| M3 | Trang 11–14 | Quản trị cốt lõi: người dùng, tài nguyên, phân quyền, nhật ký |
| M4 | Trang 15–16, 18 | Phần còn lại |

## 4. Rủi ro và điểm cần chốt

- Android Studio dùng JBR trong flatpak; terminal cần `JAVA_HOME` trỏ vào đó.
- Chưa rõ quyền theo vai trò (ai sửa được tab nào): cần đọc `apps/deps.py` và quy tắc truy cập trước M3.
- Chưa có endpoint sửa tên người dùng cho chính mình: hỏi lại phạm vi trang Hồ sơ.
- Production phải HTTPS: cấu hình `network_security_config` hiện chỉ cho phép HTTP tới `10.0.2.2`.
- Kiểm thử: unit test ViewModel + tầng refresh token; chạy thật trên emulator qua docker-compose.local.

## 5. Tiến độ

- **M1 (2026-12-11):** code xong và build được; màn Đăng nhập chạy trên emulator. Đã kiểm chứng hợp đồng API bằng tài khoản test (login, /me, refresh có xoay refresh token, sai mật khẩu → `LOGIN_FAILED`). **Chưa kiểm chứng trên UI** (emulator quá chậm) và chưa test tự refresh khi gặp 401.
- Emulator `Medium_Phone` chạy rất chậm trên máy này (ANR "system isn't responding"); nên test trên emulator nhẹ hơn hoặc để Android Studio quản lý.
- Mở emulator từ terminal phải thêm `-read-only` (khoá AVD cũ từ tháng 10 còn sót lại).
