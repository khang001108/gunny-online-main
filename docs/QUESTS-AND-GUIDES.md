# Nhiệm vụ và NPC hướng dẫn

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Ba NPC dùng ảnh gốc người chơi chọn: D2 Sứ giả (`core.swf`, `asset.trainer.welcome.npc`), D1 Huấn luyện viên (`trainer.swf`, `asset.trainer.welcome.girl`) và D3 Chỉ huy (`core.swf`, `asset.trainer.question.npc`). Giữ nguyên chân dung tĩnh; lời thoại hiện dần. Mũi tên xanh B1 là `trainer.swf/asset.trainer.TrainerArrowAsset`, 19 khung, 25 FPS. Viền bảng lấy 9 mảnh `task.swf/asset.task.mainScale9CornerImage*`; cuộn giấy lấy `ddthallicon.swf/asset.hall.consortia.task.btn`. Không tạo ảnh NPC thay thế.

## Sử dụng

Ở sảnh nhấn **Q** hoặc chạm một trong ba NPC phía trên. Màn hình đăng nhập cũng có **Q: NPC / Luyện tập**, không cần đăng nhập để luyện với Bot. Trái/phải đổi NPC, lên/xuống chọn, OK mở, 0 trở về. Trong bảng nhiệm vụ, phím 1–5 đổi loại, # đổi Offline/Online, * đọc đầy đủ yêu cầu và thưởng. Chạm dòng để chọn; dòng đang chọn luôn cuộn vào vùng nhìn thấy. Mỗi gói tối đa 8 nhiệm vụ.

Huấn luyện viên có bài học, sân 1 Bot và thử thách 2 Bot. Phím 7 đổi vũ khí, 9 đổi một trong 6 bản đồ PVP; chạm các dòng tương ứng cũng được. Chạm số dư Offline hoặc nhấn * ở menu này để xem túi thưởng. Bài học chỉ chuyển bước khi người chơi thực sự di chuyển, đổi góc, phóng đạn và bắn trúng. Đạn Bot và lực đẩy từ vụ nổ không hoàn thành bài học thay người chơi. Hai trang giới thiệu đạo cụ/BPOW dùng * hoặc chạm khung hướng dẫn để tiếp tục. Mũi tên và khung NPC ẩn trong lượt Bot, khi đạn đang bay, BPOW và danh hiệu đang hiện. Nộ và điều kiện dùng BPOW vẫn giữ nguyên.

## Nhiệm vụ

`QuestData` có 45 mẫu cố định: 15 mẫu luyện tập, 18 mẫu chinh chiến, 6 chuỗi tuần hoàn và 6 thành tựu bổ sung. Những chuỗi chí mạng/hạ địch/BPOW/danh hiệu có mặt ở cả hai chế độ. EXP Offline quyết định cấp và sức mạnh nhân vật ở sân tập. Xu, EXP và vật phẩm luyện tập nằm trong RMS riêng `gunny-practice-quests`; không ghi vào ví, trang bị hoặc tiến độ tài khoản và không gửi lên server. Màn hình kết quả sân tập cũng không dùng cơ chế lật thẻ thưởng Online.

Mỗi nhóm chọn 5 nhiệm vụ ngày và 7 nhiệm vụ tuần không trùng mẫu trong cùng nhóm. Ngày đổi lúc 00:00 UTC+7, tuần đổi thứ Hai. Mục tiêu ngày/tuần tăng theo cấp khi mở kỳ; mục tiêu và thưởng đã mở được giữ nguyên trong kỳ. Sáu chuỗi có 5 cấp theo bảng người chơi cung cấp; nhận xong mới chuyển cấp, cấp 5 quay về 1, tiến độ dư không được dùng ở cấp kế tiếp. Mặc định tối đa 12 lượt nhận thưởng tuần hoàn/ngày cho toàn bộ chuỗi. Thành tựu đã hoàn thành không mất trạng thái khi chuỗi thắng bị đứt.

Online ghi nhận sát thương HP thực nhận, chí mạng, từng viên trúng, BPOW và danh hiệu từ `CombatTracker` trên server. Trận có dùng cheat không được tính nhiệm vụ chiến đấu. PVP đòi hỏi có đối thủ người thật; trận Bot vẫn tính các chỉ số chiến đấu chung. Hang Kiến hoàn thành khi thắng Nữ Vương; Bộ Lạc hoàn thành khi thắng Sulan, các ải Bulan có chỉ số riêng. Trận cùng bạn bè đối chiếu quan hệ bạn bè đã chấp nhận trong dữ liệu server. Kết quả rèn được đối chiếu biên nhận có lưu lần gieo, không suy đoán từ cấp rèn hiện tại.

