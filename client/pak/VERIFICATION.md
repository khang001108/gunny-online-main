# E6 PAK — kiểm tra ngày 08/12/2026

Nguồn: E6 7.9.23 hiện hành; SHA-256 JAR nguồn `080707cb46131b54ed462821f5dca902089b8f5bc4b059ed59718ccccd3004e4`. Không sửa bộ cài chuẩn, mã nguồn client thường hoặc backend. Bản thử có tên MIDlet khác và cùng GameRelease/giao thức.

## Đóng gói

| Mục | Kết quả |
| --- | ---: |
| JAR thường | 163.971.383 byte (156,38 MiB) |
| JAR thử PAK | khoảng 962 nghìn byte (0,92 MiB), giảm 99,41% |
| Tài nguyên ngoài JAR | 3.313 |
| Tài nguyên bootstrap giữ trong JAR | 17 |
| PAK chia nhóm | 56, tối đa 3 MiB/shard |
| Tổng dữ liệu PAK | 158.078.233 byte |
| Chỉ mục | 109.435 byte |
| Atlas vũ khí/cánh giữ nguyên cấu trúc | 92 tài nguyên PNG/DAT |
| Giảm dung lượng PNG độc nhất | 5.664.579 byte, chỉ nhận RGBA giống tuyệt đối |

JAR nhỏ hơn chủ yếu do dữ liệu chuyển ra ngoài. Tổng dữ liệu cần chép vẫn khoảng 152 MiB trước nén ZIP. Không đánh đồng giảm JAR với giảm 99% RAM hoặc tổng dung lượng.

## Thực thi trên giả lập

Dùng MicroEmulator thật + extension JSR75 chính thức; đọc file ngoài JAR qua `Connector.open(file://...)`. Client biên dịch CLDC1.1/MIDP2 bằng ECJ + preverify ProGuard, không đóng gói API giả lập vào JAR.

- **PakRuntimeCheck full: 9.279 kiểm tra đạt.** Đọc/kiểm CRC toàn bộ 3.313 tài nguyên. DAT/MP3 giữ byte gốc; PNG sau nén được so kích thước và RGBA bằng bộ giải mã MIDP của giả lập. Kiểm SHA-256 với 10 vector chunk/padding, chỉ mục hỏng, giới hạn tên file, LRU và đóng stream.
- Intro, tạo nhân vật, đại sảnh, phòng luyện tập, trận trên map 0/40/12 và 20 lần resume chạy được. Mỗi map có 100 khung hình sau nạp: **0 lần mở PAK mới**. Không can thiệp vị trí spawn/đạn/chỉ số.
- **PakDownloadCheck: 21 kiểm tra đạt** với HTTP cục bộ và filesystem JSR75 thật: tải lần đầu, không tải lại shard không đổi, sai SHA-256, file thiếu/thừa byte, catalog HTTP404, hỏng file cùng dung lượng, sửa lại, hủy tải, giữ catalog cũ và chỉ kích hoạt bộ hoàn chỉnh.
- **PakRuntimeCheck cold: 173 kiểm tra đạt ở heap 32 MiB.** RAM JVM dùng khoảng 10,42 MiB ở màn hình đầu, 18,13 MiB khi đã tạo nhân vật/vào đại sảnh. Giới hạn cache là 512 KiB; chỉ mục có chi phí RAM riêng.
- Ba trận được kiểm ở heap 96 MiB; RAM dùng cao nhất khoảng 66,85 MiB trong bài kiểm tra, trở về khoảng 22,11 MiB sau khi rời trận. Các số này gồm giả lập/JVM, không phải RAM đo trên Nokia. Bản đồ và terrain đang hoạt động vẫn chiếm RAM lớn.
- **PakAudioMemoryCheck:** bài menu 773.956 byte; đường đọc cũ giữ gần 970 KiB thêm trong phép đo này, đường streaming không giữ nguyên bài (thay đổi heap nhỏ, chịu nhiễu GC). Rewind đầu bài và mark/reset giữa bài khớp byte, không rò FileConnection. Chưa kết luận RAM nội bộ hoặc khả năng phát MP3 của codec Nokia thật.
- 191/200 class cũ giữ nguyên bytecode, gồm Battle và GameRelease; các class thay đổi là điểm nối đọc tài nguyên, bootstrap, audio và metadata dòng của hai inner class PhoneCanvas. Backend không đổi.

## Giới hạn đã biết

- Chưa thử trên Nokia E6 thật. Giả lập mở được không chứng minh thiết bị thật hết OOM hoặc không hỏi quyền đọc file.
- Chưa công bố tăng FPS so với bản thường. Mục tiêu xác nhận ở bản này là không có đọc PAK/mạng trong các khung hình trận đã kiểm; số FPS cần so trên cùng máy/cảnh. PAK không thay đổi renderer.
- Auto download đã chạy qua HTTP thử cục bộ; chưa đưa `publish/` lên máy chủ thật, chưa gắn URL mặc định, chưa kiểm tra TLS/codec của máy Nokia. Cập nhật cần được quản trị viên cung cấp ở một URL tĩnh.
- JSR75 không có seek-read theo offset; chia shard giới hạn lượng skip. Không nạp nguyên PAK để giả lập seek.
- PNGQuant bị ràng buộc pixel: ảnh không đạt bị loại; OxiPNG dùng nén lossless. Không ghép bản đồ/trang phục thành atlas lớn. Giữ các atlas đang hoạt động để tránh tăng RAM.

Lệnh chạy lại ở `README.md`. Báo cáo build đầy đủ cùng SHA-256 tài nguyên nguồn ở `build-report.json`.
