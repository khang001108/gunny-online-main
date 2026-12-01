# Nón nam HF58

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp repo, giữ các sửa trước của người dùng. Ba bộ cài chuẩn 7.9.22 E72/E6/Asha302 ghi đè tên hiện có.

## Catalog và chỉ số

Thêm 27 nón nam đúng ảnh SRC, tổng 37 món gồm 10 ID cũ. Các mẫu đã có được đối chiếu trước khi thêm; không có mẫu trong 10 ID cũ được xác nhận khớp tham chiếu. Tên, giá và nguồn tại `client/source-assets/male-hats/catalog.json`; đầy đủ 60 mục và 33 mẫu chưa khớp ở [MALE-HATS-AUDIT.md](MALE-HATS-AUDIT.md).

Chỉ **Thủ** đổi theo giá, dùng bảng nón nữ: 50→2, 60→2, 75→3, 90→3, 100→4, 150→8, 159→8, 200→7, 270→9, 300→10, 400→12, 600→15. Chỉ những món có ảnh khớp mới được tạo.

Cường hóa Thủ giống nón nữ: đích +15 lấy cấu hình `hatDefense` × nền mới/10, làm tròn, rồi nội suy theo cấp rèn. Công/May giữ nền 5/5 và công thức cường hóa cũ ở mọi cấp rèn. Ví dụ nền Thủ 8 đạt 1200 tại +15 khi cấu hình mặc định là 1500. Tooltip, túi, hồ sơ, trận Offline và server dùng chung công thức. Không đổi vật lý, tỉ lệ rèn, chi phí, đá/bùa hoặc luật tụt cấp.

## Giữ dữ liệu và tài nguyên

- 272 ô rèn trước đó giữ vị trí; nối 27 ô nón nam thành 299 (272–298). Áo nam mới vẫn dùng 230–271, mọi đồ nữ và vũ khí giữ ô cũ.
- 325 vị trí túi cũ giữ nguyên; nối 25 vị trí nam thành 350. Túi nam có 150 chỗ (25–99 và 275–349), nữ vẫn dùng 100–274. Đủ chỗ cho toàn bộ tủ đồ nam ngay cả khi không mặc món thời trang nào. Kéo thả dùng ánh xạ thống nhất, không đè đồ nữ.
- Nón nam mới có hai từ bit sở hữu riêng, tách khỏi nữ và 12 mặt nạ đồ cũ. Đọc được RMS gốc đến HF57; khôi phục quà nhiệm vụ giữ mọi tủ đồ và cấp rèn.
- Mua chung áo/nón nam và đồ cũ trong một giao dịch; không đủ tiền thì không trừ tiền/cấp món nào. Món đã sở hữu không thu phí lại; server kiểm tra giới tính, sở hữu và ô rèn.
- Mỗi nón có icon, đứng, POW và đủ 19/27 tư thế E72/E6, nạp theo món đang mặc. 2.480 tài nguyên cũ giữ nguyên hash; mỗi JAR chỉ thêm 108 PNG nón nam và giữ toàn bộ tài nguyên trước đó. Font, HUD, hướng dẫn và các sửa riêng của người dùng giữ nguyên.

## Cập nhật Online

Epoch 58 / wire magic `0x474e5948` yêu cầu backend cùng bản. Repo đã sửa server và SQL; chưa triển khai hoặc chạy SQL trên Supabase thật.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

## Kiểm tra

- `MaleHatsCheck`: 2.741 kiểm tra giá, mọi cấp rèn, Công/May không đổi, Thủ trong trận, sở hữu riêng hai giới, mua chung, vị trí túi và gói dữ liệu server.
- `MaleHatsSqlCheck.mjs`: 146 kiểm tra PostgreSQL/PGlite; nâng HF57, mua/mặc/rèn, giao dịch thất bại, quyền truy cập và chạy lại SQL.
- `UiMaleHatsCheck`: 178 kiểm tra trên từng JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB), gồm ảnh, RMS cũ/mới, khôi phục quà, toàn bộ tủ đồ nam khi bỏ trang bị, kéo thả, đổi giới tính và đồng bộ server.
- `UiWeaponCombatCheck`: 3.962 kiểm tra ở cả hai độ phân giải, round trip lobby/snapshot thật cho hai giới; nón nam dùng một ID có nền khác nón nữ cùng ID để kiểm tra đúng giới. Chỉ số khớp server, đạn/nổ thường và POW giữ hoạt động.
- Hồi quy áo nam (3.864 server), nón nữ (2.738 server), kính nữ (2.371 server), áo nữ (3.132 server); giao diện áo/nón/kính trước đó và kiểm tra nguồn HUD đều qua.

Ảnh giả lập và đối chiếu ở `client/build/male-hats-review`. Chưa đo trên điện thoại Nokia thật.
