# Kính nam HF59

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp repo, giữ các sửa trước của người dùng. Ba bộ cài chuẩn 7.9.22 E72/E6/Asha302 ghi đè tên hiện có.

## Catalog và chỉ số

Xác nhận 22 mẫu khớp SRC: Radar và Laser cập nhật ngay ID 6/7, giữ nguyên ảnh và cấp rèn; thêm 20 mẫu mới, tổng 30 kính nam. Tên/giá/nguồn ở `client/source-assets/male-glasses/catalog.json`; đầy đủ 48 mục tham chiếu và 26 mẫu chưa khớp tại [MALE-GLASSES-AUDIT.md](MALE-GLASSES-AUDIT.md).

Chỉ **May mắn** đổi theo giá, giống kính nữ: 45→2, 50→2, 75→3, 85→3, 90→3, 100→4, 125→6, 130→7, 150→8. Bảng có các mức khác để dùng khi có ảnh đúng; không tạo món thiếu ảnh chỉ vì có giá. Radar/Laser giá 125 dùng May nền 6.

Cường hóa May giống kính nữ: đích +15 = cấu hình `glassesLuck` × nền mới/10, làm tròn, rồi nội suy theo cấp rèn. Công/Thủ giữ nền 5/5 và công thức cường hóa cũ ở mọi cấp rèn. Với cấu hình May kính mặc định 300, nền May 6 đạt 180 ở +15. Tooltip, túi, hồ sơ, Offline và server dùng cùng công thức. Không đổi vật lý, tỉ lệ rèn, chi phí, đá/bùa hoặc luật tụt cấp.

## Giữ dữ liệu và tài nguyên

- Giữ 299 ô rèn trước đó; nối 20 ô kính nam thành 319 (299–318). Radar/Laser tiếp tục dùng ô 66/67 và giữ cấp rèn đã có.
- Giữ nguyên 350 vị trí túi. 150 chỗ thời trang nam đủ toàn bộ 149 món ngay cả khi không mặc món thời trang nào; nữ giữ vị trí 100–274. Mã kính mở rộng dùng vùng chung 512 trở lên, phân quyền theo giới của vị trí túi.
- Quyền sở hữu kính nam mới có từ bit riêng, tách khỏi nữ và các mặt nạ cũ. Đọc được RMS gốc đến HF58; khôi phục quà nhiệm vụ giữ mọi tủ đồ và cấp rèn.
- Mua chung áo/nón/kính nam và đồ cũ trong một giao dịch. Không đủ tiền thì không trừ tiền/cấp món nào; đồ đã có không bị thu phí lại. Server kiểm tra giới tính, sở hữu và ô rèn.
- Mỗi kính mới có icon, đứng, POW và đủ 19/27 tư thế E72/E6, nạp theo món đang mặc. Bông hồng dùng tư thế gốc chung đã kiểm chứng giữa hai nhánh SRC; chi tiết trong bảng đối chiếu.
- 2.696 tài nguyên cũ giữ nguyên hash, gồm mọi ảnh Radar/Laser. Mỗi JAR chỉ thêm 80 PNG kính nam và giữ toàn bộ tài nguyên trước đó. Bộ 9 tư thế Radar/Laser Asha cũ được giữ nguyên. Font, HUD, hướng dẫn và các sửa riêng của người dùng vẫn nguyên.

## Cập nhật Online

Epoch 59 / wire magic `0x474e5949` yêu cầu backend cùng bản. Repo đã sửa server và SQL; chưa triển khai hoặc chạy SQL trên Supabase thật.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

## Kiểm tra

- `MaleGlassesCheck`: 2.389 kiểm tra giá, Radar/Laser giữ ID/ô rèn, mọi cấp rèn, Công/Thủ không đổi, May trong trận, sở hữu hai giới, mua chung và gói dữ liệu server.
- `MaleGlassesSqlCheck.mjs`: 129 kiểm tra PostgreSQL/PGlite; nâng HF58, mua/mặc/rèn, giao dịch thất bại, quyền truy cập và chạy lại SQL.
- `UiMaleGlassesCheck`: 126 kiểm tra trên từng JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB), gồm ảnh, RMS cũ/mới, khôi phục quà, tủ đồ nam đủ 149 món, kéo thả, đổi giới tính và đồng bộ server.
- `UiWeaponCombatCheck`: 3.962 kiểm tra ở hai độ phân giải; round trip lobby/snapshot thật cho cả hai giới. Kính nam dùng ID có May khác kính nữ cùng ID để kiểm tra đúng giới; chỉ số khớp server, đạn/nổ thường và POW giữ hoạt động.
- Hồi quy nón nam (2.781 server), áo nam (3.904), kính nữ (2.411), nón nữ (2.778), áo nữ (3.172); giao diện trước đó và nguồn HUD được kiểm tra lại.

Ảnh giả lập và đối chiếu ở `client/build/male-glasses-review`. Chưa đo trên điện thoại Nokia thật.
