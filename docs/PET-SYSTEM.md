# Pet cổ điển trên mobile

Nguồn dùng chung cho Java ME và Java AOT của SISX. Bản triển khai hiện hỗ trợ Gà Con, Kiến Xanh Nhỏ, Đấu Sĩ, Mầm Xanh; chưa phải toàn bộ pet của Gunny PC hiện hành.

## Sử dụng

- Nút Pet ở sảnh/phòng dùng bàn chân vàng nguyên bản bitmap 63 của toolbar PC; viền sáng dùng cùng cách xử lý như các icon thanh công cụ hiện có, bỏ phần tự tạo viền bằng code.
- Nhân vật Lv25 nhận pet đầu tiên 3 sao miễn phí; nhận thêm mỗi dòng giá 500 tiền mua sắm. Chỉ một pet xuất trận.
- Bên trái có pet, độ vui vẻ, EXP, thuộc tính, ba ô trang bị và bốn ô kỹ năng; bên phải có 5×5 ô vật phẩm. Chọn bằng phím hướng/chạm, OK/chạm lần nữa để thao tác. Có xác nhận trước khi tiêu hao.
- **0** đổi số lượng 1/10/100. **# / P** chuyển Túi Pet ↔ Shop. **B** trở về.
- Trong trận nhấn **K** hoặc chạm icon Pet cạnh số MP để chọn kỹ năng. Bị động cần gắn vào ô; chủ động dùng MP và hồi chiêu theo lượt người sở hữu. Đạn pet dùng riêng, không ghép x3, BPOW, bay hoặc đạo cụ ném khác.
- Pet không vượt cấp chủ; giới hạn Lv50 theo SRC này. Vui vẻ dưới 80% giảm 20% thuộc tính, dưới 50% không xuất trận. Mỗi trận giảm 40 điểm vui vẻ; server thử lưu lại không trừ lặp.

## Vật phẩm và nguồn ảnh

`client/tools/pet_assets.py` nhập 22 vật phẩm từ `TemplateAlllist.xml` và PNG gốc: ba thức ăn, Linh Lộ Đơn, sáu vũ khí, sáu nón, sáu áo. Original và SHA-256 ở `client/source-assets/pets/`. ID, thuộc tính, điều kiện cấp trang bị, EXP là dữ liệu SRC.

| Vật phẩm | EXP / vui vẻ | Giá mobile (tiền mua sắm) |
| --- | --- | --- |
| Thức Ăn (Sơ) | 5.000 / 500 | 50 |
| Thức Ăn (Trung) | 10.000 / 1.000 | 100 |
| Thức Ăn (Cao) | 20.000 / 1.500 | 180 |
| Linh Lộ Đơn | 10 EXP sao | 150 |
| Trang bị Pet | Cấp 15/25/35 theo SRC | 200–500 |

Giá bán/phí nhận thêm là thiết kế mobile, không phải giá đã xác nhận của PC. Trưởng thành lấy trung điểm khoảng roll `PetMgr.CreatePet`, tính theo `UsersPetInfo.BuildProp`, không quay lại chỉ số khi đăng nhập. Nhanh nhẹn có trong bảng; engine hiện chưa có quy tắc tốc độ lượt dựa trên nhanh nhẹn.

Danh mục có 73 ID/biến thể cấp, điều kiện mở, thay thế cấp thấp, MP và hồi chiêu. Luật chiến đấu mobile được chuyển từ mô tả XML, chưa xác nhận khớp 1:1 toàn bộ engine PC. Bộ chiến đấu có các nhóm đạn pet, hồi máu, giáp, bất động, phản đòn, miễn thương, hỗ trợ đội và bị động. Những bị động đòi **tay phụ Thiên sứ Ban phúc** không kích hoạt từ đạo cụ Thánh/Khiết/Sát vì đây là hai loại khác nhau.

Animation đứng/đi/đánh lấy từ timeline SWF. Tải trước atlas khi vào trận với ngân sách khoảng 1,6 MB E72 / 6,4 MB E6; nếu vượt ngân sách/thiếu RAM thì dùng cache từng trang và giữ hình gốc.

## Phần chưa đầy đủ

