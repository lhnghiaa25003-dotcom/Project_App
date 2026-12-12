# Cài NOVA Smart trên Windows

Bộ cài có sẵn trong `dist/NOVA-Smart-Setup-1.0.0-Windows-x64.exe` của mã nguồn. Chép riêng tệp `.exe` sang máy Windows để cài; không cần chép thư viện macOS hoặc cài Java riêng.

## Cài và chạy

1. Dùng Windows 10/11 bản 64-bit, CPU Intel/AMD x64.
2. Mở `NOVA-Smart-Setup-1.0.0-Windows-x64.exe`, chọn thư mục cài và hoàn tất wizard.
3. Mở **NOVA Smart** từ Desktop hoặc Start menu.
4. Dùng tài khoản mẫu `admin`, `sales`, `inventory` hoặc `manager`; mật khẩu chung `Nova@12345`.

Java Temurin 21.0.13.1+2, JavaFX 21.0.5 dành cho Windows và các thư viện JDBC đã được đóng trong bộ cài. Dữ liệu mẫu cục bộ chạy không cần MySQL.

## Dữ liệu và MySQL

- Chương trình được cài theo tài khoản Windows hiện tại, mặc định tại `%LOCALAPPDATA%\Programs\NOVA Smart`.
- Dữ liệu lưu ở `%LOCALAPPDATA%\NOVA Smart\data`.
- Để dùng MySQL, đặt file `db.properties` tại `%LOCALAPPDATA%\NOVA Smart`, dựa theo `db.properties.example` trong thư mục cài. Hướng dẫn tạo database và import SQL nằm trong README.
- Đóng ứng dụng trước khi sao lưu dữ liệu hoặc thay cấu hình.

## Gỡ hoặc cài lại

Dùng Windows Settings → Apps → NOVA Smart → Uninstall, hoặc shortcut Uninstall trong Start menu. Đóng NOVA Smart trước khi gỡ/cài lại. Gỡ chương trình giữ nguyên thư mục dữ liệu và cấu hình ở `%LOCALAPPDATA%\NOVA Smart`.

Nếu ứng dụng không mở, chạy `Diagnose-NOVA.cmd` trong thư mục cài để xem thông báo lỗi.

## Kiểm chứng

Bộ cài được biên dịch chéo bằng NSIS 3.13 trên macOS. Đã kiểm tra checksum tải về, cấu trúc PE của runtime/DLL Windows x64, toàn vẹn JAR, CRC bộ cài và JAR ứng dụng trùng bản đã kiểm thử nghiệp vụ.

Chưa thực hiện cài/chạy/gỡ trên máy Windows thật trong phiên này. Bộ cài chưa ký chứng thư Authenticode. Cần nghiệm thu trực tiếp trên Windows trước khi dùng với dữ liệu cửa hàng thật.

## Tạo lại bộ cài từ mã nguồn

Trên Windows x64 có JDK 21, Maven và NSIS 3, chạy:

```powershell
.\package-windows.ps1
```

Script chạy build/test Maven, tải Java/JavaFX Windows theo checksum được ghim trong `packaging/windows/windows-dependencies.json`, sau đó tạo launcher và bộ cài NSIS trong `dist/`. Các file `.nsi`, biểu tượng và hướng dẫn chẩn đoán đều có trong `packaging/windows/`.

Nguồn công cụ/runtime: [NSIS](https://nsis.sourceforge.io/), [Eclipse Adoptium](https://adoptium.net/temurin/releases/?version=21), [Maven Central](https://repo.maven.apache.org/maven2/org/openjfx/).
