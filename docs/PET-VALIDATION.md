# Kết quả kiểm tra Pet — 18/12/2026

## Đã qua

- ECJ/CLDC + ProGuard: biên dịch, preverify 243 class dùng chung.
- PetSystemCheck: 897 kiểm tra dữ liệu cũ, giá/tiêu hao, cấp trang bị, kỹ năng chủ động, MP/hồi chiêu, snapshot, retry.
- PetTcpCheck: 29 kiểm tra TCP thật, đăng nhập lại, không nhập dữ liệu Offline, gửi lại sau khi dùng món cuối, tương thích kind 1/kind 3, lệnh kỹ năng trong phòng và chống trừ MP hai lần.
- PetSqlCheck: 15 kiểm tra transaction, CAS, receipt, quyền service role và chạy lại schema giữ dữ liệu.
- SingleSqlCheck: 45 kiểm tra; CatalogSqlCheck: 1.727 kiểm tra.
- UiPetSystemCheck: 23 kiểm tra × 3 màn hình (320×240, 640×480, 640×360); chạy trên class trong JAR đã đóng gói, không dùng class nguồn che lên. Đã kiểm tra tải trước, điểm ảnh hiển thị và kết thúc cả ba FX. Ảnh xem ở `client/build/pet-review/`.
- BattlePropsCheck: 6.162; ThrownProps81Check: 483.456; SelectedPcMapsCheck: 59.904 spawn; SequenceHF5Check, ServerCheck và Tcp768Check đều qua.
- Build và đối chiếu receipt/asset cho JAR E6/E72/640×360, SISX E6/E72 đều qua. Repository guard ZIP/LFS qua.

## Bộ test cũ chưa xanh

`verify.ps1` dừng ở BattleAchievementsCheck. Các lỗi bên dưới được chạy lại trên một bản trích nguyên `HEAD` trong thư mục build riêng và xuất hiện y hệt; không sửa test để che lỗi:

| Test | Lỗi ở cả HEAD và bản đang sửa |
| --- | --- |
| BattleAchievementsCheck | QuestBook.read: Sai ô nhiệm vụ |
| MixedMapsBotsCheck | All six equipped item effects exercised, got 15935 |
| MapScaleCheck | Gravity and base damage unchanged |
| FightTitlesCheck | Every room snapshot ends with extension |
| TribalHF3Check | Revived troops move, then warrior takes turn |
| Sulan7912Check | Player starts after the stomp and its damage |
| Gameplay771Check | Level 1 grows attack, defense and luck equally |
| Loading796Check | Full cheat stats enter battle |
| CardsPresence790Check | Pending reward survives silent disconnect… |

Không suy ra toàn bộ gameplay đã được kiểm thử hoàn toàn từ các bài Pet qua.

## Giới hạn

Chưa chạy bộ Pet mới trên E6/E72 thật. Build SISX không xác nhận được FPS/RAM/bàn phím và không giải quyết mặc nhiên lỗi treo E6 từng báo. Các dạng tiến hóa, FX riêng từng skill, 5 sao và các phần PC mới còn thiếu nguồn/cơ chế như ghi trong PET-SYSTEM.md. Server/SQL chưa được triển khai lên máy chủ thật.
