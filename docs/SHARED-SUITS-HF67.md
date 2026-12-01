# HF67 — Bộ mới dùng chung nam/nữ

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Chỉ áp dụng 6 bộ mới ID10–15: Thợ săn, Thuyền trưởng Jack, Bumble Bee, Siêu nhân điện quang, Naruto, Shin_Cậu Bé Bút Chì. Hai giới xem/mua/mặc cùng bộ, giá300 mỗi bộ, sở hữu dùng chung nên không mua lại khi đổi giới tính. Các bộ ID0–9 giữ sở hữu và toàn bộ hình riêng theo giới tính; không mở chéo 10 bộ cũ.

Giữ bit sở hữu `male_suits` đã lưu để không mất đồ, đổi tên field sẽ không cần thiết. Không thêm word RMS, cột SQL, ô túi hoặc PNG trùng. Ảnh nữ ID10–15 được phân giải sang ảnh gốc nam ở lúc nạp (look/stand/cutin/item); mọi bộ cũ và các loại áo, tóc, mắt, mặt, nón, kính vẫn dùng ảnh theo giới tính. Giữ giá300 và công/thủ/may5/5/5; không cường hóa. Sáu chỉ mục dự phòng được dùng chung, không thêm hay dời chỉ mục cũ.

Túi, shop, chọn nhân vật, đổi giới tính, hồ sơ, avatar, POW và trận online/offline dùng cùng sở hữu. Server vẫn xác nhận giới tính đang chọn và sở hữu; giao dịch kèm đồ nữ chuyển đúng RPC nữ. Mua một giỏ thiếu tiền không cấp/trừ một phần.

Đã qua637 kiểm tra backend,63 PostgreSQL (nâng HF66, migration lặp, UPDATE replay khi nữ đang mặc ID15, quyền RPC, giao dịch nữ, bộ cũ phân biệt giới),151 UI cho mỗi E72/E6/Asha,4026 combat cho mỗi320×240/640×480, HUD cả2 cỡ. Hồi quy bộ nam cũ1310 backend +51 UI, mặt nữ1219, mắt nữ2063, tóc nữ1949. Schema mới GUNNY-ALL và UPDATE-CURRENT replay đều đạt.

Ảnh shop [nữ](../client/build/shared-suits-review/e6/female-new-suits-shop-2.png), [nam](../client/build/shared-suits-review/e6/male-new-suits-shop-2.png). Chi tiết hash/check tại [verification.json](../client/build/shared-suits-review/verification.json). Tất cả tài nguyên nguồn và tài nguyên trong3 JAR giữ nguyên, không thêm bản sao. Đã ghi đè 3 JAR/JAD chuẩn và cập nhật2 manifest SHA256; downloads đúng8 file như trước.

Client/server dùng HF67, wire0x474e5967 (packet layout không đổi, yêu cầu đồng bộ khả năng mặc bộ). Online cần deploy backend HF67 cùng [migration](../supabase/GUNNY-ALL.sql), hoặc GUNNY-ALL.sql đã tích hợp. Chưa deploy hoặc chạy SQL trên production.
