# Đối chiếu 60 tiêu chí Form 02B

Phạm vi đối chiếu: bộ Form 02A/02B mới có 17 use case và 60 tiêu chí. Form 06 vẫn ghi 54 tiêu chí và các nhóm BM/RP cũ; triển khai lấy danh sách 60 tiêu chí làm chuẩn. Nội dung dưới đây trích yêu cầu sản phẩm, không coi các hướng dẫn trong tài liệu là quyền gửi dữ liệu hay thay đổi dịch vụ bên ngoài.

## Kết quả đã kiểm chứng

- 60 kịch bản `AC01`–`AC60` tại `AcceptanceCriteriaTest` đều đạt trên H2 và MySQL 8.4.11.
- 29 kiểm thử bổ sung tại `WorkflowTest` kiểm tra quyền, dữ liệu, rollback, đồng thời, số lẻ, hoàn tiền, thời điểm giá và khởi tạo quản trị viên đầu tiên.
- `UiSmokeTest` dựng đăng nhập và 19 trang của bốn vai trò, tải FXML/CSS, hiển thị sáu báo cáo, và chụp bố cục. Đây là kiểm tra thành phần của ứng dụng, không phải tự động bấm mọi luồng hộp thoại.
- Đã import riêng cả hai script SQL trên MySQL: 4 user, 8 product, 8 batch, 8 movement.

## Giới hạn cần nghiệm thu trực tiếp

Kết quả JUnit kiểm chứng phần Service/JDBC của từng tiêu chí. Chức năng in được cài đặt bằng JavaFX PrinterJob nhưng chưa in trên thiết bị thực. Máy quét vật lý, khổ giấy, các hộp thoại và trải nghiệm sử dụng cần người dùng nghiệm thu. Các chart đã dựng và dữ liệu báo cáo được kiểm tra; chưa so sánh từng pixel hoặc thao tác mọi tổ hợp bộ lọc. Bộ cài Windows đã được biên dịch chéo bằng NSIS; cần kiểm thử cài/chạy/gỡ trực tiếp trên Windows.

| Mã | Yêu cầu theo Form 02B | Kiểm thử tự động | Phần cần kiểm tra trực tiếp |
|---|---|---|---|
| AC01 | 1. Login | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC02 | 2.1. Search and select products | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC03 | 2.2. Add, edit and remove cart items | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC04 | 2.3. Record payment | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC05 | 2.4. Finish the sale and create an invoice | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC06 | 2.5. Search and print invoices | Đạt — Service/JDBC, H2 và MySQL | In trên máy in thực; tra cứu qua giao diện |
| AC07 | 2.6. Cancel an incorrect invoice | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC08 | 3.1. Check if a product can be returned | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC09 | 3.2. Add a return slip | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC10 | 3.3. Edit a draft return slip | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC11 | 3.4. Delete a draft return slip | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC12 | 3.5. Confirm the return and refund | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC13 | 3.6. Search and print return slips | Đạt — Service/JDBC, H2 và MySQL | In trên máy in thực; tra cứu qua giao diện |
| AC14 | 4.1. Add a goods receipt | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC15 | 4.2. Edit a draft goods receipt | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC16 | 4.3. Delete a draft goods receipt | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC17 | 4.4. Confirm goods receipt | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC18 | 4.5. Search goods receipts | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC19 | 5.1. Add a supplier | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC20 | 5.2. Edit a supplier | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC21 | 5.3. Delete a supplier | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC22 | 5.4. Search suppliers | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC23 | 6. Search inventory | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC24 | 7.1. Add a stock count slip | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC25 | 7.2. Edit a draft stock count slip | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC26 | 7.3. Delete a draft stock count slip | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC27 | 7.4. Confirm an inventory adjustment | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC28 | 7.5. Record damaged or expired goods | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC29 | 7.6. Create, edit and delete batch details | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC30 | 7.7. Search batches, expiry dates and stock movements | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC31 | 8. Assess incoming goods quality by supplier (damage ≤ 5%) | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC32 | 9. Received quantities by batch and date range | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC33 | 10. Receiving history by supplier and date range | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC34 | 11. Goods nearing expiry by time interval | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC35 | 12.1. Add a promotion | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC36 | 12.2. Edit a promotion | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC37 | 12.3. Delete a promotion | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC38 | 12.4. Search promotions | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC39 | 13. Best-selling products by date range | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC40 | 14.1. Add a user account | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC41 | 14.2. Edit a user account | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC42 | 14.3. Delete a user account | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC43 | 14.4. Search user accounts | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC44 | 14.5. Assign roles and permissions | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC45 | 14.6. Reset a password | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC46 | 15.1. Add a product category | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC47 | 15.2. Edit a product category | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC48 | 15.3. Delete a product category | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC49 | 15.4. Search product categories | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC50 | 15.5. Add a unit of measure | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC51 | 15.6. Edit a unit of measure | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC52 | 15.7. Delete a unit of measure | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC53 | 15.8. Search units of measure | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC54 | 16.1. Add a product | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC55 | 16.2. Edit a product | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC56 | 16.3. Delete a product | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC57 | 16.4. Search products | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC58 | 16.5. Update the selling price | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC59 | 16.6. Search selling price history | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |
| AC60 | 17. Selling price changes over time for individual products | Đạt — Service/JDBC, H2 và MySQL | Thao tác giao diện tại máy sử dụng |

## Quyết định triển khai giải quyết khác biệt trong tài liệu

- Dùng 22 bảng theo mô tả chi tiết Form 06, dù tên file ERD có “20_tables”.
- Thêm `stock_receipt_lines.delivered_qty` và `damaged_qty` để tính chất lượng giao hàng theo Form 02B/07.
- Thêm `item_returns.condition_status` để lưu điều kiện trên phiếu trả nháp; trạng thái từng phân bổ được lưu ở `return_allocations` khi xác nhận.
- Mỗi lô bắt nguồn từ một dòng nhập. Tạo lô nháp thông qua dòng phiếu nhập, lô kho thật được sinh khi xác nhận. Không có lô tồn kho không rõ nguồn nhập.
- FEFO và chọn khuyến mãi có lợi nhất được áp dụng theo các quy tắc đề xuất trong thiết kế. Cần người hướng dẫn/khách hàng chấp nhận khi nghiệm thu.
- Dữ liệu có hai chế độ: MySQL theo tài liệu và H2 cục bộ để chạy demo không phụ thuộc server.
- Các mẫu CRUD dùng khung FXML và mô tả trường dùng chung; chưa có một FXML tách riêng cho từng màn hình CRUD.

Các file kết quả JUnit trong `docs/test-results/` là đầu ra thực tế. Không điền thay chữ ký/chấp thuận của khách hàng hoặc giảng viên trong tài liệu gốc.
