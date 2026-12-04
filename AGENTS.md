# SQL của repo

- Chỉ có một file SQL: `supabase/GUNNY-ALL.sql`, dùng cho cài mới và cập nhật.
- Khi cần thay đổi database, sửa/ghi đè trực tiếp file đó. Không tạo migration, UPDATE-CURRENT, SQL theo phiên bản hoặc bản sao .sql trong build/test/backup của repo.
- Giữ khả năng chạy lại, transaction nguyên khối và dữ liệu người chơi đã có. Không reset ví, sở hữu, nhiệm vụ, rèn, túi hoặc mật khẩu.
- Mỗi hàm hiện hành chỉ có một định nghĩa trong file. Giữ kiểm tra thân hàm cuối transaction.
- Kiểm tra với `backend/tests/SingleSqlCheck.mjs` và `CatalogSqlCheck.mjs`; các bài kiểm tra phải nạp file SQL duy nhất, không phụ thuộc bản SQL lịch sử.

# Bộ cài và Git

- Build luôn ghi đè public/downloads/e6.zip, e72.zip, 640x360.zip và tạo JAR/JAD để chạy tại máy. Dùng client/package_downloads.py, không tạo tên bản cài mới theo patch.
- Chỉ commit ZIP chuẩn + SHA256SUMS.txt; ZIP dùng Git LFS. Không commit JAR/JAD, kể cả trong thư mục khác.
- Giữ .gitignore, .gitattributes và hook kiểm tra bằng deploy/check_repository.py. Không vô hiệu hóa hook/LFS để push file lớn.
- Docker materialize JAR/JAD từ ZIP bằng deploy/PrepareDownloads.java. Web cung cấp ZIP, giữ route JAD/JAR cũ cho tương thích OTA.
- Không xóa nguồn ảnh hay công cụ còn dùng; review/cache build là dữ liệu sinh lại được. Không tạo bản sao SQL trong build.
