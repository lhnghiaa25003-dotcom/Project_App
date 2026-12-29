# Các phần bổ sung cho Project_App

Bản này dùng mã nguồn và dữ liệu của ZIP được gửi. Cấu trúc cơ sở dữ liệu, thư viện, tài khoản, giao diện chung và lịch sử Git gốc được giữ nguyên. Những tệp trong `data/` không bị thay đổi. Tệp `target/` được tạo lại khi build.

| Đối chiếu | Phần bổ sung |
| --- | --- |
| Form 02A, 02B và 07 · UC12.1–UC12.4 · AC35–38 | Quản lý bán hàng lọc chương trình theo tên, sản phẩm, trạng thái và khoảng hiệu lực giao nhau. Bảng hiển thị mã và tên các hàng áp dụng. Hộp tạo/sửa cho tìm hàng theo mã hoặc tên. Mức giảm cố định được đối chiếu với giá đầu kỳ và giá đã đặt hiệu lực trong khoảng chạy chương trình. |
| Form 02A, 02B và 07 · UC2.2–UC2.4 · AC3–5 | Giỏ hàng hiển thị tên khuyến mãi đã áp dụng. Khi giá bán thay đổi, mức giảm cố định vượt giá đơn vị sẽ được bỏ qua. Giá và mức giảm trên hóa đơn đã tạo vẫn được lấy từ chứng từ đã lưu. |
| Form 02A, 02B, 06 và 07 · UC4, UC7.6–UC7.7 · AC18, AC29–30 | Tạo lô có mã riêng từ dòng phiếu nhập nháp. Có thể sửa thông tin, xóa lô nháp chưa có giao dịch và xem trạng thái phiếu nhập trong bảng lô. Giữ lô khi chỉnh sửa dòng phiếu. Chỉ xác nhận phiếu nhập mới ghi tăng tồn. |
| Form 02A, 02B, 06 và 07 · UC11 · AC34 | Cảnh báo hạn dùng nhận mã lô và đơn vị. Số tồn lấy từ biến động đến hết ngày tham chiếu. Biểu đồ phân biệt lô đã hết hạn và sắp hết hạn. |

## Dùng thử

- Đăng nhập bằng vai trò quản lý bán hàng. Với dữ liệu demo, dùng `manager` và mật khẩu `Nova@12345`. Vào **Chương trình khuyến mãi**, chọn bộ lọc rồi bấm **Lọc khuyến mãi**. Dùng **+ Thêm** để chọn mức giảm và sản phẩm.
- Với quản lý kho, vào **Phiếu nhập hàng**, chọn phiếu ở trạng thái `DRAFT` và bấm **Tạo lô nháp**. Chọn một dòng nhập đã lưu. Để xem hoặc sửa lô, mở **Tồn kho & lô hàng**.
- Mở **Cảnh báo hạn dùng**, chọn ngày tham chiếu, số ngày, đơn vị hoặc mã lô. Bấm **Xem báo cáo**.

## Kiểm thử bản bổ sung

Chạy `mvn -Dnova.ui.smoke=true test` bằng JDK 21 trên Linux có màn hình ảo. Cả 60 ca đối chiếu Form 10, 34 ca nghiệp vụ và 1 bài kiểm thử JavaFX đều đạt. Bài xuất dữ liệu mẫu chỉ chạy khi bật riêng. Bản bổ sung được kiểm tra trên H2, gồm kiểm tra đọc bản sao dữ liệu gốc. MySQL và Windows là môi trường cần chạy lại để xác nhận bản bổ sung tại máy sử dụng.
