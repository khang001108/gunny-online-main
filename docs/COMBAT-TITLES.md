# Danh hiệu chiến đấu

Áp dụng trực tiếp trong repo cho server và hai bộ cài 7.9.22 E72/E6. Bản map phóng to sau đó dùng HF47, bộ cài E72/E6 tên chuẩn; xem `MAP-SCALE.md`. Cần chạy server từ source mới và dùng JAR mới; chưa triển khai lên máy chủ bên ngoài.

## Điều kiện

Server `FightTitles` theo dõi kết quả sát thương thật, không sửa HP, sát thương, RNG, đạo cụ, đường đạn, địa hình hoặc thời gian lượt. Client `CombatTitles` chỉ nhận mã danh hiệu, tên nhân vật và xếp hàng hiển thị.

| Mã | Danh hiệu | Điều kiện server | Ảnh gốc trong game.swf |
| --- | --- | --- | --- |
| 1 | Đòn chí mạng | Đòn đánh gây sát thương chí mạng thật lên địch, lượng HP mất lớn hơn 0. Số sát thương đỏ được ưu tiên cả khi BPOW. | asset.game.achiev7, bitmap 65 |
| 2 | Siêu chuẩn | Phát bắn không BPOW, có tam liên kích; từng viên của cả 3 tia trong một đợt đều gây sát thương lên cùng một địch. | asset.game.achiev3, bitmap 157 |
| 3 | Vua bắn ngược | Địch nằm sau lưng tại lúc bắn, vận tốc ngang lúc phóng ngược chiều mặt nhân vật và đạn gây sát thương lên địch đó. | asset.game.achiev1, bitmap 200 |
| 4 | Hạt nhân thần chưởng | BPOW + hai lần dùng liên kích ×2 thành công + hai lần dùng tăng công 50% thành công + tam liên kích. Một đợt đủ 3 tia trúng cùng mục tiêu là đạt, theo lựa chọn của người dùng; không cần cả 15 viên. | asset.game.achiev2, bitmap 282 |
| 5 | Tức nước vỡ bờ | HP lúc bắn nhỏ hơn 15% HP tối đa, địch có HP nhiều hơn bản thân lúc đó, đòn của nhân vật hạ gục địch và nhân vật còn sống sau xử lý sát thương. Đúng 15% không đạt; tự nổ chết hoặc người khác kết liễu không đạt. | asset.game.achiev4, bitmap 38 |
| 6 | Kỹ thuật siêu phàm | Hoàn thành 3 lượt của chính nhân vật liên tiếp có bắn trúng địch, không viên nào trượt. Nhiều đợt trong một lượt chỉ tính một lượt. Bỏ lượt, bay, băng hoặc có viên trượt làm đứt chuỗi. | asset.game.achiev5, bitmap 185 |

Một vụ nổ lan trúng nhiều nhân vật vẫn chỉ là một tia. Đạn trúng đồng đội, đạn không gây mất HP hoặc số sát thương lớn đơn thuần không tạo danh hiệu. Mỗi danh hiệu tối đa một lần cho mỗi nhân vật trong một lượt; chuỗi kỹ thuật chỉ trao khi vừa đạt ba lượt và có thể đạt lại sau khi đứt chuỗi. Không thay đổi giá thể lực hay giới hạn dùng buff để làm combo dễ hơn.

Observer được gắn ở `GunnyServer.Room.start` sau khi thiết lập đội, Bot và phó bản. Projectile của Bot, NPC và đánh cận chiến/sát thương định kỳ dùng cùng kết quả xác nhận. Không có bộ xét điều kiện trong JAR; chế độ tập/offline không tự tạo danh hiệu.

## Ảnh và hiển thị

Nguồn: `Source Flash/FlashSV1/ui/vietnam/swf/game.swf`. Dùng nguyên ảnh PNG có nền trong suốt, xuất bằng JPEXS rồi thu phóng sẵn cho từng điện thoại. Ảnh gốc `achiev7` viết **“Đòn trí mạng”**; giữ nguyên chữ trong ảnh theo yêu cầu sử dụng tài nguyên SRC. Tên điều kiện trong code/tài liệu là “Đòn chí mạng”.

- Sáu PNG được nạp trong màn chờ trước tài nguyên cánh tùy chọn; chiều rộng 176 px cho E72, 352 px cho E6, giữ tỷ lệ và alpha. Tổng bộ PNG E72 khoảng 83 KiB; ảnh giải mã khoảng 156 KiB ở E72, 626 KiB ở E6.
- Không đọc file, giải mã, xoay hay thu phóng ảnh trong lúc vẽ. Hàng đợi dùng bộ nhớ cố định 128 mục, bộ nhận dùng lại mảng 16 sự kiện; quá tải cực đoan loại mục cũ nhất để tránh tăng RAM vô hạn.
- Mỗi ảnh hiện 1500 ms tính từ khung hình đầu tiên: trượt từ mép phải vào trong 250 ms, dừng ở giữa bên phải (cách mép phải 8 px, ảnh tại y=109), rồi trượt sang trái trong 250 ms cuối. Chuyển động luôn theo hướng phải → trái. Hàng đợi giữ thứ tự server; tạm dừng vẽ lâu không bỏ qua hàng loạt ảnh chưa xem.
- Tên nhân vật nằm trên ảnh. Thông báo lượt tạm nhường chỗ. Nếu kết thúc trận còn danh hiệu, client tiếp tục vẽ khung cảnh trận cho hết ảnh rồi vẽ bảng kết quả; server vẫn kết thúc và lưu kết quả theo lịch hiện tại.
- Khi đang lượt địch, vừa thả đạn, đạn bay, chờ nổ, BPOW cut-in, đóng băng hoặc chờ đồng bộ, ẩn cột buff, lịch sử buff, ba ô đạo cụ, nút BPOW, khung góc/lực và nút bỏ lượt. Khi đến lượt mình và có thể ngắm/giữ lực thì hiện lại. Giữ HP, thể lực, bản đồ nhỏ, thông tin trận và Camera; phần khung HP ghép với BPOW được cắt khi nút ẩn. Vùng chạm của bộ điều khiển ẩn cũng không nhận thao tác. Chỉ thay hiển thị, không xóa buff/đạo cụ hoặc đổi quy tắc chiến đấu.
- Rời trận giải phóng sáu ảnh, tên và hàng đợi. Khi kết nối lại, không phát lại lịch sử cũ quá 45 tick trong gói đầu tiên của một trận.

