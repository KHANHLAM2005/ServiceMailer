SERVICE MAILER — DIAGRAMS_2

Phong cách đã được người dùng chọn: trắng, đen, xanh đậm. Bộ cũ không bị ghi đè.

MAPPING
0_class_overview -> 00_package_overview và 02–04 (phân biệt package/quan hệ lớp).
1_class_full -> atlas 01a–01g: đủ 17 lớp ứng dụng, mọi thành viên khai báo tường minh; không liệt kê thành viên Java tự sinh.
2_class_gui -> 01a, 01b1/01b2, 01f và 02.
3_class_mail_model -> 01c, 01f, 01g và 03.
4_class_crypto_io -> 01d, 01e và 04.
5_usecase -> 05a mục tiêu và 05b các bước chung; không dùng luồng giao thư bên ngoài như chức năng app.
6_flow_main -> 06.
7_flow_mailing -> 07a–07c; bổ sung 12–14 giải thích các thao tác bị ẩn.
8_flow_setup -> 08a–08b.
9_flow_reader -> 09a–09b.
10_flow_gui -> 10a–10c; thêm 15 và 16.
11_flow_legend -> 11, bố cục nhiều hàng.
Thêm 17: định dạng salt/IV/ciphertext/tag, không vẽ sai tỷ lệ byte.

PHẠM VI
Các sơ đồ phản ánh mã hiện tại, không thêm chức năng xử lý lỗi mà source chưa có. Khả năng lỗi InvalidPathException của GUI và hành vi không dừng sau InterruptedException được ghi rõ. Không có kiểm thử gửi thư mới hoặc bằng chứng Inbox trong bộ này. Không tự tuyên bố phù hợp toàn bộ ГОСТ.
Các view UML có phạm vi chọn lọc, không phải mọi dependency đều được vẽ trong một hình. Các thành viên được ghi đầy đủ ở atlas; các view quan hệ chỉ chọn một số operation. Các trường record là private final; readOnly không có nghĩa List bất biến sâu.

TỆP
html/: nguồn tự chứa, có thể mở offline; svg/: vector; png/: ảnh 300 dpi ở kích thước in dự kiến.
_source/: chương trình dựng hình và dữ liệu lớp, có thể sửa để tạo lại. manifest.json chứa ánh xạ source và mã băm.
qa/: kết quả kiểm tra cấu trúc, hình học và các ghi chú xác minh.

IN
Canvas dọc rộng 170 mm; ngang rộng 250 mm. Đặt đúng hướng A4 theo index. Lề theo yêu cầu báo cáo 30/10/20/20 mm. Cỡ nhỏ nhất 14 đơn vị tương đương ít nhất 9,37 pt ở kích thước này. Không ép hình ngang vào bề rộng trang dọc.

TẠO LẠI
Chạy _source/build_diagrams.py bằng Python có Pillow. Chạy export_svg.py của diagram-design cho từng HTML với --system-fonts; rasterize SVG bằng renderer có hỗ trợ font Cyrillic. Không cần chạy lại chương trình Java.

BẢN XEM GỘP
ServiceMailer_Diagrams_2_A4.pdf: 33 trang, một hình mỗi trang, có mục lục điều hướng PDF. Các trang ngang cần giữ nguyên hướng khi chèn vào báo cáo.

FONT VÀ DỰNG LẠI
Bản xuất hiện tại dùng Arial, Times New Roman, Courier New từ hệ thống macOS. HTML/SVG cần các font này hoặc font thay thế tương thích. PDF nhúng font dùng để xem/in ổn định. Chương trình dựng/kết xuất đang trỏ tới bộ công cụ và font trên máy này; cần chỉnh đường dẫn khi chuyển máy.
