# Cache Cleaner

App Android native: Kotlin + Jetpack Compose + **Material 3 Expressive**.

## Yêu cầu build
- material3 **1.5.0** (bản đầu tiên công khai API Material 3 Expressive) → bắt buộc **AGP 9.1.0+** và **compileSdk 37**
- AGP 9.1.1, Gradle 9.3.1 (wrapper có sẵn, tự tải), Kotlin tích hợp sẵn trong AGP, **JDK 17+**
- Android Studio bản hỗ trợ AGP 9.1; cài **Android SDK Platform 37** trong SDK Manager
- `gradle.properties` lấy theo project calendar-pro
- compileSdk 37, targetSdk 36, minSdk 26
- APK release: `gradlew.bat assembleRelease` → `app/build/outputs/apk/release/cache-cleaner-1.2.0-release.apk`

Mở thư mục `cache-cleaner` trong Android Studio → Sync → Run.
Nếu Studio báo gợi ý nâng AGP/Gradle, bấm đồng ý; phiên bản nằm ở `gradle/libs.versions.toml`.

## Cách hoạt động
1. Lần đầu app yêu cầu bật **Truy cập dữ liệu sử dụng** (để đọc dung lượng cache của app khác).
2. Quét bằng `StorageStatsManager`, hiển thị tổng cache và danh sách theo dung lượng.
3. Chọn các app → nhấn nút dọn → app mở lần lượt trang *Thông tin ứng dụng* của từng app,
   bạn vào **Bộ nhớ → Xóa bộ nhớ đệm**, quay lại, app tự quét lại và chuyển sang mục tiếp theo.

## Chế độ tự động (không root, không Shizuku)
Dùng Accessibility Service tự bấm **Lưu trữ → Xóa bộ nhớ đệm** cho từng app đã chọn.
Thiết lập một lần qua ADB (cắm cáp, bật Gỡ lỗi USB):
```
adb install -r cache-cleaner-1.2.0-release.apk
adb shell appops set com.dev.cachecleaner GET_USAGE_STATS allow
adb shell pm grant com.dev.cachecleaner android.permission.WRITE_SECURE_SETTINGS
```
Sau đó cấp **Hiển thị trên ứng dụng khác** trong app. Nhờ `WRITE_SECURE_SETTINGS`, app **chỉ bật trợ năng khi đang dọn**
và tự tắt ngay sau đó, nên app ngân hàng không thấy dịch vụ trợ năng chạy liên tục (nguyên nhân thường gặp của cảnh báo).
Xong có thể tắt Gỡ lỗi USB / Tùy chọn nhà phát triển.
Dọn xong app hiện bảng kết quả; app nào chưa dọn được có lý do + nút "Sao chép nhật ký lỗi" để gửi lại kiểm tra.
Service chỉ nhấn nút có chữ "xóa/clear" + "cache/bộ nhớ đệm", không bao giờ nhấn "Xóa dữ liệu".

## Giới hạn của Android
Từ Android 6/8 trở đi, ứng dụng thường **không thể tự xóa cache của app khác**
(quyền `CLEAR_APP_CACHE` chỉ dành cho app hệ thống). Vì vậy bước xóa phải do người dùng bấm trong Cài đặt.
Muốn xóa một chạm: cần Shizuku/root hoặc Accessibility Service tự bấm (Google Play hạn chế loại này).

## Cấu trúc
- `data/CacheScanner.kt` – kiểm tra quyền + quét cache
- `ui/MainViewModel.kt` – trạng thái, bộ lọc, chọn, hàng đợi dọn lần lượt
- `ui/HomeScreen.kt`, `ui/Components.kt` – giao diện M3E (LargeFlexibleTopAppBar, LoadingIndicator,
  ToggleButton, LinearWavyProgressIndicator, cookie shape, motion scheme expressive)
- `ui/theme/Theme.kt` – `MaterialExpressiveTheme` + màu xanh lá tĩnh (M3 green)
