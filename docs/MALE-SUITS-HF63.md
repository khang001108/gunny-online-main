# Nguyên bộ nam HF63

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp repo; ghi đè ba bộ cài chuẩn 7.9.22 E72/E6/Asha302. Giữ các sửa trước, 10 bộ cũ và mọi ảnh cũ.

## Catalog

Thêm 6/19 bộ khớp ảnh SRC, đúng giá **300**: Thợ săn, Thuyền trưởng Jack, Bumble Bee, Siêu nhân điện quang, Naruto, Shin_Cậu Bé Bút Chì. ID mới 10–15, tổng 16 bộ nam. Đã xem toàn bộ 167 thư mục suits nam và 10 bộ đang có; 6 mẫu này chưa nằm trong catalog cũ. 13 mẫu chưa khớp được liệt kê tại [MALE-SUITS-AUDIT.md](MALE-SUITS-AUDIT.md), không thay bằng hình gần giống.

Giữ Công/Thủ/May **5/5/5**, không cường hóa. Mặc bộ vẫn giữ trạng thái vũ khí và ẩn trang phục rời như trước; không xóa các lựa chọn mắt, tóc, áo, nón, kính hoặc trang trí mặt đã lưu. Không đổi sát thương, vật lý hoặc thông số cân bằng.

## Dữ liệu và tài nguyên

- Giữ nguyên ID 0–9, bit sở hữu cũ và phần đầu các bản ghi RMS. Sở hữu mới `male_suits` dùng bit 10–15 riêng, RMS nối marker `0x4d533633` sau mặt HF62.
- Mua bộ cùng các món cũ và sáu loại thời trang mở rộng trong một giao dịch. Không đủ tiền thì không cấp/trừ một phần; món đã có không bị thu phí lại. Server kiểm tra giới tính và sở hữu khi mua, mặc và gửi ngoại hình.
- Mở giới hạn skin nam đến 15; nữ giữ 0–9. Đổi giới tính bỏ chọn bộ nam không hợp lệ. Hồ sơ, lobby/trận, bạn bè, chat và bảng xếp hạng dùng đúng ID mới.
- Giữ 362 ô dữ liệu rèn cũ; nối 6 ô dự phòng cho việc tra ID bộ, thành 368, khởi tạo 0. Bộ vẫn bị từ chối rèn và cheat rèn bỏ qua. RMS forge mới dùng marker `0x46543633`, đọc các marker cũ đến HF62 với số ô đi kèm; vật liệu và cấp rèn cũ giữ nguyên.
- Túi giữ 425 vị trí, nam có 225 ô thời trang, nữ 175. Toàn bộ 218 món thời trang nam vừa túi; mã bộ mới 1536–1541 tách khỏi mặt và các loại khác.
- Mỗi bộ có icon, ảnh đứng, POW và đủ 27 tư thế nguyên bộ E72/E6. Asha có strip riêng 9 trạng thái khớp bộ dựng hình hiện tại. Nạp qua cơ chế trang phục nguyên bộ sẵn có, không thêm giải mã trong vòng vẽ chiến đấu.
- 3.360 tài nguyên nguồn cũ và 40 ảnh admin giữ nguyên hash. Mỗi JAR thêm đúng 24 PNG. Toàn bộ tài nguyên JAR trước đó giữ nguyên CRC/kích thước; tên file tải chuẩn không đổi, không thêm tên phiên bản phụ.
- PhoneCanvas, ArmyFont, ItemRules, Battle, BalanceSettings, hướng dẫn, phòng online và màn kết quả giữ nguyên hash so với đầu tác vụ.

## Kiểm tra

- `MaleSuitsCheck`: 1.234 kiểm tra chỉ số, giá, không thu lặp, mặc bộ, không rèn, mua chung, vị trí túi, giới tính, các chỉ số trong trận và gói dữ liệu thật.
- `MaleSuitsSqlCheck.mjs`: 74 kiểm tra PostgreSQL/PGlite, nâng từ HF62 thật, chạy migration hai lần, sở hữu/giá/giới tính/quyền, giao dịch thất bại và chạy lại UPDATE khi đang mặc bộ ID 15. GUNNY-ALL mới và UPDATE trên DB hiện có đều qua kiểm tra.
- `UiMaleSuitsCheck`: 51 kiểm tra trên mỗi JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB). Gồm ảnh, strip 27/9 trạng thái, RMS HF62, lưu bộ, khôi phục thưởng, trang phục rời bị ẩn như cũ, đổi giới tính và gói hồ sơ/trang bị server.
- `UiWeaponCombatCheck`: 4.004 kiểm tra ở mỗi độ phân giải. Thêm trường hợp nguyên bộ ID 15 qua lobby/snapshot thật, popup hồ sơ và bạn bè; chỉ số đồng nhất với server, đạn và nổ thường/POW tiếp tục hoạt động.
- Hồi quy server mặt, mắt, tóc, kính, nón, áo hai giới đều qua; UI mặt/mắt, HUD và chat cũng qua. SHA256 của sáu JAR/JAD khớp manifest; downloads chỉ có đúng 8 file chuẩn.

Ảnh giả lập, ảnh đối chiếu và hash nằm tại `client/build/male-suits-review`. Chưa đo trên điện thoại Nokia thật.

## Online

Epoch 63 / wire magic `0x474e5953`, yêu cầu backend cùng bản vì gói trang bị có thêm từ sở hữu và 6 ô dữ liệu dự phòng. Repo đã sửa server và SQL; **chưa triển khai backend hoặc chạy SQL trên Supabase thật**.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.
