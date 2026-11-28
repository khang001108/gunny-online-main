# Map phóng to 125% · HF47

Theo lựa chọn của người dùng, chỉ phóng nền và địa hình; giữ nguyên cỡ nhân vật, NPC, đạn và HUD. Đã gỡ toàn bộ phần nối thân đất của cách sửa trước.

## Kích thước và va chạm

- Cả 12 map PvP/Huyệt Ma Kiến/Tà Thần: **480×264 → 600×330**, tăng 25% mỗi chiều, không cắt bỏ map.
- Ảnh E72 là 600×330; E6 là 1200×660. Nền trời được phóng 125% rồi cắt vừa màn hình 320×240 hoặc 640×480.
- Server lấy va chạm từ alpha của ảnh E72; hai client dùng chung mask 24.750 byte. E6 giữ RGB chi tiết từ nguồn E6 và dùng alpha phóng chính xác từ bản E72. Độ cứng được phóng theo cùng tỷ lệ.
- Vị trí bệ Bulan, vị trí xuất hiện cố định của boss/nhân vật được đổi theo tỷ lệ. Nhân vật vẫn lấy độ cao đứng từ mặt đất thực tế. Không đổi kích thước sprite.
- Camera dùng biên mới: ngang 0–280, dọc tối đa 90, đủ nhìn tới đáy map thật. Bản đồ nhỏ và khung vùng nhìn lấy kích thước từ `Battle.W/H`.
- Mười ảnh đất dạng lát 60 pixel được dựng trước và dùng lại; hố nổ chỉ dựng lại lát bẩn. Không thu phóng map mỗi khung hình, không có hàng texture tự nối dưới đáy.
- Giữ nguyên các hệ số phóng đạn, trọng lực, gió, sát thương, buff và thời gian lượt. Khoảng cách tới vật cản và diện tích di chuyển lớn hơn theo địa hình mới.

## Nguồn và xuất lại

`client/source-assets/maps/native` lưu nguồn gốc trước phóng, gồm land/bg của hai bộ cài và mask độ cứng gốc. Các nguồn này được dùng để tái tạo tài nguyên, tránh phóng chồng nhiều lần. Manifest ở `client/source-assets/maps/manifest.json` ghi tỷ lệ, kích thước và SHA256.

```powershell
python -B client/tools/map_scale_assets.py
python -B client/build.py --tools D:/gunny/GunnyNokia/tools
```

Build luôn ghi đè đúng hai cặp `Gunny-E6-Online-7922.jar/.jad` và `Gunny-E72-2009-Online-7922.jar/.jad`, cùng `Gunny-7922-SHA256.txt`. Thư mục tải chỉ có 5 file này. Không tạo hậu tố theo tính năng hoặc bản vá. Sau khi xác minh đủ hai bộ cài, build dọn các biến thể/version cũ thuộc cùng dòng bộ cài và SHA256. Nếu file đang bị giả lập khóa, build dừng và báo đóng file để chạy lại, không tạo thêm bản tên khác. Docker, trang tải và danh sách file được server phục vụ đều dùng tên chuẩn.

Các ảnh land, collision và hard của cả 12 map được kiểm tra trước khi thay bộ cài. Nguồn PNG gốc trong `source-assets/maps/native` là đầu vào cần thiết để tái tạo map, không phải bộ cài cũ; giữ nguyên để tránh phóng ảnh chồng nhiều lần.

## Cần cập nhật cả server và client

Kích thước map và dữ liệu va chạm đã đổi nên không thể dùng JAR cũ với server mới. Giữ tên phiên bản hiển thị 7.9.22, tăng epoch **46 → 47**, TCP magic `GNY6 → GNY7`. Server gửi thông báo cập nhật cho client HF46; client HF47 cũng từ chối server cũ khi kiểm tra trước đăng nhập. Không thêm trường vào snapshot.

Chưa triển khai lên máy chủ bên ngoài. Cần build/chạy server từ source HF47 này và cài JAR mới cùng nhau.

## Kiểm tra 28/11/2026

- `MapScaleCheck`: **138** kiểm tra; so toàn bộ mask của 12 map với server, kiểm tra hố nổ ở biên, vị trí chân nhân vật ở cả sáu map PvP và các nhân vật còn sống ở sáu ải và ba tầng bệ Bulan.
- `UiMapScaleCheck`: **995** kiểm tra cho mỗi cấu hình giả lập 320×240 với heap 32 MiB và 640×480 với heap 128 MiB. Kiểm tra kích thước map, pixel đúng tài nguyên, ảnh nhân vật giữ nguyên, camera, cache, hố nổ, reset online và giải phóng bộ nhớ. Ảnh ở `client/build/map-scale-review/`.
- `UiCombatTitlesCheck`: 1.630 kiểm tra mỗi cấu hình; `UiWeaponCombatCheck`: 3.934 mỗi cấu hình. Kiểm tra UI/hiệu ứng, gói dữ liệu thực và chống tải ảnh khi vẽ vẫn qua. Phần stress chín vũ khí được giải phóng trước khi khởi tạo thêm server desktop trong cùng heap kiểm thử.
- `HF43GateCheck`: **38**, gồm chặn HF46 sai hình học; `FightTitlesCheck`: **12.977**; `ProjectileSpinHF46Check`: **469.130**; `WeaponCombatCheck`: **457**; `FinalSnapshotHF46Check`: **22**; `BalancePvpCheck`: **46.008**; `HF42FinishCheck`: **3.572**. Fixture ép đạn trúng trong HF42 dùng chiều cao thật của mục tiêu thay cho tọa độ y=181 của map cũ.
- `TribalBotWireCheck` (150), `TribalTcpCheck` (144), `ChunkPrefetchCheck`, `ShotBatchHF10Check` qua; gồm trận TCP thật, nối lại, phó bản và kết thúc phát bắn đầy đủ.
- CLDC/MIDP compile/preverify, CRC JAR, dung lượng JAD, SHA256 và sự đồng nhất ảnh/mask client–server được kiểm tra. Chưa đo FPS trực tiếp trên điện thoại thật.
- Bộ kiểm tra chung có lỗi phó bản cũ `TribalDamageHF4Check: Stage-specific projectile damage: 6`, đã được ghi nhận trong `WEAPON-COMBAT-E72.md` trước thay đổi này.
