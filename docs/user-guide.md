# NOVA Smart

Ứng dụng desktop quản lý bán hàng và tồn kho cho một cửa hàng, xây dựng theo Forms 02A, 02B, 03, 04, 06, 07, 08 và 10 trong bộ tài liệu được cung cấp.

## Chạy ngay trên máy Mac này

Mở **NOVA Smart.app** hoặc bộ cài **NOVA Smart-1.0.0.dmg** trong thư mục bàn giao. Ứng dụng có Java runtime đi kèm, không cần cài Java hoặc MySQL để thử dữ liệu mẫu.

| Tài khoản mẫu | Vai trò | Mật khẩu mẫu |
|---|---|---|
| `admin` | Quản trị viên | `Nova@12345` |
| `sales` | Nhân viên bán hàng | `Nova@12345` |
| `inventory` | Quản lý kho | `Nova@12345` |
| `manager` | Quản lý bán hàng | `Nova@12345` |

Các tài khoản và hàng hóa trên hoàn toàn là dữ liệu giả lập. Mật khẩu được lưu bằng BCrypt. Khi dùng dữ liệu cửa hàng, cấu hình MySQL trống và tạo quản trị viên đầu tiên ngay trên màn hình khởi tạo.

Bản `.app` dùng thư mục `~/Library/Application Support/NOVA Smart/` để lưu `db.properties` và `data/`. Bản chạy từ mã nguồn dùng thư mục dự án. Hai cách chạy có vùng dữ liệu riêng; có thể trỏ cùng một MySQL qua cấu hình.

## Bộ cài Windows

Bộ cài **Windows 10/11 x64** nằm trong `dist/NOVA-Smart-Setup-1.0.0-Windows-x64.exe`, kèm Java và JavaFX Windows. Cài bằng wizard rồi mở shortcut NOVA Smart. Xem `docs/windows-install.md` để biết nơi lưu dữ liệu, gỡ cài đặt và tạo lại bộ cài.

Bộ cài được biên dịch chéo trên macOS; đã kiểm tra cấu trúc và tính toàn vẹn, chưa chạy thử trực tiếp trên Windows. Bộ cài chưa ký Authenticode.

## Mở bằng Apache NetBeans

1. Chọn **File → Open Project**, chọn thư mục **NOVA-Smart** có `pom.xml`.
2. Chọn JDK 21 cho dự án. Maven sẽ lấy đúng thư viện JavaFX theo hệ điều hành.
3. Chọn **Run Project**. `nbactions.xml` đã cấu hình chạy `javafx:run`.
4. **Test Project** chạy các kiểm thử tự động trên H2 trong bộ nhớ, không thay dữ liệu đang dùng.

Trên Mac hiện tại, cũng có thể mở `Run-NOVA.command` để chạy JAR đã đóng gói cùng thư viện trong `lib/`. `build.command` biên dịch lại và kiểm thử. Nếu chuyển sang Windows/Linux, build lại trên máy đích để Maven tải native JavaFX tương ứng; không dùng nguyên thư viện macOS ARM trong `lib/` trên Windows.

Lệnh tương đương:

```sh
mvn clean package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=lib
mvn javafx:run
mvn test
```

## Chức năng theo vai trò

| Vai trò | Chức năng |
|---|---|
| Nhân viên bán hàng | Tìm mã/tên/mã vạch, giỏ hàng, giá/ưu đãi, tiền mặt/thẻ ghi nhận nội bộ, hóa đơn, hủy hợp lệ, trả một dòng hóa đơn, hoàn tiền, in |
| Quản lý kho | Nhà cung cấp, phiếu nhập nhiều dòng, xác nhận số giao/hỏng/tốt, lô và hạn dùng, tồn kho, kiểm kê, xử lý hàng hỏng/hết hạn, sổ biến động, bốn báo cáo kho |
| Quản lý bán hàng | Khuyến mãi theo phần trăm/số tiền, ngày hiệu lực, số lượng tối thiểu và nhiều sản phẩm; báo cáo bán chạy theo đơn vị/danh mục |
| Quản trị viên | Tài khoản và bốn vai trò, khóa/mở và đặt lại mật khẩu; danh mục, đơn vị, sản phẩm; giá bán theo thời điểm và lịch sử giá |

Mỗi chức năng được kiểm tra quyền ở Service, bao gồm trạng thái hiện tại của tài khoản. Quản trị viên có đúng các chức năng quản trị; không tự động có quyền bán hàng hoặc quản lý kho.

## Thử một vòng nghiệp vụ

