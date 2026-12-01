# Giao diện nhiệm vụ theo ảnh tham chiếu

> SQL hiện tại chỉ dùng [supabase/GUNNY-ALL.sql](../supabase/GUNNY-ALL.sql), cho cả cài mới và cập nhật. Không chạy chuỗi migration cũ. Kiểm tra hiện tại: SingleSqlCheck và CatalogSqlCheck. Các ghi chú phiên bản bên dưới được giữ để tra cứu.

Thay đổi nằm ở phần hiển thị `QuestScreen`, các ảnh `quest-ui-*` và công cụ đóng gói riêng `client/tools/quest_ui_assets.py`. Giữ luồng mở bảng trực tiếp bằng Q, mở NPC bằng N, các icon phần thưởng và phân trang phần thưởng bằng phím 9 từ bản repo hiện tại. Không đổi điều kiện, tiến độ, gói tin, phần thưởng hoặc SQL nhiệm vụ.

- Icon ngoài sảnh lấy đúng hình cuộn giấy nơ xanh từ ảnh 1 người chơi gửi. Quầng sáng vàng và điểm sáng dùng 4 khung nạp một lần, nhịp khoảng 1,12 giây, chỉ chạy khi có nhiệm vụ hoàn thành. Nội dung NPC chưa đọc không làm icon nhấp nháy.
- Khung, nền danh mục, dòng nhiệm vụ, ô thưởng, dấu OK xanh và nút nhận thưởng lấy từ `quest.swf`. Nút có bản đỏ cho nhiệm vụ đủ điều kiện nhận và bản xám cho nhiệm vụ chưa xong/đã nhận/đang tải hoặc đã đạt giới hạn tuần hoàn.
- Nhãn Mới lấy từ ảnh 2 được cung cấp. Mới hiển thị khi nhiệm vụ chưa có tiến độ; đang thực hiện không có nhãn Mới. Nhiệm vụ hoàn thành hoặc đã nhận giữ dấu OK xanh, trạng thái đã nhận hiển thị trong phần tiến độ.
- Danh mục bên trái tự mở nhóm đang chọn, có 3 dòng nhiệm vụ nhìn thấy; lên/xuống cuộn để dòng chọn luôn nằm trong khung. Các phím 1–5, đọc chi tiết bằng * và phân trang được giữ lại. Bảng chỉ mở nhiệm vụ theo chế độ đang chơi; # giải thích cách đổi chế độ bằng O ở sảnh.
- Avatar dùng ba NPC gốc đã chọn. Offline do Huấn luyện viên; Online điểm danh/rèn/sưu tập/cấp do Sứ giả; chiến đấu và viễn chinh do Chỉ huy. Nút NPC mở đúng người phụ trách nhiệm vụ đang chọn.

Các atlas và khung được đóng gói sẵn theo hai cỡ E72/E6, giải phóng khi vào trận. Hiệu ứng icon không gọi mô phỏng chiến đấu hoặc tải lại ảnh trong từng khung.

`UiQuestStyleCheck` kiểm tra các trạng thái Mới/đang làm/hoàn thành/đã nhận, nút bị khóa không phát thưởng, avatar, danh mục, cuộn danh sách, phân trang thưởng và nhấp nháy. Ảnh kiểm tra nằm trong `client/build/quest-ui-review`.

## Quà theo cấp và nhiệm vụ Online riêng

Nút chuyển chế độ ở sảnh dùng đúng ảnh `asset.toolbar.turntoBtnAsset` từ `toolbar.swf`, kèm `(O) Offline` hoặc `(O) Online`, không có nền nút. Giữ nguyên cách vào thẳng Offline, đăng nhập khi nhấn O và tự đăng nhập đã chọn của người chơi.

`client/tools/quest_reward_assets.py` đóng gói ảnh gốc từ `Resource/image/unfrightprop`: EXP 1–5, RedPackage và redpackage1–5, haidao, package1–14, rollout. Client dùng một atlas nhỏ nạp trước và giải phóng khi vào trận; admin dùng ảnh PNG gốc. Không tạo ảnh thay thế bằng AI.

| Cấp nhân vật | EXP / lì xì | Khoảng xu | Đá trong hòm mặc định |
| --- | --- | --- | --- |
| 1–14 | Lv1 | 2.000–4.000 | Lv1: 20–50 |
| 15–29 | Lv2 | 3.000–5.500 | Lv2: 12–30 |
| 30–44 | Lv3 | 4.000–7.000 | Lv3: 6–15 |
| 45–59 | Lv4 | 5.500–8.500 | Lv4: 3–8 |
| 60–70 | Lv5 | 7.000–10.000 | Lv5: 1–4 |

EXP theo nhóm Cố định/Ngày/Tuần/Tuần hoàn/Thành tựu là 100/200/600/300/1.000 nhân cấp quà 1–5. Hằng tuần có thêm 20–50 tiền mua sắm nhân cấp quà. Hòm, lọ EXP và lì xì nhận thành vật phẩm trong Túi. Chỉ khi mở mới nhận xu/EXP/tiền/đá bên trong; không mất phí mở. Ảnh và khoảng thưởng chốt lúc nhiệm vụ mở, không đổi khi tăng cấp hoặc sửa cấu hình giữa kỳ. Giao dịch nhận lặp trả đúng kết quả cũ, không gieo lại quà. Ví/túi đầy thì từ chối toàn bộ, giữ nhiệm vụ để nhận lại.

