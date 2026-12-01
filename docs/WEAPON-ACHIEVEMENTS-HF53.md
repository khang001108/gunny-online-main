# Vũ khí và thành tựu HF53

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Giữ ID 0–9, toàn bộ tài nguyên cũ và dữ liệu đang có. Mười món mới dùng ID 10–19. Bản cài vẫn ghi đè ba tên E72/E6/Asha hiện tại.

| ID | Vũ khí | Nhận ở đâu |
|---|---|---|
| 10 | Búa phá đá | Shop: 180 tiền mua sắm |
| 11 | Tên nỏ | Shop: 220 tiền mua sắm |
| 12 | AK-48 | Shop: 300 tiền mua sắm |
| 13 | Túi vũ khí | Shop: 250 tiền mua sắm |
| 14 | Túc cầu | Shop: 280 tiền mua sắm |
| 15 | Boomerang | Vua bắn ngược 50 lần |
| 16 | Kiếm Thánh | Kỹ thuật siêu phàm 30 lần |
| 17 | Bazooka | Dùng BPOW thành công 100 lần |
| 18 | Ná Thần | Tự tay hạ 100 địch |
| 19 | Búa Minotaure | Hạt nhân thần chưởng 20 lần |

Các nhiệm vụ mới nằm ở Thành tựu, nhận một lần và không xuất hiện trong lượt rút nhiệm vụ ngày/tuần. Tiến độ đã có trong sổ được tính vào mốc mới. Nhận xong vũ khí vào Túi trang bị; không cần mở hòm. Hai đường mua cũ/mới đều chặn vũ khí thưởng. Online dùng số liệu chiến đấu của server, phiếu nhận có kiểm tra lặp và cấp quyền sở hữu cùng giao dịch lưu sổ; Offline dùng sổ RMS riêng, đọc lại quyền đã nhận nếu bị gián đoạn lúc lưu.

Góc trái có nhân vật đang chọn, tên, mũ đỏ Thành tựu (A), biểu tượng đổi chế độ và chấm xanh Online/đỏ Offline. Phím A và vùng chạm mũ/tên mục mở thẳng nhóm Thành tựu. Mũ là ảnh gốc `asset.academyCommon.amademyIcon_big` trong `core.swf`, không dùng ảnh chụp có nền.

Đạn thường/BPOW và nổ trích từ Resource theo `bombconfig.xml` → `BallList.xml`. Búa và Tên nỏ dùng chung nổ theo cấu hình nguồn. Ảnh trang bị sau lưng dùng cùng gốc/cắt khung của avatar hiện tại. E72/E6 giữ các khung nổ; Asha dùng pack gọn nhưng giữ 16 hướng đạn. Chỉ nạp pack của người tham gia trận. Chỉ số/vật lý của ID cũ không đổi. Từ HF54, mười vũ khí mới có ô cường hóa riêng được nối sau 130 ô cũ; cheat mở vũ khí và +15 cũng hỗ trợ các ID này.

## Cập nhật Online

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.

SQL mở rộng giới hạn sở hữu và mã ô túi, không xóa/reset hồ sơ, quà hay cấp rèn. Bố cục túi cũ 0–69 giữ nguyên, mã 70–79 dành riêng cho vũ khí mới. Bộ đọc sổ nhiệm vụ v6 vẫn đọc v1–v5; định dạng túi/thông số Offline giữ phần cũ và bổ sung đủ bit sở hữu mới.

## Kiểm tra

- `WeaponAchievementCheck`: mua, chặn mua vũ khí thưởng, mốc điều kiện, nhận lặp, hai chế độ, đọc sổ v5, gọi QuestService thực và phản hồi cấp vũ khí.
- `WeaponAchievementSqlCheck.mjs`: PostgreSQL thực trong PGlite, chạy migration hai lần, giá mua, sở hữu/trang bị, giả mạo phiếu, nhận lặp và xếp túi.
- `UiWeaponAchievementsCheck`: phím A/chạm, avatar cache, shop/túi, nhận thưởng, lưu lại ID cao, mọi phần đạn/nổ, đọc gói nhận thưởng thật của server; ảnh kiểm tra ở `client/build/weapon-unlock-review`.
- Các kiểm tra cũ về shop, tham gia trận, cường hóa đồ cũ, quà nhiệm vụ, ưu tiên nhiệm vụ, map và danh hiệu được chạy lại theo phạm vi thay đổi.

`QuestSystemCheck` cũ còn lỗi “No online-only template in offline book”; chạy lại bản nguồn chụp trước HF53 cũng lỗi cùng chỗ, do bài này chưa xử lý nhiệm vụ bổ sung HF52. Không sửa hoặc bỏ các nhiệm vụ của người dùng để ép bài cũ đạt. Chưa đo trên điện thoại Nokia thật.
