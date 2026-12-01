# HF66 — Mặt nữ

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

22 mẫu đã đối chiếu SRC, xem [bảng 45 mẫu](FEMALE-FACE-AUDIT.md). Giá đúng ảnh, tổng 560 tiền nếu mua cả 22. Chỉ trang trí 0/0/0, không cường hóa. Ô Mặt mới trong shop/túi dùng cùng Mắt, hỗ trợ nhân vật trong trận, avatar, POW, offline và online.

Dữ liệu append-only: `female_face` một word riêng; `look[5]` và bit128 có sẵn. Không đổi ID, sở hữu, hình, cường hóa hay giá của các danh mục cũ. Túi 450→475 ô: thêm 25 ô nữ ở đuôi, không dời vị trí cũ. Female capacity225 đủ207 đồ; nam vẫn225. Forge403 ô không đổi. RMS đọc HF65 và các bản cũ, thêm marker FF66; gói equipment thêm word nữ sau mắt nữ. Đồng bộ client/server wireEpoch66 để tránh đọc lệch.

Đã ghi đè 3 JAR/JAD chuẩn trong public/downloads, giữ đúng8 tệp kèm2 bảng SHA256. Kiểm tra 3769 tệp tài nguyên/admin cũ không đổi; mọi resource cũ trong cả3 JAR giữ nguyên CRC/kích thước, mỗi JAR chỉ thêm88 PNG mặt nữ. Không đổi Battle, ItemRules, ForgeRules, BalanceSettings, ArmyFont; PhoneCanvas chỉ mở điều kiện layer Mặt cho nữ.

Kiểm tra đạt: 1219 backend mới, 172 PostgreSQL nâng HF65/chạy lại HF66; schema mới từ GUNNY-ALL và replay UPDATE-CURRENT;154 UI cho mỗi E72/E6/Asha;4004 combat cho mỗi320×240/640×480; HUD và hồi quy mắt/tóc nữ, mặt/bộ nam. Chi tiết tại [verification.json](../client/build/female-face-review/verification.json).

Ba kiểm tra cũ Expansion780Check, Equipment718ServerCheck, Shop716ServerCheck còn thất bại ở kỳ vọng chỉ số/độ dài packet cũ. Đã dựng snapshot HF65 trước thay đổi và xác nhận cùng lỗi; giữ cơ chế hiện tại theo yêu cầu, không sửa stats để chạy theo test cũ.

SQL hiện tại: chạy toàn bộ `supabase/GUNNY-ALL.sql` cho cả DB mới và DB hiện có; sau này sửa/ghi đè ngay file đó rồi chạy lại. Không cần file UPDATE hay chuỗi migration riêng.
