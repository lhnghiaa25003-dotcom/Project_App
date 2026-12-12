# NOVA Smart — Project_App

Ứng dụng JavaFX quản lý bán hàng và tồn kho cho một cửa hàng: bốn vai trò, 17 nhóm chức năng và 60 tiêu chí nghiệm thu. Dự án dùng Java 21, JavaFX 21, Maven, JDBC và MySQL; có chế độ H2 cục bộ để cả nhóm chạy thử ngay.

## Lấy mã nguồn và chạy

Cài **JDK 21** và **Maven**, rồi chạy:

```sh
git clone https://github.com/luckkynguyen/Project_App.git
cd Project_App
mvn clean test
mvn javafx:run
```

Trong Apache NetBeans, chọn **File → Open Project**, mở thư mục `Project_App` có `pom.xml`, chọn JDK 21 rồi **Run Project**. `nbactions.xml` đã cấu hình chạy JavaFX. Lần đầu build cần Internet để Maven tải thư viện phù hợp hệ điều hành; không cần đưa thư viện vào Git.

## Tài khoản dữ liệu mẫu

| Tài khoản | Vai trò | Mật khẩu mẫu |
|---|---|---|
| `admin` | Quản trị viên | `Nova@12345` |
| `sales` | Nhân viên bán hàng | `Nova@12345` |
| `inventory` | Quản lý kho | `Nova@12345` |
| `manager` | Quản lý bán hàng | `Nova@12345` |

Các tài khoản trên chỉ dành cho dữ liệu giả lập cục bộ. Mỗi thành viên có dữ liệu H2 riêng trong `data/`. Mật khẩu lưu trong CSDL bằng BCrypt.

## Dùng MySQL

1. Tạo database trống `nova_smart` với `utf8mb4` trên MySQL 8.0.16 trở lên.
2. Import `database/01_schema_mysql.sql`; nếu cần dữ liệu giả lập, import tiếp `database/02_sample_data_mysql.sql` vào database vừa tạo.
3. Sao chép `db.properties.example` thành `db.properties` và điền thông tin MySQL trên máy của bạn.
4. Khởi động lại ứng dụng. Nếu không import tài khoản mẫu, tạo quản trị viên đầu tiên tại màn hình khởi tạo.

`db.properties` và `data/` đã được bỏ qua bởi Git. Không commit mật khẩu thật hoặc dữ liệu cửa hàng. Không cần dùng chung một database để sửa mã nguồn; chỉ dùng database chung khi cả nhóm chủ động kiểm thử tích hợp.

## Cùng phát triển

Mỗi thành viên tạo nhánh riêng, commit thay đổi và mở pull request về `main`. Xem [CONTRIBUTING.md](CONTRIBUTING.md) để có lệnh Git cụ thể. Người có quyền quản trị repo cần thêm các tài khoản thành viên vào **Settings → Collaborators** với quyền ghi; truy cập repo công khai tự nó không cấp quyền push.

## Cấu trúc

- `src/main/java/com/nova/smart/`: Controller, Service, DAO, Model, cấu hình và tiện ích.
- `src/main/resources/`: FXML, CSS và schema CSDL.
- `src/test/java/`: 60 kịch bản nghiệm thu, 30 kiểm thử bổ sung và kiểm tra JavaFX tùy chọn.
- `database/`: script MySQL và dữ liệu giả lập.
- `packaging/windows/`: mã NSIS, biểu tượng và script tạo bộ cài Windows.
- `docs/`: hướng dẫn, đối chiếu yêu cầu, kết quả kiểm thử và ảnh giao diện.

## Kiểm thử và đóng gói

```sh
mvn test
mvn package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=lib
```

Bộ kiểm thử hiện có 60 kịch bản nghiệm thu và 30 kiểm thử bổ sung; chạy mặc định trên H2 trong bộ nhớ. Các báo cáo kiểm thử MySQL 8.4.11 của bản bàn giao được lưu trong `docs/test-results/mysql/`. Kiểm thử thường dùng H2 trong bộ nhớ; không thay dữ liệu của ứng dụng đang chạy. Kiểm tra JavaFX riêng cần desktop: `mvn -Dtest=UiSmokeTest -Dnova.ui.smoke=true test`.

Windows x64: chạy `package-windows.ps1` trên máy có JDK 21, Maven và NSIS 3. macOS: chạy `package-macos.command`. Bộ cài và thư viện sinh ra ở `dist/`, `lib/`, `target/` và không được lưu trong lịch sử mã nguồn. Bộ cài Windows trước đó đã được biên dịch chéo và kiểm tra tệp, chưa thử cài/chạy trên Windows thật. Máy in thật cũng cần nghiệm thu tại nơi sử dụng.

Xem [hướng dẫn sử dụng](docs/user-guide.md), [hướng dẫn Windows](docs/windows-install.md) và [đối chiếu nghiệm thu](docs/acceptance-matrix.md).
