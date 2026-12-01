# Gunny Java 7.9.22

Repo hiện tại chứa backend, client Java ME và bộ cài E72/E6 cùng phiên bản.

| Thư mục / file | Mục đích |
|---|---|
| `backend/src`, `backend/assets` | Server và bản đồ va chạm |
| `client/src` | Source client; các lớp luật chiến đấu dùng chung với backend |
| `client/assets1`, `client/assets2` | Tài nguyên bổ sung đang dùng cho E72 / E6 |
| `client/source-assets`, `client/tools`, `client/wing-config` | Nguồn ảnh, công cụ tái tạo và cấu hình cánh |
| `public/downloads` | e6.zip / e72.zip / asha.zip bằng Git LFS; JAR/JAD chỉ giữ tại máy |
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

Bộ cài: build bằng `client/Build.bat` hoặc lệnh Python ở trên sẽ tự tạo `e6.zip`, `e72.zip`, `asha.zip` cùng JAR/JAD trong `public/downloads`. Nếu đã build JAR thủ công, chạy `client/Package.bat` hoặc `python client/build.py --package-only` để đóng gói lại.

Git chỉ nhận ZIP đã nén qua Git LFS; JAR/JAD và các bản cài phụ bị ignore và hook chặn. Máy clone mới chạy `git lfs pull` rồi `python deploy/setup_git.py` một lần; build cũng tự cấu hình hook tại repo. Tài nguyên nguồn đang dùng vẫn giữ để tái tạo game. Các thư mục review/cache cũ trong client/build đã dọn, kiểm tra sẽ tự tạo lại khi cần.
