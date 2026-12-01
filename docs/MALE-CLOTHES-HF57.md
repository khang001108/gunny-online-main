# Áo nam HF57

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp vào repo, giữ các sửa trước của người dùng. Ba bộ cài chuẩn 7.9.22 E72/E6/Asha302 ghi đè tên hiện có.

## Catalog và chỉ số

Xác nhận 43 mẫu áo nam đúng ảnh SRC. Một mẫu **Pha trộn** đã có: cập nhật ngay ID 7, giữ ảnh cũ và ô rèn 27, không tạo bản sao. Thêm 42 mẫu mới ở ID 10–51; tổng 52 áo nam. Tên, giá, nguồn tại `client/source-assets/male-clothes/catalog.json`; xem đầy đủ 72 mục tham chiếu và 29 mục chưa khớp ở [MALE-CLOTHES-AUDIT.md](MALE-CLOTHES-AUDIT.md).

Công/Thủ/May cùng nền theo bảng đã chốt cho áo nữ: 50→2, 90→3, 100→4, 150→8, 159→8, 200→7, 270→9, 300→10, 600→15. Các mẫu chưa có ảnh SRC khớp không được tạo chỉ vì có mức giá trong bảng.

Cường hóa dùng chính công thức áo nữ: đích +15 lấy cấu hình từng chỉ số áo nhân nền mới/nền cũ (Công 5, Thủ 10, May 5), rồi nội suy theo cấp rèn. Với nền 8, cấu hình mặc định cho đích Công 469, Thủ 1200, May 160. Tooltip, túi, hồ sơ, Offline và server Online cùng dùng công thức này. Không thay vật lý, tỉ lệ thành công, chi phí, đá/bùa hoặc luật tụt cấp.

## Giữ dữ liệu và tài nguyên

- 230 ô rèn trước đó giữ vị trí; nối 42 ô áo nam thành 272 (230–271). Pha trộn cũ vẫn dùng ô 27 và giữ cấp rèn đã có.
- 275 vị trí túi trước đó giữ nguyên; nối 50 vị trí nam thành 325. Giao diện nam dùng 75 vị trí cũ tại 25–99 rồi phần mới tại 275–324. Nữ vẫn dùng 100–274. Kéo thả dùng cùng ánh xạ ở hiển thị, lưu và server, không đè đồ nữ.
- Quyền sở hữu áo nam mới có hai từ bit riêng, tách khỏi nữ và 12 mặt nạ đồ cũ. Đọc được RMS gốc/HF54/HF55/HF56; khôi phục quà nhiệm vụ giữ mọi loại đồ và cấp rèn.
- Mua đồ cũ và áo nam mở rộng cùng một giao dịch; không đủ tiền thì không trừ tiền/cấp món nào, đồ đã có không bị thu phí lại. Server kiểm tra giới tính, sở hữu và ô rèn.
- Mỗi mẫu mới có icon, đứng, POW và đủ 19/27 tư thế E72/E6. Nạp lớp đang mặc theo cơ chế sẵn có. Ảnh Pha trộn Asha cũ giữ nguyên bộ 9 tư thế đã có.
- 2.144 tài nguyên cũ giữ nguyên hash. Mỗi JAR chỉ thêm 168 PNG áo nam, giữ mọi tài nguyên cũ; font, HUD, hướng dẫn và các sửa riêng của người dùng vẫn nguyên.

## Cập nhật Online

Epoch 57 / wire magic `0x474e5947` yêu cầu backend cùng bản. Repo đã sửa server và SQL, chưa triển khai hoặc chạy SQL trên Supabase thật.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

## Kiểm tra

- `MaleClothesCheck`: 3.810 kiểm tra, gồm Pha trộn giữ ID/cấp rèn, giá, ba chỉ số, mọi cấp rèn, trận thật, giao dịch, sở hữu riêng hai giới, vị trí túi và gói dữ liệu server.
- `MaleClothesSqlCheck.mjs`: 206 kiểm tra PostgreSQL/PGlite; nâng HF56, chạy lại migration, mua/mặc/rèn và quyền truy cập, bảo toàn hai tủ đồ khi chạy lại SQL.
- `UiMaleClothesCheck`: 232 kiểm tra trên từng JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB), gồm ảnh, RMS cũ/mới, khôi phục thưởng, kéo thả phần túi mới, đổi giới tính, trận và đồng bộ server.
- `UiWeaponCombatCheck`: 3.962 kiểm tra ở cả hai độ phân giải, round trip lobby/snapshot thật cho cả nam và nữ; chỉ số khớp server, đạn/nổ thường và POW giữ hoạt động.
- Hồi quy áo/nón/kính nữ, kiểm tra nguồn HUD và các tài nguyên trước đó đều qua.

Ảnh kiểm tra ở `client/build/male-clothes-review/{e72,e6,asha}`; ảnh đối chiếu nguồn `matched-1.png` đến `matched-3.png` (42 mẫu mới). Chưa đo trên điện thoại Nokia thật.
