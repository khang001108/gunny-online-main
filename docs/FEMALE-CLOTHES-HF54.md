# Áo nữ và menu cheat HF54

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Đối chiếu 75 mẫu trong 10 ảnh: tìm được **41 mẫu có ảnh khớp** trong Resource. Đã kiểm tra cả danh sách ảnh trong bộ RAR gốc: cùng 165 thư mục áo nữ (gồm default), không có thêm ảnh để xác nhận 34 mẫu còn lại. Không dùng tên gần giống để thay ảnh khác.

Danh sách đầy đủ từng ảnh, giá và mã nguồn ở [FEMALE-CLOTHES-AUDIT.md](FEMALE-CLOTHES-AUDIT.md). Metadata và SHA256 nguồn ở `client/source-assets/female-clothes`. Ba bảng ảnh đối chiếu nằm trong `client/build/female-clothes-review/matched-1.png` đến `matched-3.png`.

## Giá, chỉ số và cường hóa

| Giá trong ảnh | Công = Thủ = May tại +0 |
|---:|---:|
| 50 | 2 |
| 90 | 3 |
| 100 | 4 |
| 150 | 8 |
| 159 | 8 |
| 200 | 7 |
| 270 | 9 |
| 300 | 10 |
| 600 | 15 |

Ba mức 100/159/600 do người dùng cho phép tự đặt. Các mẫu khớp dùng đúng giá trong ảnh. Chỉ thêm các mẫu có đủ ảnh gốc; bảng giá không tạo các món thiếu ảnh. Đơn vị dùng ví tiền mua sắm hiện tại của game.

Chỉ số nền được dùng ở tooltip, túi, hồ sơ, trận Offline và server Online. Cường hóa tăng từ nền của chính áo đó: đích +15 lấy trần áo trong cấu hình cân bằng nhân với tỉ lệ nền mới/nền cũ (Công 5, Thủ 10, May 5), rồi nội suy theo cấp rèn. Ví dụ nền 8 mặc định đạt Công 469, Thủ 1200, May 160 tại +15. Giữ nguyên tỉ lệ thành công, đá/bùa, chi phí và luật tụt cấp.

Giữ ID và ảnh 10 áo cũ; các mẫu xác nhận thêm dùng ID 10–50 riêng cho áo nữ. Các ô rèn cũ 0–129 không đổi; nối 10 ô vũ khí mới và 41 ô áo nữ phía sau, tổng 181 ô. Vũ khí HF53 hiện đã cường hóa được. Không thay chỉ số áo nam hoặc các áo nữ cũ chưa khớp ảnh.

Túi giữ nguyên 175 vị trí cũ và nối thêm 50 vị trí thời trang nữ, tổng 225. Quyền sở hữu áo bổ sung tách khỏi 12 mặt nạ tủ đồ cũ. Bản lưu RMS cũ vẫn đọc được; phần rèn bổ sung nối sau vật liệu để không đổi vị trí xu, đá, bùa và phiếu thưởng nhiệm vụ. Kiểm tra mở/khôi phục thưởng xác nhận phần mở rộng không bị mất.

## Cheat

Thêm hàng **MỞ KHÓA TOÀN BỘ VŨ KHÍ**: mở đủ 19 ID đang hỗ trợ, gồm 10 món mới, bỏ ID Cung cũ không dùng. Không đánh dấu thành tựu là đã kiếm được. Offline lưu vào túi; Online chỉ hoạt động nếu server/admin đã bật quyền cheat cho tài khoản. Cheat +15 áp dụng cả vũ khí mới và áo mới đã sở hữu. Bố cục bảy hàng vừa màn hình 320×240.

## Cập nhật và kiểm tra

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

- `FemaleClothesCheck`: 2.896 kiểm tra về giá, sở hữu, cường hóa, chỉ số thật, vị trí ô, chống nhận lặp và quyền cheat.
- `FemaleClothesSqlCheck.mjs`: 178 kiểm tra PostgreSQL/PGlite; migration chạy hai lần, giữ ô cũ, mua/mặc/rèn và quyền service_role.
- Kiểm tra cả `GUNNY-ALL.sql` trên schema mới và chạy lại `GUNNY-ALL.sql` sau khi đã mua/mặc/rèn áo ID cao: giữ nguyên đồ, cấp rèn, tiền và túi.
- `UiFemaleClothesCheck`: 323 kiểm tra trên từng JAR E72, E6 và Asha; ảnh, lưu/đọc lại, thưởng nhiệm vụ, cheat và gói dữ liệu server thật.
- Kiểm tra cũ về chiến đấu, danh hiệu, quà nhiệm vụ, cường hóa, đổi giới tính, đạn/nổ và bong bóng HUD được chạy lại theo phạm vi thay đổi.

Các ảnh cũ và các sửa trước đó về font/NPC/hướng dẫn được đối chiếu hash. Các phép thử dùng giả lập trên PC; chưa đo trên Nokia thật.
