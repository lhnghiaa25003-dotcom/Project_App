# Cách làm việc chung

## Chuẩn bị

Clone repo, mở thư mục có `pom.xml` bằng NetBeans hoặc IDE Java khác, dùng JDK 21 và chạy `mvn test`. Maven tự tải thư viện; không thêm JAR thủ công vào Git.

## Mỗi chức năng một nhánh

```sh
git switch main
git pull --ff-only origin main
git switch -c feature/ten-chuc-nang
```

Sửa chức năng và thêm kiểm thử nghiệp vụ phù hợp. Chạy `mvn test`, rồi kiểm tra những file chuẩn bị commit:

```sh
git status
git add src database docs
# Chỉ thêm các file bạn thực sự thay đổi; không thêm cấu hình hoặc dữ liệu riêng.
git diff --cached
git commit -m "feat: mo ta chuc nang"
git push -u origin feature/ten-chuc-nang
```

Mở pull request trên GitHub từ nhánh của bạn về `main`. Mô tả thay đổi và kết quả kiểm thử; nhờ một thành viên xem trước khi merge. Không force-push `main`. Nếu chưa có quyền push, nhờ chủ repo thêm tài khoản vào Collaborators hoặc làm qua fork/pull request.

## Phân chia mã nguồn

- Quản trị: đăng nhập, tài khoản/quyền, danh mục, đơn vị, sản phẩm, giá và lịch sử giá.
- Kho: nhà cung cấp, nhập kho, lô/hạn dùng, kiểm kê, xử lý hỏng và báo cáo kho.
- Bán hàng: giỏ hàng, thanh toán, hóa đơn/hủy, trả hàng, khuyến mãi và bán chạy.

Controller đọc đầu vào và hiển thị kết quả; Service kiểm tra quyền/nghiệp vụ/giao dịch; DAO chạy JDBC. Thống nhất thay đổi schema và các phương thức dùng chung trước khi sửa. Tiền và số lượng dùng BigDecimal. Giữ các luồng xác nhận một lần và rollback khi có lỗi.

## Dữ liệu và cấu hình

Mỗi người dùng `data/` hoặc MySQL riêng. Chỉ commit script schema/dữ liệu giả lập. `db.properties`, `target/`, `lib/`, `dist/` và tệp IDE riêng đã được bỏ qua. Nếu thay schema, cập nhật cả `database/01_schema_mysql.sql` lẫn `src/main/resources/db/schema.sql` và ghi cách chuyển dữ liệu.
