# Mắt nam HF61

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp repo, giữ các sửa trước của người dùng; ghi đè ba bộ cài 7.9.22 E72/E6/Asha302 theo tên chuẩn hiện có.

## Catalog và ảnh

Xác nhận 23/52 mẫu trong 7 ảnh: cập nhật Kiên cường (ID 1) và Trầm tư (ID 2) tại món cũ, thêm 21 mẫu tại ID 10–30. Tổng catalog nam là 31 biểu cảm, giữ nguyên 10 ID và ảnh cũ. Danh sách đủ tên, giá và 29 mẫu chưa khớp SRC tại [MALE-EYES-AUDIT.md](MALE-EYES-AUDIT.md). Không thay bằng ảnh gần giống hoặc ảnh vẽ lại. Cười mỉm giá 79 đúng ảnh.

Mắt là lớp biểu cảm `equip/m/face`, kind 5, ô Mặt trong UI hiện có. Giữ Công/Thủ/May 5/5/5, không cường hóa; giá chỉ ảnh hưởng giao dịch. Không sửa ảnh có chữ, font, HUD, sát thương, vật lý hoặc cơ chế chiến đấu.

Mỗi mẫu mới có icon, ảnh đứng, POW và đủ 19/27 tư thế E72/E6. Nạp theo biểu cảm đang dùng qua cơ chế tải trang phục có sẵn; không thêm giải mã vào vòng vẽ chiến đấu. Asha giữ nguyên các strip mặt cũ 9 tư thế, dùng strip mới 19 tư thế.

## Sở hữu và lưu dữ liệu

- Giữ 341 ô dữ liệu cũ; nối 21 ô dự phòng cho ID mắt mới, thành 362. Ô mới khởi tạo 0. Server từ chối cường hóa kind 5 và cheat rèn bỏ qua mặt như trước.
- Giữ 375 vị trí túi cũ; nối 25 vị trí nam thành 400. Nam có 200 chỗ thời trang (25–99, 275–399), đủ toàn bộ 192 món; nữ giữ 175 chỗ ở 100–274. Mã mắt mới 1024–1044 không trùng các loại khác.
- Từ sở hữu `male_eyes` riêng, không đổi bit sở hữu mặt cũ hoặc nữ. RMS đọc được các bản cũ đến HF60; khôi phục quà nhiệm vụ giữ đồ, vật liệu và cấp rèn cũ.
- Mua chung mắt, tóc, áo, nón, kính và đồ cũ trong một giao dịch: thiếu tiền thì không cấp/trừ phần nào; món đã có không thu phí lại. Server xác nhận giới tính và sở hữu khi mua/mặc.
- 3.032 tài nguyên nguồn trước đó và 40 ảnh admin giữ nguyên hash. Mỗi JAR thêm đúng 84 PNG, mọi tài nguyên cũ giữ nguyên CRC/kích thước. Các khác biệt client/server trước đó vẫn giữ nguyên, gồm phần hướng dẫn chiến đấu riêng của client.

## Online

Epoch 61, wire magic `0x474e5951`, yêu cầu backend cùng bản. Repo đã cập nhật server/SQL; chưa triển khai backend hoặc chạy SQL trên Supabase thật.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

## Kiểm tra

- `MaleEyesCheck`: 2.600 kiểm tra catalog, chỉ số 5/5/5, mua/mặc, không thu lặp, giao dịch chung năm loại thời trang, từ chối rèn, mã túi, giới tính, cheat và gói server.
- `MaleEyesSqlCheck.mjs`: 140 kiểm tra PostgreSQL/PGlite, gồm nâng HF60, bảo toàn dữ liệu, giá, mua/mặc, lỗi giao dịch, quyền truy cập và chạy lại SQL.
- `UiMaleEyesCheck`: 132 kiểm tra trên từng JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB): ảnh, lưu/đọc RMS, khôi phục thưởng, kéo thả khi có đủ 192 món nam, đổi giới tính, chỉ số trận và gói trang bị thật.
- `UiWeaponCombatCheck`: 3.970 kiểm tra ở mỗi độ phân giải, giữ mắt nam ID 30 và tóc ID 31 qua lobby/snapshot thật, chỉ số khớp server, đạn/nổ thường và POW vẫn hoạt động.
- Hồi quy server: tóc nam 2.146, kính nam 2.475, nón nam 2.867, áo nam 3.990, kính nữ 2.497, nón nữ 2.864, áo nữ 3.258; UI các catalog cũ cũng qua. Thành tựu/vũ khí 1.072, giới tính 24, HUD nguồn và chat hai độ phân giải qua kiểm tra.
- SHA256 của sáu JAR/JAD khớp manifest; `public/downloads` vẫn chỉ có 8 file chuẩn, không thêm tên phiên bản phụ.

Ảnh thực tế, ảnh đối chiếu và kết quả bảo toàn tài nguyên nằm trong `client/build/male-eyes-review`. Chưa đo trên điện thoại Nokia thật.
