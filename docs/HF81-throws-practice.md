# 7.9.23 HF81 — lực ném, luyện tập và icon hộp

Máy bay, đạn băng, Nguyên tử và bốn Thiên sứ dùng cùng bảng tốc độ theo lực, trọng lực theo vũ khí đang cầm và gia tốc gió như đạn vũ khí. Giữ điểm xuất phát ở tay của các vật ném, giới hạn góc riêng, công dụng, số lượng, sát thương và hiệu ứng. NPC phó bản giữ đường đạn riêng. Xuyên giáp giữ đạn vũ khí; Dẫn đường giữ lực phóng vũ khí và tiếp tục điều chỉnh hướng gần mục tiêu.

Ở góc 45°, lực 50, không gió, từ lúc phóng đến khi trở lại cùng độ cao: lựu đạn, máy bay, đạn băng, Nguyên tử và các Thiên sứ đều đi 400 pixel logic. Gió, địa hình, chênh cao, điểm phóng và va chạm vẫn quyết định điểm đáp thật.

## Dùng riêng đạo cụ ném

- Đã chọn một món ném thì chặn tất cả buff, đạo cụ khác và đổi vũ khí trong lượt đó, gồm BPOW và hồi máu riêng.
- Đã dùng buff/đạo cụ trong lượt thì không chọn máy bay, đạn băng, Nguyên tử hoặc Thiên sứ nữa.
- Phím bắn vẫn giữ/thả lực để ném vật đã chọn; chỉ có một viên, không đổi ngược về bắn thường. Lượt sau dùng vũ khí bình thường.
- Cùng kiểm tra trong luật server, Offline, dự đoán client và trạng thái nút xám. Không trừ thể lực/nộ/vật phẩm cho thao tác bị từ chối.

## Luyện tập và UI hộp

Menu NPC trước đây bỏ qua mọi thao tác khi `loading` nhiệm vụ còn bật, và `PracticeLab.open` từ chối yêu cầu mạng chạy nền. Chỉ giữ khóa tải ở bảng nhiệm vụ cần dữ liệu; cho mở cấu hình phòng local từ NPC mà không sửa yêu cầu mạng đang chờ. Giữ chặn khi thật sự đang ở phòng/trận, hoặc chờ bắt đầu phòng Offline. Luyện tập tiếp tục không ghi thưởng hay tiêu hao kho thật.

Nguồn icon là các PNG gốc `Resource/image/unfrightprop/.../icon.png`:

| Hộp | Mẫu gốc |
|---|---|
| Đạo cụ | `package11` — rương xanh |
| Đá | `package4` — rương bạc |
| Tài lộc | `package7` — rương đỏ/vàng |
| Thời trang | `fantasypackage` — rương xanh/vàng |

Ảnh gốc và SHA256 ở `client/source-assets/gift-boxes/manifest.json`. Chạy `python client/tools/gift_box_icons.py` để xuất icon 22×22 E72 và 44×44 E6; chỉ thu nhỏ và căn giữa ảnh, không vẽ lại. Túi hiển thị các icon riêng thay vì chữ DC/Đá/Xu/TT trên cùng một ảnh. Hộp thưởng nhiệm vụ được đưa vào ô thưởng và phân trang, kể cả nhiệm vụ có phần thưởng vũ khí.

## Kiểm tra và phát hành

- `ThrownProps81Check`: so toàn bộ quỹ đạo/gió trên 19 vũ khí, 7 loại vật ném, 5 mức lực, 3 mức gió; kiểm tra khóa hai chiều, đổi vũ khí, đúng một viên và khôi phục ở lượt sau. Chạy cùng test trên Battle server và client.
- `BattlePropsWireCheck`: TCP thật và lệnh server từ chối ghép hồi máu/BPOW/đổi vũ khí với đạn băng, không đổi máy bay sang buff/đạn băng.
- `UiPropsPractice81Check`: phím và chạm vào NPC khi còn tải nhiệm vụ, chọn map/vào trận local với tài khoản Online, nút buff xám, icon hộp và phân trang thưởng trên E72/E6. Bộ cài HF80 cũ tái hiện thất bại ở bước mở NPC; bản sửa vượt qua.
- `AngelRulesCheck`, `CountedPropsCheck`, `BattlePropsCheck` kiểm tra tác dụng, trừ kho và tuần tự buff. Sửa kỳ vọng test cũ của Thánh: hồi ngay rồi còn **một** lượt hồi tiếp; không đổi cơ chế hồi máu.

Thay đổi dự đoán đường bay nên wire epoch tăng từ 80 lên 81; client HF80 nhận thông báo cập nhật dễ đọc. Ghi đè ZIP/JAR/JAD chuẩn và cập nhật backend cùng lúc. Không cần đổi/chạy SQL. Bản 640×360 vẫn chỉ build tại máy, giữ route tải công khai bị tắt.