- XML có 199 template trỏ 65 SWF; bộ được cung cấp chỉ có `pet001`, `pet007`, `pet013`, `pet019`, `pet031`. Bốn dòng đang dùng hình dạng đầu; thiếu nhiều SWF tiến hóa. Không đổi tên sang dạng lớn rồi dùng lại hình nhỏ.
- `loadpetstarexp.xml` có công thức 3 → 4 sao (20.000 EXP), chưa có 4 → 5, nên giới hạn nâng 4 sao.
- Chưa nối đầy đủ FX riêng từng kỹ năng, tiến hóa thuộc tính cao cấp, ô kỹ năng trả phí thứ năm và các dòng pet mới. Kỹ năng thiếu icon riêng hiển thị ID, không gán icon tự vẽ.
- Chưa xác nhận ổn định trên E6/E72 thật. Test giả lập/biên dịch SISX không xác nhận được FPS, RAM hay bàn phím máy thật. Lỗi treo E6 từng báo trước đó chưa được coi là đã sửa bởi thay đổi Pet này.

## Lưu và cập nhật

Offline nâng record `gunny-pet-offline-v1` từ v1 lên v2, giữ sở hữu/EXP/vui vẻ/kỹ năng cũ. Journal `gunny-pet-journal2` khôi phục cả Pet và ví trước khi đọc hồ sơ nếu tắt game giữa giao dịch.

Online bổ sung `pet_state`, `pet_revision`, receipt trong SQL duy nhất `supabase/GUNNY-ALL.sql`. Chỉ service role được commit. Client gửi ý định thao tác, không gửi GP/chỉ số/sở hữu. Có khóa hàng, so sánh revision/ví/EXP và khóa giao dịch chống trừ hai lần. Offline không nhập vào Online.

Cần cập nhật SQL và server trước khi dùng Pet Online. Chưa tự triển khai máy chủ từ tác vụ này. TCP API kind 3 thương lượng mở rộng Pet; kind 1 giữ định dạng cũ. Phòng và ghép trận kiểm tra cùng giao thức.

## Kiểm tra và đối chiếu

- `PetSystemCheck`: dữ liệu cũ, vật phẩm, cấp, kỹ năng, MP/CD, snapshot và retry.
- `PetTcpCheck`: TCP thật, đăng nhập lại, client cũ, gửi lại sau khi đã dùng món cuối.
- `PetSqlCheck.mjs`: quyền, receipt, xung đột revision/ví, chạy lại SQL giữ dữ liệu.
- `UiPetSystemCheck`: MIDlet thật/RMS, phím/chạm, ảnh UI E72/E6 và tách tài khoản.
- [VNG – Bốn dòng pet, Lv25, vui vẻ và kỹ năng](https://gunnypc.vnggames.com/thuvien/cap-3/thu-cung.html).
- [VNG – Tăng sao và tiến hóa](https://gunnypc.vnggames.com/huong-dan/thu-cuoi/tang-sao-tien-hoa.html).
- [VNG – Ba loại trang bị Pet](https://gunny.360game.vn/su-kien-2020/gunny-ii-dai-chien-guild/tinh-nang-khac-1650.html).
- Cơ chế SRC: `PetMgr.cs`, `UsersPetInfo.cs`, `FeedPet.cs`, `AddPetEquip.cs`; XML ở `pet-reference/`. Skin: `petsbag.swf`, `bagandinfo.swf`, `core.swf`.

## Hiệu ứng trong trận và triển khai Online

Ba SWF gốc trong `pet-reference/raw-swf` có tổng cộng 87 khung hình. Đối chiếu theo `starter-skill-effect-map.csv`.

| SWF | Mã kỹ năng | Khung hình | FPS |
|---|---|---:|---:|
| effect001 | 65–66 | 18 | 24 |
| effect018 | 86–87 | 54 | 25 |
| effect032 | 25–36, 40–43 | 15 | 25 |

Chạy `python client/tools/pet_fx.py đường_dẫn_ffdec.jar` để xuất lại hai cỡ atlas. Game nạp trước trong giới hạn bộ nhớ, dùng chung giữa các nhân vật, phát một lần tại người thi triển. Đạn riêng 10005–10009 và các dạng pet002/003, 008/009, 014/015, 020/021 vẫn thiếu tệp gốc.

1. Chạy toàn bộ `supabase/GUNNY-ALL.sql` trên đúng dự án Supabase. Chờ giao dịch thành công.
2. Build lại server từ cùng bản mã nguồn và cập nhật container. Công cụ `deploy/update-gunny.py` kiểm tra các cột Pet và bảng giao dịch, sau đó yêu cầu HTTP và TCP trả về `pets=1` trên image mới.
3. Dùng client mới đăng nhập, mua thức ăn, cho ăn và đăng nhập lại để đối chiếu số lượng. Kiểm tra thêm một phòng cùng phiên bản.
