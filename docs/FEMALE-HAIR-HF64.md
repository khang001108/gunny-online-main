# Tóc nữ HF64

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp repo, ghi đè ba bộ cài chuẩn 7.9.22 E72/E6/Asha302. Giữ các sửa trước, tóc nam và toàn bộ ảnh cũ.

## Catalog

Thêm 17/51 mẫu tóc trong 7 ảnh khớp SRC, đúng tên và giá. Giữ 10 ID, ảnh và giá tóc cũ; mẫu mới tại ID 10–26, tổng 27 tóc nữ. 34 mẫu chưa khớp được ghi tại [FEMALE-HAIR-AUDIT.md](FEMALE-HAIR-AUDIT.md); không dùng hình gần giống hoặc đổi màu thay thế.

Giữ Công/Thủ/May **5/5/5**, không cường hóa như tóc nam. Giá chỉ ảnh hưởng giao dịch; Tóc vàng óng giữ giá **135** đúng ảnh. Không đổi sát thương, vật lý hoặc thông số cân bằng.

Nguồn `Resource/image/equip/f/hair`, 94 thư mục không tính default và 201 bản ghi XML gồm các biến thể trùng hình. Catalog và nguồn ảnh/hash tại `client/source-assets/female-hair`.

## Dữ liệu và hiệu năng

- Sở hữu `female_hair` riêng, bit 10–26; tóc nam và bit dấu 31 giữ nguyên. Các mã túi tóc dùng chung theo giới tính, server xác nhận đúng từ sở hữu của từng giới. Không dùng mặt nạ tóc nam để cấp tóc nữ.
- RMS nối marker `0x46483634` sau sở hữu bộ nam HF63; không đổi phần đầu hay thứ tự các nhóm cũ. Lựa chọn tóc vẫn dùng phần tóc của bản ghi ngoại hình hiện tại. Khôi phục thưởng nhiệm vụ giữ tóc và cấp rèn cũ.
- Giữ 368 ô dữ liệu rèn cũ; nối 17 ô dự phòng cho ID tóc nữ thành 385, khởi tạo 0. Tóc bị từ chối rèn và cheat bỏ qua. Marker rèn mới `0x46543634` đọc được các marker cũ đến HF63 cùng số ô đi kèm; vật liệu không đổi vị trí.
- Mua chung tóc nữ, áo, nón, kính và giỏ hàng cũ trong một giao dịch; thiếu tiền không cấp/trừ một phần, món đã có không thu lại. Tóc nam tiếp tục đi qua giao dịch nam hiện có.
- Túi giữ 425 vị trí: nam 225 ô thời trang, nữ 175. Đủ toàn bộ 167 món thời trang nữ; kéo thả giữ nguyên vị trí túi nam. Bộ nhớ đệm icon tóc dùng lại các ô hiện có và tách theo giới tính.
- Mỗi kiểu có icon, ảnh đứng, POW và 19/27 tư thế E72/E6. Asha dùng strip riêng 9 trạng thái. Nạp qua cơ chế trang phục có sẵn, không thêm giải mã trong vòng vẽ chiến đấu.
- 3.414 tài nguyên nguồn cũ và 40 ảnh admin giữ nguyên hash. Mỗi JAR thêm đúng 68 PNG; mọi tài nguyên JAR cũ giữ nguyên CRC/kích thước.
- PhoneCanvas, ArmyFont, ItemRules, Battle, BalanceSettings, MaleHairCatalog, hướng dẫn, phòng online và kết quả giữ nguyên hash so với đầu tác vụ.

## Kiểm tra

- `FemaleHairCheck`: 1.907 kiểm tra chỉ số ở mọi cấp rèn, giá, mua/mặc, không thu lặp, mua bốn loại thời trang nữ cùng lúc, giao dịch thất bại, tóc hai giới không lẫn, vị trí túi và gói trang bị server.
- `FemaleHairSqlCheck.mjs`: 131 kiểm tra PostgreSQL/PGlite, nâng từ HF63 thật, chạy migration hai lần, giá/giới tính/quyền, giao dịch thất bại và chạy lại UPDATE khi đang mặc tóc ID 26. GUNNY-ALL mới và UPDATE trên DB hiện có cũng qua kiểm tra.
- `UiFemaleHairCheck`: 100 kiểm tra trên mỗi JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB): ảnh, strip đúng profile, RMS HF63, sở hữu/tóc đang chọn, khôi phục quà, đủ 167 món nữ, kéo thả, đổi giới tính và đọc gói trang bị thật.
- `UiWeaponCombatCheck`: 4.004 kiểm tra ở mỗi độ phân giải, gồm tóc nữ ID 26 và tóc nam ID 31 qua lobby/snapshot, popup hồ sơ, bạn bè và hồ sơ tài khoản. Chỉ số đồng nhất với server, đạn/nổ thường và POW tiếp tục hoạt động.
- Hồi quy server các bộ, mặt, mắt, tóc nam, kính, nón, áo hai giới đều qua. HUD nguồn/JAR và chat ở cả hai độ phân giải qua kiểm tra. SHA256 của sáu JAR/JAD khớp manifest, downloads chỉ có 8 file chuẩn.

Ảnh giả lập, bảng đối chiếu và hash tại `client/build/female-hair-review`. Chưa đo trên điện thoại Nokia thật.

## Online

Epoch 64 / wire magic `0x474e5964`, yêu cầu backend cùng bản vì gói trang bị có thêm từ sở hữu tóc nữ và 17 ô dữ liệu dự phòng. Repo đã sửa server/SQL; **chưa triển khai backend hoặc chạy SQL trên Supabase thật**.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.
