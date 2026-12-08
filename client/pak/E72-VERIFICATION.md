# E72 PAK 320×240 — kiểm chứng

Đây là bản thử riêng, cùng GameRelease 7.9.23. Tài nguyên lấy từ JAR E72 chuẩn; `screen.dat=1`, chỉ mục 320×240. Builder từ chối seed sai độ phân giải. Không sửa backend hoặc logic game. Không công bố số FPS hoặc khả năng chạy trên Nokia thật chỉ dựa vào giả lập.

Kết quả bản đóng gói:

- JAR nguồn E72: 65.758.463 byte, SHA-256 `3de7c9193c8a7a2a24efeaea644081e35042b89f4c2e2776e8bb10fad941260b`.
- JAR PAK: 1.453.143 byte (~1,39 MiB); giữ 114 tài nguyên font/UI trong JAR (524.040 byte), 3.289 tài nguyên ngoài JAR trong 136 PAK. Bộ này giữ nguyên byte tài nguyên nguồn, không dùng ảnh E6 hoặc đổi màu.
- `PakRuntimeCheck full`: **3.644 kiểm tra đạt**, gồm toàn bộ tài nguyên, từ chối chỉ mục sai độ phân giải, intro/sảnh, NPC/luyện tập, trận map 0/40/12, so pixel tư thế dốc và 20 lần resume. 100 frame đã nóng mỗi map không có yêu cầu đọc tài nguyên mới. Heap test 32 MiB, dùng cao nhất khoảng 19,23 MiB trong bài kiểm; gồm chi phí giả lập/JVM, không phải phép đo RAM Nokia thật.
- `cold`: **174 kiểm tra đạt** ở heap 8 MiB. Heap dùng ở màn hình đầu khoảng 4,41 MiB, khi vào sảnh khoảng 6,24 MiB, bao gồm giả lập.
- `device`: **657 kiểm tra đạt**; 512 KiB đọc từng byte chỉ có 64 lần gọi đọc file native nhờ buffer 8 KiB. Kiểm exact pixel crop/clip/transform, cache/budget, con trỏ nhạc/game và mark-reset.
- `folder`: duyệt và lưu folder, tên có dấu/khoảng trắng, hủy/đọc lỗi hoạt động trên UI MIDP + JSR75 thật.
- `download`: **21 kiểm tra đạt** với HTTP cục bộ, file sai hash/thiếu/thừa byte, cancel và fallback dữ liệu cũ. `audio-pak`: streaming, rewind và mark/reset đạt.

Thử `cold --heap 4m` **không đạt**, báo `OutOfMemoryError` tại phần `sun.font.Font2D` của giả lập PC. Đây không phải phép đo trực tiếp trên Asha và không chứng minh chính xác heap tối thiểu của JVM Nokia. Kết quả chỉ cho thấy chưa có một lượt chạy kiểm chứng được trong ngân sách đó; không được dùng thành lời hứa tương thích Asha.

Asha 302: [bảng thông số thiết bị](https://www.nokiaprogramok.hu/modules.php?id=203&name=keszulekinfo&op=show) liệt kê heap Java 4 MB và JSR75. Giới hạn heap Java không phải RAM vật lý của máy. Test JVM 4 MiB chỉ là phép kiểm áp lực bộ nhớ, không mô phỏng chính xác cách JVM Nokia cấp phát ảnh/native memory. Chưa có xác nhận trận chơi được trên Asha 302 thật; không ghi nhãn tương thích chỉ vì đã tách PAK.
