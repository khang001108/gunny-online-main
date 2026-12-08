# E6 PAK v2 — sửa tốc độ cho máy thật, 08/12/2026

Bản sửa tiếp theo phản hồi E6 thật chạy 8–10 FPS và chuyển cảnh chậm. Đây là bản cài song song **Gunny Java E6 PAK**, cùng game 7.9.23. Không sửa backend, gameplay, giao thức, độ phân giải, màu, kích thước hay bỏ hiệu ứng.

## Các thay đổi cụ thể

- UI thường dùng nằm lại trong JAR: 305 tài nguyên, khoảng 4 MiB dữ liệu chưa nén. JAR khoảng 4,85 MiB; không ép dưới 1 MiB nếu làm thẻ nhớ phải đọc liên tục.
- 3.025 tài nguyên ngoài JAR, chia 313 PAK theo map/trang bị. Shard mục tiêu 512 KiB; tài nguyên lớn đứng riêng và bắt đầu ở offset 0. Bỏ shard trùng hoàn toàn.
- Bộ đọc giữ tối đa 4 con trỏ nhàn rỗi, buffer 16 KiB/con trỏ. Hai luồng audio/game thuê con trỏ riêng. Tiến trong stream hoặc quay lại phần còn trong buffer không mở lại file; ra khỏi buffer về phía trước mới skip, lùi xa mới mở lại stream.
- CRC dùng bảng tra 256 mục. Không còn vòng lặp 8 bit cho mỗi byte. Ordinary Play chỉ liệt kê thư mục một lần; kiểm dung lượng khi mở PAK và CRC khi đọc từng tài nguyên. SHA-256 vẫn bắt buộc với file mới tải; nút Kiểm tra lại quét/sửa toàn bộ file, kể cả hỏng cùng dung lượng.
- Không đẩy hàng trăm cập nhật Form vào hàng đợi giao diện khi kiểm danh sách PAK.
- Cache ảnh 1 MiB, cache ô ảnh/glyph bất biến 1 MiB. Ảnh bị cắt/đảo một lần, các khung sau dùng drawImage; ảnh mutable luôn vẽ trực tiếp. Cache dùng lookup 4 ô, không quét 256 ô cho mỗi ký tự.
- Cache tư thế trên nền dốc 384 KiB: giữ đúng kết quả phép xoay gốc, bỏ phần viền hoàn toàn trong suốt, lưu lại điểm neo vật lý. Các frame đi bộ lặp lại không phải chạy lại vòng xoay pixel. Không lượng tử hóa góc hoặc giảm frame animation.
- Chế độ hiện FPS có thêm U/P cả offline: thời gian cập nhật/vẽ, giúp phân biệt nghẽn CPU vẽ với đọc file trên E6.

## Kiểm chứng

Giao diện chọn folder: `PakFolderPickerCheck` đạt **46 kiểm tra** trên Form/List MIDP và filesystem JSR75 thật. Kiểm nút chọn thư mục, duyệt ổ/đi vào folder/lên cấp, chỉ hiện thư mục, tên có dấu/khoảng trắng, lưu và nạp lại cấu hình, hủy không đổi lựa chọn, thư mục không tồn tại và bỏ kết quả bất đồng bộ đến muộn sau khi hủy. `cold` vẫn đạt **174 kiểm tra** ở heap 32 MiB sau thay đổi UI. Bản UI này dùng nguyên dữ liệu PAK v2.

Nguồn gốc JAR thường SHA-256: `080707cb46131b54ed462821f5dca902089b8f5bc4b059ed59718ccccd3004e4`. Bộ cài thường được giữ nguyên.

Các bài kiểm tra dùng MicroEmulator và JSR75 thật, không giả lập asset bằng byte array trong JAR. Kết quả cuối được chạy với JAR đã ECJ compile + ProGuard CLDC preverify:

- `device`: so pixel của crop/alpha/clip và cả 8 transform với drawRegion trực tiếp; kiểm mutable image không bị cache sai; kiểm ngân sách cache. Đọc 512 KiB từng byte chỉ gọi đọc file native 32 lần. 40 lần đổi tài nguyên cùng PAK không mở thêm FileConnection. Hai con trỏ nhạc/game và mark/reset không làm lệch nhau. 200 lần vẽ cùng ô chỉ cắt 1 lần.
- `full`: kiểm mọi tài nguyên trong chỉ mục; DAT/MP3 khớp byte gốc, PNG đổi encoding được so RGBA bằng decoder MIDP. Mở intro, tạo nhân vật, sảnh, NPC/luyện tập, trận map 0/40/12 và 20 lần resume. 100 khung hình đã nóng mỗi map không yêu cầu đọc tài nguyên mới.
- Kiểm tư thế dốc: 2 hướng, 4 độ dốc, 9 frame; ảnh cache khớp pixel và điểm neo với đường vẽ cũ. 90 lần vẽ 9 tư thế đi bộ chỉ tính xoay 9 lần.
- `download`: HTTP cục bộ + JSR75 kiểm tải thiếu/thừa byte/sai hash, cancel, catalog404, sửa file hỏng và giữ bộ cũ khi cập nhật lỗi.
- `cold`: mở tới sảnh ở heap JVM 32 MiB; không hash-scan toàn bộ PAK lúc Play. Trận được kiểm ở heap 96 MiB. Các ngân sách cache không phải giới hạn tổng RAM; terrain/map đang dùng vẫn chiếm bộ nhớ lớn.

Các giá trị đo trên JVM chỉ kiểm được regression, không phải tốc độ CPU/codec/file system của E6. **Chưa đo được FPS sau sửa trên Nokia thật. Không tuyên bố đã tăng từ 8–10 lên một mức FPS cụ thể.** Bộ ZIP này cần được chạy lại trên E6 người dùng đang có để xác nhận tốc độ thực tế.

## Cài bản sửa

Cần **JAR và trọn thư mục GunnyE6PAK v2 cùng ZIP**; chỉ thay JAR rồi giữ PAK v1 sẽ không tương thích. Giữ cùng tên app để cập nhật bộ thử, không cần xóa profile. Nút Kiểm tra lại cố ý chậm vì đọc SHA toàn bộ bộ dữ liệu; không dùng nó cho mỗi lần mở game bình thường.

Auto update có sẵn nhưng chưa được đưa dữ liệu lên máy chủ. Công cụ build và source đều ở client/pak và client/build_pak.py; output chỉ là bộ sinh ra. Tham khảo README/HUONG-DAN và build-report.json trong ZIP.
