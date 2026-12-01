# Kính nữ HF56

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp vào repo, giữ các sửa trước đó. Ba bộ cài chuẩn 7.9.22 E72/E6/Asha302 ghi đè tên hiện có.

## Catalog và chỉ số

Thêm 22 kính nữ khớp ảnh SRC, tổng 32 món gồm 10 ID cũ. Tên, giá và nguồn tại `client/source-assets/female-glasses/catalog.json`; kiểm kê đầy đủ 48 mẫu trong ảnh tại [FEMALE-GLASSES-AUDIT.md](FEMALE-GLASSES-AUDIT.md). 26 mẫu chưa có nguồn khớp được xác nhận, chưa thêm bằng hình khác.

Chỉ thay May mắn theo giá. Công/Thủ giữ nền 5/5 và công thức cường hóa cũ ở mọi cấp rèn. May dùng bảng trước, bổ sung 45→2, 75→3, 85→3, 125→6, 130→7; giá 150→8. Các mức giá khác trong catalog chỉ là quy ước dùng khi có ảnh khớp, không tạo vật phẩm thiếu ảnh.

Cường hóa May theo nền từng kính: đích +15 = cấu hình `glassesLuck` × nền mới/10, làm tròn; nội suy theo cấp rèn. Ví dụ May nền 6 đạt 180 ở +15 khi cấu hình mặc định là 300. Công/Thủ vẫn tăng theo công thức cũ. Tooltip, túi, hồ sơ, trận Offline và server Online dùng cùng chỉ số. Không thay vật lý, chi phí rèn, tỉ lệ thành công, đá/bùa hoặc luật tụt cấp.

## Dữ liệu và tài nguyên

- Giữ các ID cũ và 208 ô rèn trước đó; nối 22 ô kính thành 230 (ô kính mới 208–229).
- Giữ nguyên 275 vị trí túi, không cần tăng dung lượng: phần thời trang nữ hiện có đủ chỗ. Mã kính mới 512–533 tách khỏi mã vũ khí/áo/nón.
- Quyền sở hữu kính mới dùng một từ bit riêng, hỗ trợ bit dấu 31. Đọc được RMS gốc, HF54, HF55; phần rèn có đánh dấu và số lượng riêng. Khôi phục thưởng nhiệm vụ giữ cả ba loại áo/nón/kính cùng cấp rèn.
- Mua chung áo/nón/kính và đồ cũ trong một giao dịch; không đủ tiền thì không trừ tiền/cấp đồ, món đã có không thu phí lại. Server kiểm tra sở hữu, giới tính và cấp rèn.
- Mỗi kính có icon, đứng, POW, đầy đủ 19/27 tư thế E72/E6; dùng cách nạp lớp nhân vật đang mặc của game, không nạp toàn bộ catalog vào trận.
- 1.968 tài nguyên cũ giữ nguyên hash. Mỗi JAR giữ nguyên toàn bộ tài nguyên trước đó, thêm 88 PNG kính mới. Font, HUD, hướng dẫn và các sửa riêng của người dùng giữ nguyên.

## Online

Epoch 56 / wire magic `0x474e5946` yêu cầu backend cùng bản. Repo đã sửa server và SQL, chưa triển khai hoặc chạy SQL trên Supabase thật.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

## Kiểm tra

- `FemaleGlassesCheck`: 2.233 kiểm tra về bảng giá, Công/Thủ không đổi ở mọi cấp rèn, May trong trận, quyền sở hữu, mua chung, rèn, mã túi và gói dữ liệu server.
- `FemaleGlassesSqlCheck.mjs`: 119 kiểm tra PostgreSQL/PGlite; nâng HF55, bit 31, mua/mặc/rèn, giao dịch thất bại, quyền truy cập và chạy lại SQL.
- `UiFemaleGlassesCheck`: 146 kiểm tra trên từng JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB), gồm ảnh, RMS cũ/mới, khôi phục quà, shop/túi/trận và đồng bộ server.
- `UiWeaponCombatCheck`: 3.950 kiểm tra ở hai độ phân giải, gồm snapshot thật khi mặc đồng thời áo/nón/kính mới; chỉ số server/client khớp, đạn/nổ thường và POW giữ hoạt động.
- Hồi quy áo (2.994 server; 323 UI mỗi độ phân giải), nón (2.600 server; 175 UI mỗi độ phân giải), HUD và các sửa trước đó đã kiểm tra lại.

Ảnh giả lập và đối chiếu ở `client/build/female-glasses-review`. Chưa đo trên Nokia thật.
