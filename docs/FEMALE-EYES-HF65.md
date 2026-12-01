# Mắt nữ HF65

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp repo, ghi đè ba bộ cài chuẩn 7.9.22 E72/E6/Asha302. Giữ các sửa trước, mắt nam, tóc nữ và mọi ảnh cũ.

## Catalog

Xác nhận 19/51 mẫu trong 7 ảnh khớp SRC: cập nhật Tình ý tại ID 2, thêm 18 mẫu ở ID 10–27, tổng 28 mắt nữ. 32 mẫu chưa khớp được liệt kê tại [FEMALE-EYES-AUDIT.md](FEMALE-EYES-AUDIT.md). Không dùng ảnh gần giống hoặc đổi màu để thay thế.

Tình ý giữ ảnh và ID cũ, giá 75; người đã sở hữu không bị thu tiền lại. Lạnh lùng và Tội nghiệp giữ đúng giá 79. Giữ Công/Thủ/May **5/5/5**, không cường hóa. Không thay sát thương, vật lý hoặc cơ chế chiến đấu.

Nguồn `Resource/image/equip/f/face`: 54 thư mục không tính default, 159 bản ghi XML gồm các biến thể trùng hình. Mắt/biểu cảm kind 5 tách khỏi lớp trang trí mặt.

## Dữ liệu và tài nguyên

- Sở hữu mới `female_eyes` dùng bit 10–27 riêng, RMS nối marker `0x46453635` sau tóc nữ HF64. Không đổi 12 mặt nạ cũ, ID mắt cũ hay từ sở hữu mắt nam.
- Mua cùng mắt, tóc, áo, nón, kính nữ và giỏ hàng cũ trong một giao dịch. Thiếu tiền không cấp/trừ một phần; món đã có không tính tiền lại. Server kiểm tra giới tính và sở hữu.
- Giữ 385 ô dữ liệu rèn cũ; nối 18 ô dự phòng cho ID mắt thành 403, khởi tạo 0. Mắt vẫn bị server từ chối rèn và cheat rèn bỏ qua. Marker mới `0x46543635` đọc được các marker cũ đến HF64 và số ô đi kèm; vật liệu không đổi vị trí.
- Giữ toàn bộ 425 vị trí túi cũ; nối 25 chỗ nữ ở 425–449, thành 450. Nữ có 200 ô thời trang, đủ toàn bộ 185 món hiện có; nam vẫn có 225 ô tại các vị trí cũ. Cùng mã mắt ở hai giới được xác nhận bằng từ sở hữu riêng và vùng túi tương ứng.
- Icon mắt dùng lại vùng bộ nhớ đệm hiện có, phân biệt theo giới tính. Mỗi mẫu mới có ảnh đứng, POW, icon và 19/27 tư thế E72/E6; Asha có strip riêng 9 trạng thái. Nạp qua cơ chế trang phục hiện có, không thêm giải mã trong vòng vẽ chiến đấu.
- 3.567 tài nguyên nguồn cũ và 40 ảnh admin giữ nguyên hash. Mỗi JAR thêm đúng 72 PNG; tất cả tài nguyên JAR cũ giữ nguyên CRC/kích thước, gồm ảnh Tình ý ở ID 2.
- PhoneCanvas, ArmyFont, ItemRules, Battle, BalanceSettings, MaleEyesCatalog, FemaleHairCatalog, hướng dẫn, phòng online và kết quả giữ nguyên hash so với đầu tác vụ.

## Kiểm tra

- `FemaleEyesCheck`: 2.057 kiểm tra chỉ số, giá, cập nhật ID Tình ý cũ, mua/mặc, không thu lặp, giao dịch năm loại thời trang nữ, giới tính, vùng túi mới, nâng túi 425 ô và gói dữ liệu server.
- `FemaleEyesSqlCheck.mjs`: 139 kiểm tra PostgreSQL/PGlite, nâng từ HF64 thật, chạy migration hai lần, bảo toàn dữ liệu, giá Tình ý mới và người đã sở hữu, quyền truy cập, giao dịch thất bại, vùng túi hai giới và chạy lại UPDATE khi đang mặc mắt ID 27. GUNNY-ALL mới và UPDATE trên DB hiện có đều qua kiểm tra.
- `UiFemaleEyesCheck`: 112 kiểm tra trên mỗi JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB): ảnh, strip đúng profile, RMS HF64, giá/sở hữu, khôi phục thưởng, đủ 185 món nữ, kéo thả vào ô mới, đổi giới tính và đọc gói trang bị thật.
- `UiWeaponCombatCheck`: 4.004 kiểm tra ở mỗi độ phân giải, gồm mắt nữ ID 27 và mắt nam ID 30 qua lobby/snapshot, popup hồ sơ, bạn bè và hồ sơ tài khoản. Chỉ số đồng nhất với server, đạn/nổ thường và POW tiếp tục hoạt động.
- Hồi quy server tóc nữ, bộ/mặt/mắt/tóc nam, kính/nón/áo hai giới đều qua. UI tóc nữ, bộ nam, mặt nam, mắt nam, HUD và chat cũng qua. SHA256 của sáu JAR/JAD khớp manifest; downloads chỉ có 8 file chuẩn.

Ảnh giả lập, bảng đối chiếu và kết quả hash tại `client/build/female-eyes-review`. Chưa đo trên điện thoại Nokia thật.

## Online

Epoch 65 / wire magic `0x474e5965`, yêu cầu backend cùng bản vì gói trang bị có thêm sở hữu mắt nữ, ô dữ liệu và vị trí túi. Repo đã sửa server/SQL; **chưa triển khai backend hoặc chạy SQL trên Supabase thật**.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.
