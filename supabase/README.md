# SQL duy nhất

Dùng **GUNNY-ALL.sql** cho cả project Supabase mới và đã có dữ liệu. Mở SQL Editor của đúng project, dán toàn bộ nội dung file rồi Run một lần. Có thể chạy lại khi cần.

Sau này chỉ sửa/ghi đè chính file này và chạy lại toàn bộ. Không cần chọn phiên bản, chạy thêm UPDATE hay chạy chuỗi migration. File dùng một transaction; lỗi sẽ hoàn tác toàn bộ lần chạy đó. Mỗi hàm hiện hành chỉ có một định nghĩa để sửa, cuối file kiểm tra lại thân hàm sau khi schema đầy đủ.

Giữ tài khoản, mật khẩu, ví, sở hữu, nhiệm vụ, cường hóa, vị trí túi và thiết lập/lịch quản trị đã có. DB cũ được bổ sung cột và nối đuôi mảng, không đặt lại dữ liệu người chơi. Cấu hình tự động dọn tài khoản vẫn giữ cơ chế hiện tại; bước này không chạy dọn tài khoản ngay.

Kiểm tra cục bộ bằng PostgreSQL/PGlite: đặt PGLITE_MODULE tới gói @electric-sql/pglite rồi chạy `node backend/tests/SingleSqlCheck.mjs`, `node backend/tests/CatalogSqlCheck.mjs`, `node backend/tests/QuestSqlCheck.mjs`, `node backend/tests/WeaponAchievementSqlCheck.mjs`. Hai kiểm tra support/unique names cũng dùng cùng file này.

Đã thay các kiểm tra nâng cấp theo từng migration cũ bằng kiểm tra file hiện hành, nâng schema cũ, giữ dữ liệu, chạy lặp và rollback. Thư mục templates và ghi chú người dùng không phải SQL được giữ nguyên. Chưa chạy file lên Supabase thật từ tác vụ gộp này.
