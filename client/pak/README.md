# E6 PAK thử nghiệm — cài song song

**Đã dừng làm hướng tối ưu E6 theo yêu cầu chuyển sang Symbian C++.** Mã và hướng dẫn PAK dưới đây được giữ để tham khảo/khôi phục; không phải bản native. Công việc mới nằm tại [../symbian/README.md](../symbian/README.md). Chưa có bản C++ đầy đủ thay thế game Java.

Đã có profile **E72 PAK 320×240** riêng: xem [E72.md](E72.md), build bằng `--profile e72`. Mỗi profile có bộ ảnh, chỉ mục và ngân sách cache riêng; không thay dữ liệu E6 bằng E72 hoặc ngược lại. Asha 302 chưa được xác nhận tương thích bản đầy đủ; có JSR75 không đồng nghĩa đủ heap cho game.

Đây là bản E6 640×480 riêng, tên cài đặt **Gunny Java E6 PAK**. Không ghi đè JAR hiện tại, không sửa gameplay/giao thức/server game. Dữ liệu nhân vật offline thuộc bộ cài riêng; đăng nhập online dùng tài khoản cũ.

## Chạy bộ tải về

1. Giải nén **e6-pak.zip** trước. Cài `Gunny-E6-PAK.jar` (hoặc JAD).
2. Chép nguyên thư mục `GunnyE6PAK` vào thẻ nhớ/bộ nhớ của máy hoặc thư mục file system mà giả lập công bố cho Java ME.
3. Mở **Gunny Java E6 PAK** → **Chọn thư mục** → chọn ổ bộ nhớ/thẻ nhớ → mở folder `GunnyE6PAK` → **Dùng thư mục này**. Dùng phím điều hướng/OK hoặc cảm ứng. Nút **Lên một cấp** để quay lại; **Hủy** giữ lựa chọn cũ. Đường dẫn được tự điền và lưu, không phải gõ.
4. Cho phép đọc/ghi file. Bấm **Chơi**. Game liệt kê thư mục một lần, kiểm tra dung lượng PAK khi mở và CRC từng tài nguyên khi đọc. Không quét SHA-256 cả ~150 MiB trước khi vào game. **Kiểm tra lại** mới buộc kiểm tra toàn bộ SHA-256; file tải mạng luôn được kiểm SHA-256 trước khi nhận.

**Bản sửa cho E6 thật dùng chỉ mục PAK v2. Cần cài JAR mới và chép đủ thư mục `GunnyE6PAK` trong cùng ZIP.** Không chỉ thay JAR rồi dùng bộ PAK v1. Không cần gỡ app/xóa profile offline; giữ cùng tên MIDlet để cập nhật bộ thử. Những PAK cũ thừa không được đọc bởi chỉ mục mới.

Nếu đã có bộ dữ liệu **PAK v2**, bản bổ sung giao diện chọn folder chỉ cần cài đè JAR mới; dữ liệu PAK v2 dùng tiếp được. Đường dẫn chọn qua giao diện được lưu ngay và nhớ ở lần mở sau.

Máy/giả lập phải hỗ trợ **JSR75 FileConnection**, MIDP2, CLDC1.1 và đọc file ngoài JAR. Chép PAK vào một thư mục đã có; game chỉ tạo thư mục cuối nếu thiếu. Không nạp tất cả PAK vào RAM. Không cần mạng khi đã chép đủ dữ liệu. Trong cấu hình Java của máy/giả lập, cho phép ứng dụng đọc/ghi dữ liệu; thông báo quyền tùy thiết bị và chữ ký bộ cài.

## Tự tải/cập nhật dữ liệu

Build xuất thêm thư mục `publish/`: quản trị viên có thể đưa nguyên nội dung lên một URL tĩnh riêng. **Chưa tự đăng lên máy chủ.** Điền URL đó trong màn hình PAK hoặc khi build bằng `--asset-url`. Để trống URL để dùng bộ offline.

Nếu bật **Tự kiểm tra dữ liệu mới**, khi bấm Chơi game kiểm tra `catalog.gpi` trước khi khởi tạo game. PAK thiếu được tải streaming 4 KiB, kiểm tra dung lượng/SHA-256 rồi đổi tên từ `.part`. PAK có sẵn bị hỏng sẽ được báo khi đọc; dùng **Kiểm tra lại** để dò và tải sửa cả file sai cùng dung lượng. Chỉ đổi chỉ mục đang dùng sau khi đủ cả bộ. Cập nhật thất bại sẽ thử bộ dữ liệu cũ; tải bị hủy không kích hoạt bộ dở. Không tải mạng trong khung hình hoặc giữa trận. PAK tên theo nội dung nên bản cập nhật chỉ tải những shard đã đổi. Không tự xóa bộ cũ, tránh mất đường lui.

Ưu tiên HTTPS; HTTP dành cho máy chủ thử trong mạng nội bộ. Không tự hạ HTTPS thành HTTP. Hash giúp phát hiện file hỏng, không thay thế xác thực HTTPS. Catalog chỉ chấp nhận đúng phiên bản client/E6; thay đổi code vẫn phải cập nhật JAR. MIDP không bảo đảm timeout socket trên mọi máy: có nút Hủy, watchdog ngắt kết nối đã mở sau 30 giây không có dữ liệu.

