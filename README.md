# Gunny Java 7.9.23

Repo hiện tại chứa backend, client Java ME và bộ cài E72/E6 cùng phiên bản.

Build chung Java + Symbian native E6/E72: bấm `client/Build.bat`. Nguồn native nằm trong `client/symbian/offline`, bộ cài được gom tại `client/build/releases`. Xem [hướng dẫn build và khôi phục công cụ trên máy khác](client/BUILD.md).

Sửa khởi động E72 thiếu RAM: hoãn nạp HUD/đạn/vệt đạn tới Loading, nạp ảnh màn hình khi cần, giải phóng cache trận khi rời trận và báo đúng lỗi RAM. `ColdStartMemoryCheck` vượt qua mở game → intro → tạo nhân vật → đại sảnh → đăng nhập và 20 lần resume ở heap giả lập 8 MiB; chưa xác nhận trên Nokia thật của người báo. Giữ nguyên tài nguyên đồ họa, dữ liệu người chơi và giao thức HF81; không cần SQL. Chi tiết: [bộ nhớ khởi động](docs/STARTUP-MEMORY-E72.md).

7.9.23 / HF81: máy bay, đạn băng, Nguyên tử và bốn Thiên sứ dùng cùng bảng lực, trọng lực theo vũ khí và hệ số gió với đạn vũ khí. Đạo cụ ném dùng riêng một lượt, khóa ghép buff hai chiều và đổi vũ khí. Sửa mở luyện tập tự do từ NPC khi đang tải nhiệm vụ; hộp thưởng có bốn icon gốc riêng trong túi và bảng nhiệm vụ. Cần nâng cấp cả backend và client (wire epoch 81); không đổi SQL. Chi tiết: [HF81](docs/HF81-throws-practice.md).

Intro logo và hiệu ứng mờ dần gốc sau bước chọn âm thanh vẫn được giữ.

Nhận thưởng Online: client phân biệt phiếu mới được server áp dụng với phiếu đã nhận, tránh báo nhận quà mới khi gửi lại yêu cầu. Điểm danh đồng thời cũng chỉ xác nhận một lần nhận. Kiểm tra E6 → E72 với dữ liệu máy mới giữ nguyên nhiệm vụ đã nhận, ví và túi quà; chưa tái hiện việc cộng quà hai lần trong báo cáo người chơi. Cập nhật cả backend và client; không cần chạy lại SQL cho bản sửa này.

7.9.23 / HF80: gán phím bằng popup vàng trên Canvas, có popup nhận phím mới và nút Mặc định. Mã phím đã lưu vẫn dùng lại. Trang `/download/` hiển thị dung lượng ZIP/JAR lấy trực tiếp từ file, yêu cầu nền tảng, gợi ý máy và bốn ảnh trong game. Các gợi ý RAM/thiết bị không phải benchmark trên máy thật.

Bản 640×360 vẫn build cục bộ theo quy tắc bộ cài, nhưng trang web ngừng phát hành và trả HTTP 410 cho ZIP/JAR/JAD của bản này, kể cả đường dẫn lồng. E72/E6 vẫn tải ZIP và giữ tương thích link OTA cũ. Nâng cấp client và backend cùng phiên bản; bản này không thay đổi SQL.

| Thư mục / file | Mục đích |
|---|---|
| `backend/src`, `backend/assets` | Server và bản đồ va chạm |
| `client/src` | Source client; các lớp luật chiến đấu dùng chung với backend |
| `client/symbian` | E6/E72 native Online + Offline riêng: C/C++, E6 Qt4/GLES2, E72 Qt4.6.3/CPU; xem `client/symbian/offline/README.md`, chưa đo FPS máy thật |
| `client/assets1`, `client/assets2` | Tài nguyên bổ sung đang dùng cho E72 / E6 |
| `client/source-assets`, `client/tools`, `client/wing-config` | Nguồn ảnh, công cụ tái tạo và cấu hình cánh |
| `public/downloads` | e6.zip / e72.zip bằng Git LFS; JAR/JAD chỉ giữ tại máy |
| `public/admin`, `public/account` | Web quản trị và tài khoản |
| `supabase` | Một file SQL duy nhất: GUNNY-ALL.sql |
| `deploy`, `Dockerfile` | Cấu hình và công cụ triển khai |
| `backend/tests`, `client/tests` | Kiểm tra server, giao thức và MIDP |
| `Gunny-Wing-Studio-V3.1.html` | Công cụ chỉnh cánh độc lập, chứa tài nguyên gốc nhúng sẵn |

Build client từ thư mục gốc:

```powershell
python client/build.py --tools D:/gunny/GunnyNokia/tools
```

Giữ các JAR hiện tại vì script dùng chúng làm nguồn tài nguyên nền khi build lại. Thư mục `client/build` và `backend/build` được tạo lại khi build/test; không cần lưu trong repo.

Hướng dẫn: [cài đặt](docs/CAI-DAT.md), [client và build](client/README.md), [quản trị](docs/QUAN-TRI.md), [đạn/nổ thường và Bpow](docs/WEAPON-COMBAT-E72.md), [dọn repo](docs/CLEANUP-REPO.md).

SQL duy nhất: [supabase/GUNNY-ALL.sql](supabase/GUNNY-ALL.sql). Chạy toàn bộ trong Supabase SQL Editor, dùng cho cả project mới và project đã có dữ liệu. Sau này sửa/ghi đè ngay file này rồi chạy lại. Xem [hướng dẫn](supabase/README.md).

Bộ cài: build bằng `client/Build.bat` hoặc lệnh Python ở trên sẽ tự tạo `e6.zip`, `e72.zip` cùng JAR/JAD trong `public/downloads`. Nếu đã build JAR thủ công, chạy `client/Package.bat` hoặc `python client/build.py --package-only` để đóng gói lại.

Git chỉ nhận ZIP đã nén qua Git LFS; JAR/JAD và các bản cài phụ bị ignore và hook chặn. Máy clone mới chạy `git lfs pull` rồi `python deploy/setup_git.py` một lần; build cũng tự cấu hình hook tại repo. Tài nguyên nguồn đang dùng vẫn giữ để tái tạo game. Các thư mục review/cache cũ trong client/build đã dọn, kiểm tra sẽ tự tạo lại khi cần.
