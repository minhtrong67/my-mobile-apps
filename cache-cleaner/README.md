# Dọn Cache (Cache Cleaner)

App Android native: Kotlin + Jetpack Compose + **Material 3 Expressive**.

## Yêu cầu build
- Android Studio **Meerkat (2024.3.1) trở lên** (cần để dùng AGP 8.9.1; material3 1.4.0 bắt buộc compileSdk 36)
- Gradle 8.11.1 (wrapper có sẵn), AGP 8.9.1, Kotlin 2.2.0, **JDK 17** (như calendar-pro)
- `gradle.properties` lấy theo project calendar-pro
- compileSdk 36, minSdk 26
- APK release: `gradlew.bat assembleRelease` → `app/build/outputs/apk/release/cache-cleaner-1.1.0-release.apk`

Mở thư mục `CacheCleaner` trong Android Studio → Sync → Run.
Nếu Studio báo gợi ý nâng AGP/Gradle, bấm đồng ý; phiên bản nằm ở `gradle/libs.versions.toml`.

## Cách hoạt động
1. Lần đầu app yêu cầu bật **Truy cập dữ liệu sử dụng** (để đọc dung lượng cache của app khác).
2. Quét bằng `StorageStatsManager`, hiển thị tổng cache và danh sách theo dung lượng.
3. Chọn các app → nhấn nút dọn → app mở lần lượt trang *Thông tin ứng dụng* của từng app,
   bạn vào **Bộ nhớ → Xóa bộ nhớ đệm**, quay lại, app tự quét lại và chuyển sang mục tiếp theo.

## Chế độ tự động (không root, không Shizuku)
Dùng Accessibility Service tự bấm **Lưu trữ → Xóa bộ nhớ đệm** cho từng app đã chọn. Thiết lập một lần:
1. Cài Android 13+ báo "Cài đặt bị hạn chế" với APK cài ngoài Play: vào *Thông tin ứng dụng* của Dọn Cache → ⋮ → **Cho phép cài đặt bị hạn chế**.
2. Cài đặt → Trợ năng → Ứng dụng đã cài đặt → **Dọn Cache** → Bật.
3. Cấp **Hiển thị trên ứng dụng khác** (để service mở được Cài đặt khi chạy nền).
Service chỉ nhấn nút có chữ "xóa/clear" + "cache/bộ nhớ đệm", không bao giờ nhấn "Xóa dữ liệu".
Nếu One UI đổi nhãn nút, sửa danh sách `STORAGE_LABELS`/`CLEAR_LABELS` trong `auto/CacheCleanService.kt`.

## Giới hạn của Android
Từ Android 6/8 trở đi, ứng dụng thường **không thể tự xóa cache của app khác**
(quyền `CLEAR_APP_CACHE` chỉ dành cho app hệ thống). Vì vậy bước xóa phải do người dùng bấm trong Cài đặt.
Muốn xóa một chạm: cần Shizuku/root hoặc Accessibility Service tự bấm (Google Play hạn chế loại này).

## Cấu trúc
- `data/CacheScanner.kt` – kiểm tra quyền + quét cache
- `ui/MainViewModel.kt` – trạng thái, bộ lọc, chọn, hàng đợi dọn lần lượt
- `ui/HomeScreen.kt`, `ui/Components.kt` – giao diện M3E (LargeFlexibleTopAppBar, LoadingIndicator,
  ToggleButton, LinearWavyProgressIndicator, cookie shape, motion scheme expressive)
- `ui/theme/Theme.kt` – `MaterialExpressiveTheme` + màu động