Xuất lại tài nguyên:

```powershell
python -B client/tools/combat_titles_assets.py --swf '<SRC>/Source Flash/FlashSV1/ui/vietnam/swf/game.swf' --ffdec '<tools>/ffdec/ffdec.jar'
```

Manifest nguồn, symbol, kích thước và SHA256: `client/source-assets/combat-titles/manifest.json`. Hai thư mục `client/assets1` và `client/assets2` chứa `combat-title-1.png` đến `combat-title-6.png`. `client/build.py` kiểm tra đủ lớp và ảnh trước khi thay bộ cài.

## Đồng bộ

Thêm phần mở rộng cuối mỗi snapshot, gồm magic `FTC1`, stream riêng của trận, tick mô phỏng, serial mới nhất, số sự kiện và vòng lịch sử tối đa 16 sự kiện. Mỗi sự kiện chứa serial, tick, actor và title ID. Chi phí 17–177 byte/snapshot; delta/chunk hiện tại vẫn dùng được. Stream không dùng RNG chiến đấu.

Snapshot cũ không có phần mở rộng vẫn đọc được. Gói lặp/cũ không làm hiện lại ảnh; kết thúc trận vẫn nhận danh hiệu cuối. Trình đọc kiểm tra giới hạn, thứ tự serial, actor và mã danh hiệu trước khi thay đổi hàng đợi. Health có `combatTitles:1`, không thêm lệnh cho client tự yêu cầu trao danh hiệu và không đổi epoch giao thức.

## Kiểm tra ngày 28/11/2026

- `FightTitlesCheck`: **12.977** kiểm tra điều kiện, mốc 15%, trượt tia, đạn nổ lan, combo thực sự dùng thành công, tự nổ, giết hộ, Bot/NPC, vòng lịch sử và phòng PvP/Bot/phó bản. Chạy hai mô phỏng có/không observer với cả 10 vũ khí, kiểm tra HP, sát thương, vị trí, đường đạn, địa hình, RNG và lượt giống nhau.
- `UiCombatTitlesCheck`: **1.630** kiểm tra mỗi cấu hình, giả lập MIDP 320×240 với heap 32 MiB và 640×480 với heap 128 MiB. Kiểm tra timer, hàng đợi, khung hình chậm, thời gian hệ thống lùi, gói lỗi, gói lặp/cũ, snapshot server thật, frame ghi lại, nạp trước và giải phóng ảnh. Kiểm tra pixel của từng vùng HUD ở lượt mình, giữ lực, vừa thả đạn, đạn bay, chờ nổ/chuyển lượt, lượt địch, cut-in, đóng băng và chờ mạng; kiểm tra chiều di chuyển danh hiệu. Đây là kiểm tra giả lập trên máy tính, chưa đo FPS trên điện thoại thật.
- Các hồi quy đã qua: `ProjectileSpinHF46Check` (469.130), `WeaponCombatCheck` (457), `FinalSnapshotHF46Check` (22), `BalancePvpCheck` (46.008), `HF42FinishCheck` (3.572), `HF44DungeonBalanceCheck` (1.360), `ChunkPrefetchCheck`, `ShotBatchHF10Check`, `TribalBotWireCheck` (150), `TribalTcpCheck` (144), `UiWeaponCombatCheck` (3.934 trên mỗi cỡ màn hình), `SpearVisualHF20Check` (578).
- So sánh snapshot ở `ShotBatchHF10Check` bỏ qua duy nhất stream ID riêng từng trận; vẫn so toàn bộ trạng thái chiến đấu, sự kiện và tick.
- Build CLDC/MIDP và preverify thành công; xác minh CRC, SHA256, dung lượng JAD, sáu ảnh và lớp đúng trong từng JAR. Ảnh giao diện kiểm tra tại `client/build/combat-titles-review`.
- Chạy `verify.ps1`: phần mới và `SequenceHF5Check` qua; bộ chung tiếp tục dừng ở lỗi cũ `TribalDamageHF4Check: Stage-specific projectile damage: 6`, đã được ghi nhận trước thay đổi này trong `WEAPON-COMBAT-E72.md`. Không sửa cân bằng sát thương để làm kiểm tra cũ này qua.