Admin → Nhiệm vụ chiến binh → **Tạo nhiệm vụ Online** thêm tối đa 32 nhiệm vụ riêng ngoài 45 mẫu ban đầu. Chọn điều kiện do server ghi nhận, nhóm, cấp mở/tối đa, bật/tắt; chọn thưởng tự động theo cấp hoặc nhập từng khoảng thưởng và chọn ảnh bằng bộ chọn hòm/quà. Chỉ Online có các nhiệm vụ riêng. Không tái sử dụng mã nhiệm vụ cũ; tắt nhiệm vụ thay vì xóa để giữ biên nhận. Tên/mô tả nhập vào chỉ hiển thị bằng văn bản, không thực thi HTML.

Dữ liệu nhiệm vụ v3 đọc được sổ v1/v2, giữ ví, tiến độ, cốt truyện và trạng thái đã nhận. Client mới dùng `quests3`/`questclaim3`/`queststory3` và `questparcels`/`questparcelopen` khi server quảng bá `questParcels:1`. Client vẫn đọc giao thức v1/v2; nhận quà cần server mới để tránh tự mở quà theo cơ chế cũ. Server mới giữ trả lời v1 cho client cũ và không gửi mã nhiệm vụ riêng mà client cũ chưa biết.

Cần chạy lại `supabase/GUNNY-ALL.sql` hoặc `supabase/GUNNY-ALL.sql` rồi cập nhật server. Đã cập nhật cả `GUNNY-ALL.sql`; không tạo một file SQL phiên bản trùng. Chưa chạy trên Supabase thật trong phiên này. `QuestGiftsCheck`, `QuestSystemCheck`, `QuestSqlCheck` và `UiQuestStyleCheck` kiểm tra khoảng quà, chuyển sổ cũ, tách chế độ, tạo nhiệm vụ, nhận đồng thời và dữ liệu truyền cho hai cỡ máy.

## Hướng dẫn có mũi tên và quà trong Túi

Chào mừng kết thúc mới tới đoạn Sảnh chiến đấu, trước các hướng dẫn khác. Mọi đoạn hướng dẫn có mũi tên xanh 19 khung từ SRC, nhắm vào Sảnh/Túi/Shop/Rèn/NPC/Viễn chinh tương ứng. Hộp thoại đổi lên trên nếu mục tiêu nằm dưới màn hình. OK hoàn tất trang và mở nơi được chỉ; lời đã đọc vẫn được lưu, không phát lại vô hạn. Chế độ test NPC vẫn có mũi tên và không ghi tiến độ.

Quà nhiệm vụ được xếp chồng theo ảnh và nội dung đã chốt, giữ nguyên qua ngày mới và khởi động lại; tồn kho tối đa 96 loại chồng, mỗi loại 999.999. Túi phân trang đầy đủ, không bị giới hạn 90 vị trí cũ che mất quà. Quà có một hộp thì Mở/Hủy; nhiều hộp thì Mở 1/Mở nhiều/Hủy. Mở nhiều có nhập số nguyên, 50% (làm tròn xuống, tối thiểu một) hoặc 100%. Hòm cấp tuần tự vẫn mở từng cấp; túi quà phó bản và thẻ VIP cũ dạng chồng cũng dùng cách chọn số lượng mới. Kết quả nhiều loại có phân trang bằng 9.

Server mở quà trong cùng giao dịch với việc trừ tồn kho, chống nhận lặp theo phiếu; ví/túi đầy thì không mất quà và có thể nhận lại sau khi giải phóng chỗ. Tổng thưởng nhiều hộp không cần lặp từng hộp trên E72. Quà Offline chỉ nằm trong RMS của máy; sau khi mở, xu/EXP/tiền/đá/thẻ vào đúng nhân vật và túi Offline hiện tại. Phiếu lưu tiếp nối có dấu đã áp dụng trên từng ví RMS để khôi phục sau gián đoạn, không cộng hai lần. Nạp lại phiếu trước khi các bộ nạp thông thường ghi vào ví.

Quà đã nhận ở v1/v2 vẫn giữ kết quả cũ, không tạo thêm quà từ giao dịch đã được trả thưởng. Cần chạy lại SQL nhiệm vụ hiện tại rồi cập nhật server và JAR để Online có vật phẩm chưa mở và mở nhiều; không cần reset tài khoản, nhiệm vụ hoặc cốt truyện.

Kiểm tra thêm: `QuestParcelCheck` (tổng mở nhiều, xếp chồng, đồng thời, ví đầy, phiếu mở cũ, quà phó bản), `QuestSqlCheck` (PostgreSQL thật trong PGlite), `UiQuestParcelCheck` trên 320×240 / 640×480 (Túi, nhập số lượng, 50%/100%, EXP Offline, khôi phục gián đoạn, truyền dữ liệu Online, các trang thưởng và mũi tên). Ảnh kiểm tra ở `client/build/quest-bag-review`.
