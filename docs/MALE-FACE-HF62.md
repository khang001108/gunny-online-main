# Trang trí mặt nam HF62

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp repo; ghi đè ba bộ cài chuẩn 7.9.22 E72/E6/Asha302. Giữ mắt HF61, ID và tài nguyên cũ cùng các sửa trước của người dùng.

## Catalog và giao diện

20/47 mẫu trong 6 ảnh khớp SRC đã thêm đúng tên và giá. 27 mẫu chưa có ảnh khớp được ghi riêng tại [MALE-FACE-AUDIT.md](MALE-FACE-AUDIT.md). Nguồn là `Resource/image/equip/m/eff`, 74 thư mục không tính default; không dùng hình gần giống hoặc ảnh vẽ lại.

Đây là lớp trang trí mặt mới: khuyên tai, hình xăm, khẩu trang, bong bóng… đeo đồng thời với mắt. Không thay hoặc đổi tên món mắt. Shop nam có Tóc / Mắt / Mặt / Bộ / Cánh; nữ giữ các loại đang có. Ô Mặt riêng bên phải phòng thử và túi hỗ trợ mặc, tháo, thông tin, chuột/chạm và phím. Cánh vẫn truy cập được. Tab hẹp được tạo và lưu lại khi tải UI, không co ảnh lại mỗi khung hình.

Trang trí mặt chỉ thay ngoại hình: Công/Thủ/May **0/0/0**, không cường hóa; không tăng HP, sát thương hoặc đổi vật lý. Mắt và tóc hiện tại vẫn giữ chỉ số cũ.

## Lưu và đồng bộ

- Năm phần trang phục cũ giữ nguyên thứ tự; nối phần thứ sáu cho mặt. RMS `gunny-bag` giữ nguyên phần đầu, nối lựa chọn mặt sau số nguyên `owned`. Dữ liệu cũ tự dùng mặt 0 (không trang trí).
- Sở hữu `male_face` riêng, RMS nối marker `0x4d463632` sau mắt. Không đổi 12 mặt nạ sở hữu cũ hoặc các từ sở hữu áo/nón/kính/tóc/mắt. Khôi phục thưởng nhiệm vụ bảo toàn mặt mới.
- Kind 7, bit trang bị 128; bộ nguyên người và trang phục rời vẫn loại trừ nhau. Không tạo ô rèn mới: 362 ô rèn cũ giữ nguyên. Mặt bị server từ chối cường hóa.
- Giữ 400 vị trí túi cũ; nối 25 chỗ nam thành 425, nam có 225 ô thời trang, nữ giữ 175 ô. Đủ 212 món thời trang nam hiện có khi tháo hết đồ. Mã mặt 1280–1299 riêng; kéo thả tới đủ 9 trang túi nam.
- Mua cùng áo/nón/kính/tóc/mắt và giỏ cũ trong một giao dịch; thiếu tiền không trừ/cấp một phần. Món đã sở hữu không tính tiền lại. Server kiểm tra giới tính và sở hữu.
- Đồng bộ mặt ở hồ sơ, lobby/trận, bạn bè, popup người chơi, chat sảnh và bảng xếp hạng. Chọn giới tính nữ bỏ lớp mặt nam; chuyển Offline/Online giữ dữ liệu riêng.
- Dùng đủ ảnh đứng, icon, POW và 19/27 tư thế tại E72/E6. Không giải mã thêm tài nguyên trong vòng vẽ chiến đấu.

## Bảo toàn và kiểm tra

- 3.200 tài nguyên nguồn cũ và 40 ảnh admin giữ nguyên hash. Mỗi JAR thêm đúng 80 PNG mặt mới. 84 ảnh mắt HF61 và mọi tài nguyên JAR trước đó giữ nguyên.
- Font, mã chiến đấu client/server, thông số cân bằng, hướng dẫn, phòng online và màn kết quả giữ nguyên. Các sửa PhoneCanvas chỉ nối lớp ngoại hình, lưu phần thứ sáu và xóa cache ảnh nhân vật khi thay đồ; HUD V3 và vị trí chat qua kiểm tra nguồn/JAR và giao diện.
- `MaleFaceCheck`: 1.107 kiểm tra giá, sở hữu, mua/mặc, giao dịch chung, chỉ số thực tế không đổi, không rèn, mã túi và gói dữ liệu server.
- `MaleFaceSqlCheck.mjs`: 120 kiểm tra PostgreSQL/PGlite, nâng từ HF61 thật, chạy migration hai lần, giá/giới tính/quyền, giao dịch thất bại và chạy lại UPDATE khi đang mặc mặt mới. GUNNY-ALL mới và UPDATE trên dữ liệu hiện có đều qua kiểm tra.
- `UiMaleFaceCheck`: 119 kiểm tra trên từng JAR E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB). Gồm ảnh, RMS, phục hồi quà, chạm tab Cánh, tháo mặt, kéo thả 9 trang, đổi giới tính, giữ lựa chọn Offline và gói trang bị thật.
- `UiWeaponCombatCheck`: 3.980 kiểm tra ở mỗi độ phân giải, gồm lớp mặt qua lobby/snapshot, hồ sơ và bạn bè; chỉ số, đạn và nổ thường/POW giữ nguyên. HUD/chat ở cả hai độ phân giải qua kiểm tra.
- Hồi quy server/UI mắt, tóc, kính, nón, áo hai giới đều qua. SHA256 của sáu JAR/JAD khớp manifest; `public/downloads` vẫn có đúng 8 file chuẩn.

Ảnh giả lập, ảnh đối chiếu và hash trong `client/build/male-face-review`; chưa đo trên điện thoại Nokia thật.

## Online

Epoch 62 / wire magic `0x474e5952`. Cần backend cùng bản vì gói ngoại hình thêm một phần trang phục và từ sở hữu riêng. Repo đã cập nhật server và SQL; **chưa triển khai backend hoặc chạy SQL trên Supabase thật**.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.
