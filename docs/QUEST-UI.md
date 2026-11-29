# Giao diện nhiệm vụ theo ảnh tham chiếu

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

EXP theo nhóm Cố định/Ngày/Tuần/Tuần hoàn/Thành tựu là 100/200/600/300/1.000 nhân cấp quà 1–5. Hằng tuần có thêm 20–50 tiền mua sắm nhân cấp quà. Hòm và lì xì mở ngay khi nhận nhiệm vụ: nhận trực tiếp vật phẩm/xu/EXP/tiền bên trong; không thêm một lượt mở hòm trả phí. Ảnh và khoảng thưởng chốt lúc nhiệm vụ mở, không đổi khi tăng cấp hoặc sửa cấu hình giữa kỳ. Giao dịch nhận lặp trả đúng kết quả cũ, không gieo lại quà. Ví/túi đầy thì từ chối toàn bộ, giữ nhiệm vụ để nhận lại.

Admin → Nhiệm vụ chiến binh → **Tạo nhiệm vụ Online** thêm tối đa 32 nhiệm vụ riêng ngoài 45 mẫu ban đầu. Chọn điều kiện do server ghi nhận, nhóm, cấp mở/tối đa, bật/tắt; chọn thưởng tự động theo cấp hoặc nhập từng khoảng thưởng và chọn ảnh bằng bộ chọn hòm/quà. Chỉ Online có các nhiệm vụ riêng. Không tái sử dụng mã nhiệm vụ cũ; tắt nhiệm vụ thay vì xóa để giữ biên nhận. Tên/mô tả nhập vào chỉ hiển thị bằng văn bản, không thực thi HTML.

Dữ liệu nhiệm vụ v2 đọc được sổ v1, giữ ví, tiến độ, cốt truyện và trạng thái đã nhận. Client mới dùng `quests2`/`questclaim2`/`queststory2` khi server quảng bá `questRewards:2`; vẫn đọc giao thức v1 khi server cũ chưa cập nhật. Server mới giữ trả lời v1 cho client cũ và không gửi mã nhiệm vụ riêng mà client cũ chưa biết.

Cần chạy lại `supabase/migrations/202611290001_quests.sql` hoặc `supabase/UPDATE-CURRENT.sql` rồi cập nhật server. Đã cập nhật cả `GUNNY-ALL.sql`; không tạo một file SQL phiên bản trùng. Chưa chạy trên Supabase thật trong phiên này. `QuestGiftsCheck`, `QuestSystemCheck`, `QuestSqlCheck` và `UiQuestStyleCheck` kiểm tra khoảng quà, chuyển sổ cũ, tách chế độ, tạo nhiệm vụ, nhận đồng thời và dữ liệu truyền cho hai cỡ máy.
