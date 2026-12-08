# E6 PAK thử nghiệm — cài song song

Đây là bản E6 640×480 riêng, tên cài đặt **Gunny Java E6 PAK**. Không ghi đè JAR hiện tại, không sửa gameplay/giao thức/server game. Dữ liệu nhân vật offline thuộc bộ cài riêng; đăng nhập online dùng tài khoản cũ.

## Chạy bộ tải về

1. Giải nén **e6-pak.zip** trước. Cài `Gunny-E6-PAK.jar` (hoặc JAD).
2. Chép nguyên thư mục `GunnyE6PAK` vào thẻ nhớ/bộ nhớ của máy hoặc thư mục file system mà giả lập công bố cho Java ME.
3. Mở **Gunny Java E6 PAK**. Nhập đường dẫn tương ứng, ví dụ `file:///E:/GunnyE6PAK/`. Đường dẫn trong giả lập có thể khác đường dẫn Windows.
4. Cho phép đọc/ghi file. Bấm **Chơi**. Lần đầu kiểm tra SHA-256 tất cả PAK; các lần sau kiểm tra dung lượng và CRC khi đọc. **Kiểm tra lại** buộc kiểm tra toàn bộ SHA-256.

Máy/giả lập phải hỗ trợ **JSR75 FileConnection**, MIDP2, CLDC1.1 và đọc file ngoài JAR. Chép PAK vào một thư mục đã có; game chỉ tạo thư mục cuối nếu thiếu. Không nạp tất cả PAK vào RAM. Không cần mạng khi đã chép đủ dữ liệu. Trong cấu hình Java của máy/giả lập, cho phép ứng dụng đọc/ghi dữ liệu; thông báo quyền tùy thiết bị và chữ ký bộ cài.

## Tự tải/cập nhật dữ liệu

Build xuất thêm thư mục `publish/`: quản trị viên có thể đưa nguyên nội dung lên một URL tĩnh riêng. **Chưa tự đăng lên máy chủ.** Điền URL đó trong màn hình PAK hoặc khi build bằng `--asset-url`. Để trống URL để dùng bộ offline.

Nếu bật **Tự kiểm tra dữ liệu mới**, khi bấm Chơi game kiểm tra `catalog.gpi` trước khi khởi tạo game. PAK thiếu/hỏng được tải streaming 4 KiB, kiểm tra dung lượng/SHA-256 rồi đổi tên từ `.part`. Chỉ đổi chỉ mục đang dùng sau khi đủ cả bộ. Cập nhật thất bại sẽ thử bộ dữ liệu cũ; tải bị hủy không kích hoạt bộ dở. Không tải mạng trong khung hình hoặc giữa trận. PAK tên theo nội dung nên bản cập nhật chỉ tải những shard đã đổi. Không tự xóa bộ cũ, tránh mất đường lui.

Ưu tiên HTTPS; HTTP dành cho máy chủ thử trong mạng nội bộ. Không tự hạ HTTPS thành HTTP. Hash giúp phát hiện file hỏng, không thay thế xác thực HTTPS. Catalog chỉ chấp nhận đúng phiên bản client/E6; thay đổi code vẫn phải cập nhật JAR. MIDP không bảo đảm timeout socket trên mọi máy: có nút Hủy, watchdog ngắt kết nối đã mở sau 30 giây không có dữ liệu.

## RAM, độ nét và tốc độ

- Chỉ mục sắp xếp + binary search; PAK chia maps/weapons/outfits/effects/audio/ui, mỗi shard tối đa 3 MiB. Dữ liệu raw; PNG/MP3/DAT đã nén không bị giải nén toàn bộ.
- JSR75 chuẩn không cung cấp seek đọc theo offset. Runtime mở đúng shard rồi skip đến vùng cần đọc, trả stream giới hạn độ dài/CRC. Vì vậy không tuyên bố seek O(1); shard nhỏ giới hạn chi phí skip.
- Lazy loading giữ nguyên các điểm nạp của game. Battle Loading chuẩn bị vũ khí, bản đồ, hiệu ứng/cánh của các nhân vật hiện diện. Nhạc streaming từ PAK thay vì giữ thêm nguyên bài trong byte array. Một số codec thiết bị vẫn có thể đệm nội bộ.
- LRU tối đa 512 KiB/48 ảnh nhỏ, mỗi ảnh tối đa 64 KiB, tính bảo thủ RGBA+overhead. Atlas lớn do đối tượng đang dùng sở hữu. Clear cache khi chuẩn bị/rời trận và khi thiếu RAM; không giải phóng ảnh mà nhân vật/HUD đang giữ. **Đây là giới hạn cache, không phải giới hạn toàn bộ RAM JVM.**
- Giữ atlas vũ khí/cánh sẵn có và điểm neo/kích cỡ nguyên bản. Không ghép trang phục/bản đồ thành atlas lớn làm tăng RAM. Không đổi pixel, scale, gameplay hoặc gói tin.
- Build mặc định giữ nguyên byte tài nguyên. `--optimize-png` dùng PNGQuant/OxiPNG nếu đã cài; chỉ nhận ảnh có RGBA giống tuyệt đối và nhỏ hơn. PNGQuant có thể đổi màu nên kết quả đổi pixel bị loại.
- JAR nhỏ hơn không có nghĩa tổng dữ liệu trên thẻ nhỏ hơn tương ứng. FPS cần đo cùng cảnh/độ phân giải/giả lập; PAK không hứa tăng FPS nếu cảnh đang nghẽn vẽ.

## Build riêng

```powershell
python client/build_pak.py --tools D:/gunny/GunnyNokia/tools --jsr75 client/build/e6-pak-tools/microemu-jsr-75.jar --output D:/gunny/output/e6-pak
```

Compile-only JSR75 SDK: `org.microemu:microemu-jsr-75:2.0.4` từ Maven Central (không đóng gói SDK vào client). Toolchain giống bản thường: ECJ source1.3/target1.2 + ProGuard preverify CLDC. Nguồn game bình thường không bị sửa; adapter kiểm tra các điểm thay thế và fail nếu nguồn đổi. Đầu ra gồm JAR/JAD, dữ liệu, ZIP, báo cáo hash từng tài nguyên. `client/build` và `D:/gunny/output` là vùng sinh build, không đưa JAR/PAK vào Git.

API tham khảo: [Oracle FileConnection](https://www.oracle.com/technical-resources/articles/javame/fileconnection-apis.html), [MIDP Image](https://docs.oracle.com/javame/config/cldc/ref-impl/midp2.0/jsr118/javax/microedition/lcdui/Image.html).

Kiểm tra bằng `python client/pak/test_pak.py --tools D:/gunny/GunnyNokia/tools --output D:/gunny/output/e6-pak-optimized --mode full`. Các mode khác: `cold`, `download`, `audio-pak`, `audio-baseline`. Kết quả và giới hạn phép đo ở `VERIFICATION.md` trong nguồn / `KIEM-TRA.md` trong bộ ZIP.
