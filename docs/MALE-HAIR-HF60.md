# Tóc nam HF60

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp repo, giữ các sửa trước của người dùng. Ba bộ cài chuẩn 7.9.22 E72/E6/Asha302 ghi đè tên hiện có.

## Catalog

Thêm 22 kiểu tóc nam khớp ảnh SRC, đúng tên và giá. Giữ 10 ID cũ; kiểu mới tại ID 10–31, tổng 32 kiểu. Ảnh 4 và 5 trùng cùng một trang, đã lọc để không thêm lặp. Tên/giá/nguồn tại `client/source-assets/male-hair/catalog.json`; bảng đối chiếu đủ 66 ô / 58 kiểu, gồm 36 kiểu chưa khớp, tại [MALE-HAIR-AUDIT.md](MALE-HAIR-AUDIT.md).

Tóc giữ nguyên Công/Thủ/May **5/5/5**, không mở cường hóa hoặc đổi tỉ lệ, sát thương, vật lý. Giá chỉ ảnh hưởng giao dịch mua; Phong lưu giữ giá 135 đúng ảnh. Không tạo kiểu mới bằng tóc gần giống, đổi màu hoặc ảnh vẽ thay thế.

## Dữ liệu và tài nguyên

- Giữ 319 ô dữ liệu trang bị cũ; nối 22 ô dự phòng cho việc tra cứu ID tóc, thành 341. Các ô tóc mới luôn bắt đầu 0, server từ chối cường hóa tóc và cheat +15 bỏ qua tóc, giống tóc cũ.
- Giữ 350 vị trí túi trước đó; nối 25 vị trí nam thành 375. Túi nam có 175 chỗ (25–99 và 275–374), nữ vẫn dùng 100–274. Đủ chỗ cho toàn bộ 171 món thời trang nam khi không mặc món nào. Mã tóc mở rộng 768–789 tách khỏi áo/nón/kính.
- Tóc mới có từ bit sở hữu riêng, hỗ trợ bit dấu 31, tách khỏi nữ và mặt nạ tóc cũ. Đọc được RMS gốc đến HF59; khôi phục quà nhiệm vụ giữ mọi đồ và cấp rèn cũ.
- Mua chung tóc/áo/nón/kính và đồ cũ trong một giao dịch; không đủ tiền thì không trừ tiền/cấp món nào. Đồ đã sở hữu không bị thu phí lại; server kiểm tra giới tính và sở hữu.
- Mỗi kiểu có icon, ảnh đứng, POW, đủ 19/27 tư thế E72/E6. Dùng lớp A gốc như tóc cũ, nạp theo tóc đang chọn/mặc và không thêm việc giải mã trong vòng vẽ chiến đấu.
- 2.856 tài nguyên trước đó giữ nguyên hash. Mỗi JAR chỉ thêm 88 PNG tóc mới, giữ mọi tài nguyên cũ; font, HUD, hướng dẫn, sát thương/vật lý và mã chỉ số cũ giữ nguyên.

## Online

Epoch 60 / wire magic `0x474e5950` yêu cầu backend cùng bản. Repo đã sửa server và SQL; chưa triển khai hoặc chạy SQL trên Supabase thật.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

## Kiểm tra

- `MaleHairCheck`: 2.104 kiểm tra chỉ số tóc 5/5/5, không có bonus rèn, mua/mặc/không thu phí lặp, từ chối rèn, mua chung bốn loại thời trang, sở hữu riêng hai giới, mã túi và gói dữ liệu server.
- `MaleHairSqlCheck.mjs`: 133 kiểm tra PostgreSQL/PGlite; nâng HF59, bit 31, mua/mặc, rèn bị từ chối, cheat bỏ qua tóc, giao dịch thất bại, quyền truy cập và chạy lại SQL.
- `UiMaleHairCheck`: 149 kiểm tra trên từng JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB), gồm ảnh, RMS cũ/mới, khôi phục quà, đủ 171 món trong túi nam, kéo thả, đổi giới tính, chỉ số trận không đổi và đồng bộ server.
- `UiWeaponCombatCheck`: 3.966 kiểm tra ở hai độ phân giải; lobby/snapshot thật giữ ID tóc nam 31, chỉ số khớp server, đạn/nổ thường và POW tiếp tục hoạt động.
- Hồi quy kính nam (2.433 server), nón nam (2.825), áo nam (3.948), kính nữ (2.455), nón nữ (2.822), áo nữ (3.216), các giao diện trước đó và nguồn HUD được kiểm tra lại.

Ảnh giả lập, ảnh đối chiếu và hash ở `client/build/male-hair-review`. Chưa đo trên điện thoại Nokia thật.
