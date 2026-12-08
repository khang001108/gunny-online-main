# E72 — OutOfMemoryError ngay khi khởi động

Ảnh người chơi cho thấy Alert trong `GunnyMIDlet.startApp`, trước khi vào game. Dung lượng trống của ổ/thẻ không phản ánh heap Java hoặc bộ nhớ bitmap còn lại. Thông báo cũ gộp mọi lỗi với lời nhắc chọn đúng màn hình, gây hiểu nhầm ngay cả khi đã tải đúng E72.

## Thay đổi

- Bỏ nạp sớm những ảnh không có đường vẽ sử dụng: font cũ, fire/pow/stick và các icon sảnh cũ.
- Không giải mã HUD, bản đồ mẫu, hai bộ hero mặc định, toàn bộ đạn/vệt và ảnh tạo nhân vật trong constructor. Giữ icon vũ khí nhỏ, dữ liệu font và hồ sơ cần thiết.
- Tạo nhân vật tải ảnh sau intro. Home chỉ nạp ảnh Home; NPC/nhiệm vụ nạp ảnh khi mở thay vì giữ cả giao diện này ngay trong sảnh.
- HUD và ảnh kết quả tải lúc Loading. Đạn/vệt legacy chỉ nạp khi cần fallback; Tà Thần vẫn có vệt gốc dùng ID 0/5/8. Không nạp file trong đường vẽ đạn.
- Rời trận giải phóng HUD và fallback đạn/vệt. Intro kết thúc giải phóng logo. Trang phục chỉ được nạp một lần sau khi đã khôi phục dữ liệu Offline.
- Lỗi RAM có lời giải thích riêng, không quy thành sai màn hình. Khi khởi động lỗi, dọn tham chiếu canvas trước khi hiện Alert.

Không thay ảnh/nhạc, độ phân giải, cơ chế chơi, giao thức HF81 hoặc định dạng dữ liệu lưu. Không xóa/reset RMS. Cải tiến này tách biệt với phương án tải resource pack/Pak, chưa triển khai tải tài nguyên từ server.

## Bằng chứng và giới hạn

Giả lập MicroEmulator chạy E72 bằng JAR trước sửa: JVM `-Xmx8m` gặp OutOfMemoryError trong giải mã ảnh; `-Xmx12m` khởi tạo được. Sau sửa, `ColdStartMemoryCheck -Xmx8m` vượt qua màn hình âm thanh, intro, tạo nhân vật, đại sảnh, mở đăng nhập và 20 lần pause/resume. Sau resume kiểm tra lại tên, ví, EXP và sở hữu không đổi.

Đo sau GC trong cùng môi trường desktop:

| Mốc | Trước | Sau |
|---|---:|---:|
| Khởi tạo E72 | khoảng 9,17 MB | khoảng 4,12 MB |
| Home sau tạo nhân vật | — | khoảng 5,47 MB |
| 20 lần resume | — | ổn định quanh 5,47 MB |

Các số gồm chi phí giả lập/AWT, là bộ nhớ giữ lại sau GC, không phải đỉnh RAM và không tương đương heap/native bitmap trên Nokia. Chưa có thiết bị E72 thật để xác nhận đúng trường hợp khách. Heap 8 MiB dùng kiểm tra luồng mở game, không phải cam kết mọi trận/vũ khí chạy trong 8 MiB.

`UiStartupIntroCheck`, `UiPropsPractice81Check`, `UiPracticeLabCheck` kiểm tra intro, hộp quà và luyện tập/tái nạp cache trên E72/E6. `UiHairWeaponArtCheck` kiểm tra sprite tóc/đạn; `UiArmyFontCheck` kiểm tra font và popup. Fixture `UiPracticeLabCheck` dùng kho test trực tiếp, không phụ thuộc cheat Offline đã bị gỡ hay file phản hồi server nằm ngoài repo.

Build ghi đè ZIP/JAR/JAD chuẩn. Chỉ cần cập nhật client cho bản sửa RAM này; không cần đổi backend hoặc chạy SQL. Cần người báo thử bộ cài E72 mới trên máy thật để xác nhận.