1. Đăng nhập `inventory` → **Phiếu nhập hàng** → **Tạo phiếu**. Chọn nhà cung cấp, thêm một hoặc nhiều dòng, nhập số giao và số hỏng. Lưu nháp, sau đó xác nhận. Chỉ `số giao − số hỏng` tăng tồn.
2. Đăng nhập `sales` → **Bán hàng tại quầy**. Tìm sản phẩm, chọn hoặc nhấp đúp để thêm. Đổi số lượng/bỏ dòng, thanh toán đúng phương thức. Xem hóa đơn đã lưu.
3. Trên hóa đơn, chọn một dòng → tạo phiếu trả. Vào **Trả hàng & hoàn tiền** để sửa/xóa nháp hoặc xác nhận. Hoàn tiền tính theo giá thực trả sau giảm giá. Hàng hỏng/hết hạn không tăng tồn bán được.
4. Đăng nhập `inventory` để kiểm tra lịch sử kho và báo cáo. Phiếu kiểm kê lưu tồn tại thời điểm tạo; nếu kho đã phát sinh thêm, hệ thống yêu cầu kiểm đếm lại.
5. Đăng nhập `manager` để đặt ưu đãi và xem bán chạy. Chọn đơn vị để không so sánh kilôgam với cái/hộp.
6. Đăng nhập `admin` để thay giá hoặc lên lịch giá mới; giá hóa đơn cũ không đổi.

Các bảng hỗ trợ tìm từ khóa, lọc theo một trường/giá trị và khoảng ngày khi có trường ngày. Bảng rộng có thanh cuộn ngang. Các báo cáo hỗ trợ chọn ngày, sản phẩm, nhà cung cấp, đơn vị hoặc danh mục phù hợp. Có thể xuất CSV UTF-8 để mở bằng Excel.

## Dùng MySQL 8

Sử dụng MySQL 8.0.16 trở lên (cần hỗ trợ CHECK). Bản triển khai đã được kiểm thử với **MySQL Community 8.4.11**.

1. Tạo một database mới `nova_smart` với `utf8mb4`.
2. Import `database/01_schema_mysql.sql`.
3. Nếu cần dữ liệu mẫu, import tiếp `database/02_sample_data_mysql.sql` vào database vừa tạo. Không import dữ liệu mẫu vào database đang có giao dịch.
4. Tạo tài khoản MySQL riêng có quyền SELECT, INSERT, UPDATE, DELETE trên database này. Các bảng đã được tạo bằng script nên tài khoản ứng dụng không cần quyền quản trị server.
5. Sao chép `db.properties.example` thành `db.properties`, chỉnh URL/user/password tại máy. Đặt file trong thư mục dự án khi chạy NetBeans, hoặc thư mục Application Support ở trên khi chạy `.app`.
6. Giữ `seed.demo=false`. Nếu không import dữ liệu mẫu, màn hình đầu tiên cho phép tạo duy nhất quản trị viên đầu tiên; quản trị viên tạo các tài khoản còn lại.
7. Khởi động lại ứng dụng.

Ứng dụng cũng có thể tự tạo 22 bảng nếu cấu hình trỏ đến database hoàn toàn trống và tài khoản MySQL được cấp CREATE/REFERENCES. Script SQL là cách dễ kiểm tra khi bàn giao. Không cấu hình ứng dụng trỏ vào database của dự án khác.

## Quy tắc dữ liệu

- Tiền dùng `BigDecimal`, làm tròn từng dòng đến VND; số lượng tối đa ba chữ số thập phân và đơn vị đếm chỉ nhận số nguyên.
- Nhập hàng, bán hàng, trả/hủy, kiểm kê và xử lý hỏng chạy trong một JDBC transaction. Lỗi sẽ rollback toàn bộ.
- Giao dịch ghi dữ liệu khóa một hàng chung của cửa hàng và khóa các lô liên quan. Cách này ưu tiên đúng dữ liệu và thứ tự khóa ổn định cho phạm vi một cửa hàng, đổi lại các thao tác ghi được tuần tự hóa.
- Tồn kho là tổng sổ `stock_movements`. Không có nút sửa số tồn trực tiếp. Hàng hết hạn bị loại khỏi tồn bán được.
- Phân bổ bán theo FEFO: hạn gần nhất trước, rồi thời điểm nhận. Ngày hết hạn hôm nay vẫn được bán trong ngày.
- Khuyến mãi chọn mức giảm lớn nhất trong các chương trình hợp lệ, hòa thì ID nhỏ hơn; không cộng dồn nhiều khuyến mãi trên cùng dòng.
- Hoàn tiền phân bổ theo giá trị ròng dòng gốc; lần trả cuối nhận phần dư làm tròn. Trả vượt số mua bị từ chối.
- Xác nhận lại phiếu bị từ chối. Hóa đơn có trả đã xác nhận không được hủy. Hủy tạo bút toán đảo, không xóa hóa đơn.
- Đơn vị và sản phẩm đã có lịch sử được bảo vệ. Bản ghi được ngừng/khóa khi không đủ điều kiện xóa. Giá lịch sử và sổ kho không có chức năng sửa/xóa trực tiếp.

