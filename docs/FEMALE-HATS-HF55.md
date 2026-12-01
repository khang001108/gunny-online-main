# Nón nữ HF55

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Áp dụng trực tiếp vào repo và ba bộ cài chuẩn 7.9.22 E72/E6/Asha302, ghi đè tên hiện có. Giữ nguyên các sửa trước đó của người dùng.

## Phạm vi

Thêm 27 nón nữ khớp đúng ảnh nguồn, tổng 37 nón nữ gồm 10 ID cũ. Tên, giá và ảnh gốc ở `client/source-assets/female-hats/catalog.json`; kiểm kê đủ 63 món trong ảnh tại [FEMALE-HATS-AUDIT.md](FEMALE-HATS-AUDIT.md). 36 mẫu chưa có ảnh SRC khớp được ghi riêng, chưa thêm bằng ảnh thay thế.

Giá dùng ví tiền mua sắm hiện tại. Nón chỉ thay Thủ theo giá; Công và May giữ nền 5/5 cùng công thức tăng theo cấp rèn cũ. Bảng Thủ: 50→2, 60→2, 75→3, 90→3, 100→4, 150→8, 159→8, 200→7, 270→9, 300→10, 400→12, 600→15. Chỉ những món xác nhận được ảnh mới nhận các mức này.

Thủ tăng từ nền của từng nón: đích +15 lấy cấu hình Thủ nón nhân nền mới/10 rồi nội suy theo cấp rèn. Tooltip, túi đồ, hồ sơ, trận Offline và server Online cùng dùng công thức này. Không đổi vật lý, tỉ lệ thành công, chi phí, đá/bùa hoặc luật tụt cấp.

## Tương thích dữ liệu

- Giữ 181 ô rèn cũ, nối 27 ô nón thành 208; ô rèn cũ 0–129, vũ khí mới 130–139 và áo nữ 140–180 giữ vị trí.
- Giữ 225 vị trí túi hiện có, nối 50 vị trí thời trang nữ thành 275. Mã nón mở rộng 256–282 tách khỏi mã áo/vũ khí cũ.
- Quyền sở hữu nón mở rộng dùng hai từ bit riêng. Đọc được RMS gốc và HF54; phần rèn bổ sung có số lượng riêng, giữ nguyên vị trí vật liệu. Khôi phục quà nhiệm vụ vẫn giữ áo/nón và cấp rèn.
- Mua đồng thời áo, nón, đồ cũ dùng một giao dịch. Không đủ tiền thì không trừ tiền/cấp món nào; món đã sở hữu không thu phí lại.
- Mỗi mẫu có icon, đứng, POW và đủ 19/27 tư thế E72/E6; nạp theo món đang dùng, không nạp cả catalog khi vào trận.
- Tất cả 1.752 tài nguyên đã tồn tại giữ nguyên hash. Ba JAR giữ nguyên toàn bộ tài nguyên cũ và chỉ thêm 108 PNG nón mỗi bản. Font, HUD, hướng dẫn và quy tắc bài học riêng của client giữ nguyên.

## Cập nhật Online

Epoch 55 / wire magic `0x474e5945` yêu cầu backend cùng bản. Repo đã cập nhật server và SQL, chưa triển khai backend hoặc chạy SQL trên Supabase thật.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

## Kiểm tra

- `FemaleHatsCheck`: 2.556 kiểm tra chỉ số, mọi cấp rèn, quyền sở hữu, giá, giao dịch, túi và gói dữ liệu server.
- `FemaleHatsSqlCheck.mjs`: 129 kiểm tra PostgreSQL/PGlite, nâng HF54, giao dịch thất bại, service_role, mua/mặc/rèn và chạy lại SQL.
- `UiFemaleHatsCheck`: 175 kiểm tra trên từng JAR thật E72 (heap 32 MB), E6 (128 MB), Asha302 (16 MB), gồm ảnh, RMS cũ/mới, khôi phục quà, trận và đồng bộ server.
- `UiWeaponCombatCheck`: 3.948 kiểm tra ở cả hai độ phân giải; snapshot thật khớp Thủ/May server khi mặc đồng thời áo và nón mới, đạn/nổ thường và POW giữ hoạt động.
- Các kiểm tra hồi quy áo nữ (2.950 server, 323 UI mỗi độ phân giải), vũ khí/thành tựu (1.072), đổi giới tính (24), chat/emoji HUD và kiểm tra nguồn HUD đều qua.

Ảnh kiểm tra thật nằm trong `client/build/female-hats-review/{e72,e6,asha}`; ảnh đối chiếu nguồn `matched-1.png` / `matched-2.png`. Các phép đo dùng giả lập PC, chưa đo trên điện thoại Nokia thật.