Client Online chỉ gửi mã nhiệm vụ, phiếu nhận thưởng hoặc mã câu chuyện đã đọc; không được gửi số tiến độ hay số thưởng. Server dùng phiên đăng nhập, kết quả trận và biên nhận rèn để ghi nhận. Tiến độ được lưu theo phiên bản; cập nhật đồng thời phải đọc lại nếu có xung đột. Phiếu nhận có kỳ/ngày/vòng để chống nhận trùng và từ chối phiếu đã cũ. Phần thưởng và trạng thái đã nhận được ghi trong cùng một giao dịch SQL, bao gồm kiểm tra giới hạn ví/túi. Không thay đổi `Battle`, `CombatBalance`, đường đạn hay luật danh hiệu hiện có.

## Cốt truyện và Web Admin

Giữ nguyên 25 đoạn lời thoại cốt truyện và 6 câu ngẫu nhiên từ yêu cầu. Câu chuyện đầu, mở túi/cửa hàng/rèn, hoàn thành nhiệm vụ, thất bại phó bản, các Boss, Lv15/30/50/70, VIP, cánh, +10 và +15 chỉ tự hiện một lần khi đủ điều kiện; vẫn có thể đọc lại ở đúng NPC. Dấu ! vàng báo nội dung chưa đọc; ? xanh báo có nhiệm vụ chờ nhận. Tiến độ Online theo tài khoản, Offline theo máy.

Web Admin thêm mục **Nhiệm vụ chiến binh**: sửa tên, mô tả, yêu cầu, cấp mở, trạng thái mở, 5 nhóm thưởng, 6 chuỗi mục tiêu và giới hạn ngày. Cấu hình lưu Supabase, máy chủ đọc lại trong tối đa 30 giây; không cần đổi JAR để đổi yêu cầu/phần thưởng. Những nhiệm vụ đã mở giữ cấu hình đã chốt. Mẫu bị đóng không hiển thị/không được nhận mới. Lưu dùng phiên bản để tránh ghi đè thay đổi của quản trị viên khác. Có kiểm tra đủ ít nhất 7 mẫu lặp mở từ Lv1.

## Triển khai và kiểm tra

Chạy `supabase/GUNNY-ALL.sql` (đã chứa `GUNNY-ALL.sql`) hoặc riêng migration mới nếu cơ sở dữ liệu đã cập nhật đầy đủ trước đó, rồi cập nhật server và hai bộ cài chuẩn. Migration chỉ thêm bảng/hàm nhiệm vụ và quyền service_role, không reset tài khoản. Chưa chạy SQL trên Supabase từ phiên làm việc này. Không triển khai server mới trước khi cài migration.

Tài nguyên đã thu gọn theo hai cỡ E72/E6 ở `client/assets1` và `assets2`; atlas, chân dung và khung nạp trước sân tập. `client/tools/quest_assets.py --source <thư mục xuất gốc>` có thể đóng gói lại ảnh xuất từ JPEXS. Build kiểm tra đủ lớp và ảnh, kích thước atlas; ghi đè đúng hai tên JAR/JAD và một file SHA256, không tạo biến thể tên bộ cài.

Kiểm tra chính: `QuestSystemCheck` (reset ngày/tuần, chống nhận trùng đồng thời, ví đầy, nhận lại sau khi có chỗ, phiếu cũ, rèn, Bot, quyền HTTP quản trị và biểu mẫu 45 mẫu), `UiQuestCheck` ở heap 32 MB E72 / 128 MB E6 (đọc dữ liệu server, NPC, lời thoại RMS, bài học, 1v2, cách ly ví và trang bị). Kiểm tra danh hiệu, map và vũ khí hiện có chạy lại sau thay đổi. SQL nhiệm vụ đã qua 22 kiểm tra PostgreSQL cục bộ bằng PGlite, gồm tái hiện lỗi CASE cũ, thực thi migration, nhận thưởng nguyên tử, chống nhận trùng, ví/EXP đầy và quyền truy cập. Chưa chạy SQL trên Supabase thật. Xem `QUEST-UI.md` để biết quà theo cấp, tạo nhiệm vụ Online riêng và cơ chế v2 đọc sổ v1.