## Cấu trúc mã nguồn

```text
src/main/java/com/nova/smart/
  controller/  giao diện, biểu mẫu, bảng và in
  service/     xác thực, phân quyền, kiểm tra nghiệp vụ, transaction, báo cáo
  dao/         JDBC PreparedStatement, truy vấn SQL và thao tác lưu dữ liệu
  model/       Session, CartItem và mô tả trường biểu mẫu
  config/      kết nối, khởi tạo schema, dữ liệu giả lập
  util/        kiểm tra số lượng, tiền và định danh
src/main/resources/
  fxml/        màn hình đăng nhập, khung ứng dụng, trang làm việc và khung biểu mẫu
  css/         giao diện xanh/trắng theo Form 04
  db/          schema 22 bảng
src/test/java/ kiểm thử nghiệm thu, transaction, quyền, đồng thời và JavaFX tùy chọn
```

Bảng và trường biểu mẫu dùng cấu hình chung để tránh lặp lại các màn hình CRUD; bố cục khung nằm trong FXML, nội dung động được tạo ở Controller. Có thể mở các FXML trong Scene Builder. Không có JavaFX trong Service và không có SQL trong Controller. Thông tin mật khẩu/hash không được trả về danh sách tài khoản.

## Kiểm thử và đóng gói

Kết quả cuối: **60 kịch bản Form 02B + 29 kiểm thử nghiệp vụ bổ sung đạt trên MySQL 8.4.11 và H2**. Kiểm tra JavaFX đã dựng và chụp màn hình đăng nhập cùng 19 trang theo vai trò; đây là kiểm tra bố cục/thành phần, không phải tự động thao tác tất cả hộp thoại. Hai script SQL đã được thử import riêng và có đúng 4 tài khoản, 8 sản phẩm, 8 lô và 8 phát sinh nhập mẫu.

- `docs/acceptance-matrix.md`: đối chiếu 60 tiêu chí và giới hạn kiểm chứng.
- `docs/test-results/`: báo cáo JUnit thực tế.
- `docs/screenshots/`: ảnh giao diện đã kiểm tra.
- `package-macos.command`: tạo app-image bằng jpackage; có lệnh tạo DMG.
- `package-windows.ps1`: build/test bằng Maven và tạo bộ cài NSIS `.exe` trên Windows/JDK 21; các file nguồn đóng gói ở `packaging/windows/`.

Chạy kiểm tra giao diện riêng trên máy có desktop:

```sh
mvn -Dtest=UiSmokeTest -Dnova.ui.smoke=true test
```

Kiểm thử MySQL tùy chọn chỉ dành cho một server thử nghiệm riêng có tài khoản root rỗng; bộ test tạo/xóa các schema `nova_test_*`. Không chạy tùy chọn này vào server chứa dữ liệu thật. Các kiểm thử thường chỉ dùng H2 trong bộ nhớ.

Có bộ cài **macOS Apple Silicon** và **Windows 10/11 x64**. Bản Windows được biên dịch chéo, chưa chạy nghiệm thu trên Windows thật. Chức năng in dùng hộp thoại máy in hệ điều hành; cần kiểm tra thực tế với máy in/khổ giấy được dùng tại cửa hàng. Chưa kiểm thử bằng máy quét mã vạch vật lý, máy in vật lý hoặc chạy nghiệm thu trực tiếp bởi người dùng. Thanh toán CASH/CARD là ghi nhận nội bộ, không kết nối cổng thanh toán, đúng phạm vi tài liệu.

## Sao lưu

Với chế độ cục bộ, thoát ứng dụng rồi sao chép toàn bộ `data/`; khôi phục khi ứng dụng đang đóng. Với MySQL, dùng công cụ dump/backup của MySQL và thử khôi phục vào database khác trước khi thay cấu hình. Giữ `db.properties` ngoài Git. Không xóa thư mục dữ liệu để sửa lỗi khi chưa sao lưu.
