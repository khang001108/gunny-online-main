# Build và tải bộ cài

- `client/Build.bat` hoặc `python client/build.py --tools D:/gunny/GunnyNokia/tools`: build rồi tự ghi đè `public/downloads/e6.zip`, `e72.zip`, `asha.zip`.
- Đã build JAR bằng cách khác: chạy `client/Package.bat` hoặc `python client/build.py --package-only`.
- ZIP chuẩn chứa đúng JAR, JAD, checksum và hướng dẫn. File JAR/JAD rời vẫn giữ tại máy để mở bằng giả lập/cài game; Git bỏ qua chúng.
- Máy clone mới chạy `git lfs pull`, rồi `python deploy/setup_git.py`. Build cũng tự bật hook cho repo. Không dùng `--no-verify` hay `git add -f` để đưa file rời lên.

ZIP E6 vẫn lớn hơn100MiB sau nén, vì ảnh/nhạc trong JAR vốn đã nén. Ba ZIP được quản lý bằng Git LFS: Git lưu pointer nhỏ, file ZIP thật nằm trong kho LFS. Giữ nguyên chất lượng ảnh/âm thanh đang dùng, không hạ độ phân giải để ép nhỏ file.

Web `/download/` chỉ cung cấp các nút tải ZIP. Docker kiểm tra SHA256 rồi khôi phục JAR/JAD từ ZIP trong image để route cài trực tiếp/JAD cũ và kiểm tra triển khai tiếp tục hoạt động. Nếu checkout chỉ có pointer LFS, công cụ Docker tải nội dung LFS của repo công khai và kiểm tra đúng oid/size; repo riêng phải `git lfs pull` trước build.

Ignore + pre-commit + pre-push chặn JAR/JAD rời và blob Git quá100MiB. Pre-push cũng kiểm tra commit chưa đẩy, không chỉ cây hiện tại. Workflow GitHub kiểm tra lại chính sách ở mỗi push/PR. Hook pre-push gọi Git LFS để tải ZIP lên kho LFS trước khi cập nhật nhánh.

Đã gộp lại2commit local bị GitHub từ chối thành1commit mới; giữ nội dung đã sửa và không viết lại lịch sử đã lên origin/main. Push bình thường, không cần force. Không tự push/deploy từ tác vụ này.

Review/cache cũ trong `client/build` đã dọn. Nguồn đang dùng, công cụ cánh, bộ cài rời tại máy và file SQL duy nhất được giữ. Thay đổi này không sửa sát thương/vật lý/dữ liệu tài khoản.