## RAM, độ nét và tốc độ

- Chỉ mục sắp xếp + binary search; PAK chia maps/weapons/outfits/effects/audio/ui. Mục tiêu shard 512 KiB; tài nguyên lớn hơn nằm riêng (tối đa 3 MiB). Sắp theo map/trang bị và bỏ shard trùng hoàn toàn. Dữ liệu raw; PNG/MP3/DAT đã nén không bị giải nén toàn bộ.
- JSR75 chuẩn không cung cấp seek đọc theo offset. Runtime có 4 con trỏ nhàn rỗi tái dùng, mỗi con trỏ có buffer 16 KiB. Audio và game thuê con trỏ riêng, không tranh vị trí đọc. Giữ vị trí khi đọc tiến; mở lại stream khi lùi. Không tuyên bố seek O(1); shard nhỏ giảm lượng skip. Đóng pool nhàn rỗi khi đổi bộ dữ liệu/rời trận; không đóng stream nhạc còn hoạt động.
- Lazy loading giữ nguyên các điểm nạp của game. Battle Loading chuẩn bị vũ khí, bản đồ, hiệu ứng/cánh của các nhân vật hiện diện. Nhạc streaming từ PAK thay vì giữ thêm nguyên bài trong byte array. Một số codec thiết bị vẫn có thể đệm nội bộ.
- Giữ khoảng 4 MiB tài nguyên giao diện thường dùng trong JAR, vẫn giải mã khi cần. JAR khoảng 4,9 MiB thay vì cố giữ dưới 1 MiB.
- LRU ảnh tối đa 1 MiB/96 mục, mỗi ảnh tối đa 192 KiB. Cache ô ảnh bất biến 1 MiB, tra 4 ô thay vì quét cả bảng; ô được cắt/đảo một lần rồi blit lại. Ảnh mutable được vẽ trực tiếp để không giữ nội dung cũ. Cache tư thế nền dốc 384 KiB, cắt bỏ viền trong suốt và giữ nguyên điểm neo, alpha, mọi frame. Cache được giải phóng khi thay nguồn ảnh/rời trận; không giữ atlas cảnh cũ. **Đây là giới hạn các cache, không phải toàn bộ RAM JVM.**
- CRC dùng bảng tra thay vòng lặp từng bit. Bộ đệm giảm số lần gọi đọc file native, kể cả khi codec đọc từng byte. Tiến trình nạp không gửi hàng trăm lần cập nhật Form vào hàng đợi giao diện.
- Giữ atlas vũ khí/cánh sẵn có và điểm neo/kích cỡ nguyên bản. Không ghép trang phục/bản đồ thành atlas lớn làm tăng RAM. Không đổi pixel, scale, gameplay hoặc gói tin.
- Build mặc định giữ nguyên byte tài nguyên. `--optimize-png` dùng PNGQuant/OxiPNG nếu đã cài; chỉ nhận ảnh có RGBA giống tuyệt đối và nhỏ hơn. PNGQuant có thể đổi màu nên kết quả đổi pixel bị loại.
- JAR nhỏ hơn không có nghĩa tổng dữ liệu trên thẻ nhỏ hơn tương ứng. FPS cần đo cùng cảnh/độ phân giải/giả lập; PAK không hứa tăng FPS nếu cảnh đang nghẽn vẽ.

## Build riêng

```powershell
python client/build_pak.py --tools D:/gunny/GunnyNokia/tools --jsr75 client/build/e6-pak-tools/microemu-jsr-75.jar --output D:/gunny/output/e6-pak
```

Compile-only JSR75 SDK: `org.microemu:microemu-jsr-75:2.0.4` từ Maven Central (không đóng gói SDK vào client). Toolchain giống bản thường: ECJ source1.3/target1.2 + ProGuard preverify CLDC. Nguồn game bình thường không bị sửa; adapter kiểm tra các điểm thay thế và fail nếu nguồn đổi. Đầu ra gồm JAR/JAD, dữ liệu, ZIP, báo cáo hash từng tài nguyên. `client/build` và `D:/gunny/output` là vùng sinh build, không đưa JAR/PAK vào Git.

API tham khảo: [Oracle FileConnection](https://www.oracle.com/technical-resources/articles/javame/fileconnection-apis.html), [MIDP Image](https://docs.oracle.com/javame/config/cldc/ref-impl/midp2.0/jsr118/javax/microedition/lcdui/Image.html).

Kiểm tra bằng `python client/pak/test_pak.py --tools D:/gunny/GunnyNokia/tools --output D:/gunny/output/e6-pak-device --mode full`. Các mode khác: `folder`, `cold`, `device`, `battle`, `download`, `audio-pak`, `audio-baseline`. Kết quả và giới hạn phép đo ở `VERIFICATION.md` trong nguồn / `KIEM-TRA.md` trong bộ ZIP.
