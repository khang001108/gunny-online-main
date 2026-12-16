# Gunny 7.9.23 HF81 — âm thanh vũ khí (Java)

Giải nén ZIP ở thư mục gốc repo, ghi đè `client/`, rồi build lại JAR/JAD bằng quy trình hiện có. Hỗ trợ asset `assets1` (E72) và `assets2` (E6, 640x360). Không đổi giao thức, server, SQL, dữ liệu người chơi hay version. Bản patch gồm cả hai bản sửa âm thanh UI/di chuyển và bảng thông tin bạn bè trước đó.

Nguồn mapping: `GameAdmin/Backup/XMLReader/XMLImport/BallList.xml` tại https://github.com/phucdz2kk4/Gunny/blob/main/GameAdmin/Backup/XMLReader/XMLImport/BallList.xml — đối chiếu với `client/config/Weapon-E72-Native.json` trong repo. Tài nguyên: `am-thanh-src(1).zip`, WAV gốc giải mã từ audio.swf.

- 19 vũ khí đang dùng, 76 ánh xạ (ném/bắn thường, nổ thường, ném/bắn BPOW, nổ BPOW); 44 mã âm thanh khác nhau. ID 6 (Cung đã loại) dùng fallback.
- `WeaponSound.java` giữ bảng mapping, ID event riêng để không xung đột hiệu ứng giao diện cũ.
- `PhoneCanvas.java` chọn âm thanh theo đạn mới nhất (`weapon`, `powered`) và vụ nổ mới nhất; mỗi đợt đạn phát một tiếng ném, không loop lại theo frame. Các vụ nổ cùng update được gộp để hạn chế decoder; giữ rung. Thay tiếng thả lực chung bằng tiếng ném riêng khi đạn rời nhân vật; giữ âm thanh giữ lực.
- Đạn đạo cụ đặc biệt (đóng băng, thiên sứ, nguyên tử) sử dụng mapping ở phần bổ sung bên dưới; máy bay giấy dùng Sound023 lúc phóng và Sound096 lúc hạ cánh. Giao thức online không thay đổi: dựa trên snapshot hiện có, không bảo đảm phân biệt đầy đủ mọi đạo cụ khi snapshot không có cờ tương ứng.
- WAV PCM mono 16 kHz/16 bit và MP3 MPEG-1 mono 32 kHz/32 kbps dự phòng. Tối đa một SFX player, ưu tiên ném/nổ; không cố phát nhiều tiếng chồng nhau. Nhạc có thể tạm dừng trên máy không hỗ trợ mixing. Khoảng 2.18 MB tài nguyên chưa nén mỗi cấu hình (JAR nén sẽ nhỏ hơn).
- Chỉ Java ME, chưa cập nhật bản Symbian SISX.

Kiểm tra đã chạy: `javac src/WeaponSound.java tests/WeaponSoundCheck.java` (output ngoài repo) và chạy `WeaponSoundCheck`: PASS 76 ánh xạ + fallback; FFmpeg giải mã 88 tài nguyên WAV/MP3 thành công; hai bộ asset giống nhau theo byte. Chưa build toàn bộ JAR/CLDC/preverify hoặc thử trên Nokia/KEmulator vì môi trường thiếu bộ công cụ Java ME của repo.

## Bổ sung máy bay giấy
- `Game.Logic/Phy/Object/Player.cs` (`UseFlySkill`, `SetBall(3)`) và `BallList.xml` ID 3 xác nhận `ShootSound=023`, `BombSound=096`. Nguồn: https://github.com/phucdz2kk4/Gunny/blob/main/Game.Logic/Phy/Object/Player.cs
- Thay 021/023 cũ bằng 023/096, dùng cùng hàng đợi ưu tiên chiến đấu, chỉ phát khi phóng và khi hạ cánh thành công (`landingTicks`). Không dùng tiếng nổ giả nếu thiếu codec cho 096. Không đổi 021 của vũ khí khác.
- Bổ sung WAV PCM mono 16 kHz và MP3 mono 16 kHz 32 kbps dự phòng của Sound096 cho assets1 và assets2. Chưa build JAR hoặc thử máy thật.

## Bổ sung đạo cụ
- BallList.xml ID 1 (FREEZE_BOMB trong Source Flash/src/game/view/Bomb.as): 023/093; ID 4 (ABombSpell.cs SetBall(4)): 069/088. Tài nguyên thiên sứ trong client/source-assets/battle-props/angels.json dùng chung bullet64/blastOutMovie64, nên áp dụng ID 64: 023/093 cho thánh, sát, khiết và hồi sinh. Đây là ánh xạ theo art dùng chung của bản port, không khẳng định bốn đạo cụ có âm thanh riêng trên Flash.
- Source Flash/src/game/objects/GameLiving.as doUseItemAnimation và GamePlayer.as dùng 039 khi kích hoạt đạo cụ. Giữ cue 039 cho tàng hình, hồi máu, đảo gió, xuyên giáp, khiên phòng hộ, Aegis và các đạo cụ khác; chỉ phát sau khi lịch sử dùng đạo cụ tăng. Không thay đổi luật game.
- Aegis chưa xác minh được âm thanh riêng trong Flash; dùng 093 làm âm thanh thay thế khi nhận thấy số lần đỡ đạn giảm và aegisTicks > 0 cùng với hitSerial mới. Không phát thêm tiếng nổ cùng lúc; ưu tiên âm nguyên tử nếu trùng. Holy hồi máu ở lượt kế dùng 093 (lựa chọn của bản port). Nếu online bỏ qua snapshot trung gian, có thể bỏ lỡ cue; không đổi server.
- Bổ sung Sound093 WAV PCM mono 16 kHz và MP3 16 kHz 32 kbps vào assets1/assets2; kèm Sound039 từ repo hiện tại. Giữ âm vũ khí, máy bay, giao diện và di chuyển của patch trước. Chỉ Java ME.
- Kiểm tra bảng mapping bằng javac/WeaponSoundCheck và giải mã tài nguyên mới bằng FFmpeg; chưa build JAR đầy đủ hoặc thử máy thật.
