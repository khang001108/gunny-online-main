# Trang sức và ô kỹ năng pet

- Trang sức chưa đeo được đưa vào tab Trang bị của túi chính, từng bản sao có cấp cường hóa riêng. Không sửa dữ liệu sở hữu hay đặt lại tài khoản.
- Mua trang sức dùng cùng hộp nhập số lượng của đạo cụ, kiểm tra tiền và ô trống trước xác nhận; xác nhận bị bỏ nếu đổi tài khoản, chế độ hoặc phòng.
- Thông tin ở shop và túi dùng nền tooltip nguồn, có chỉ số gốc/cộng thêm và cấp yêu cầu.
- Ô kỹ năng học dùng bagpc-cell nguồn. Icon được căn giữa, vừa ô; icon kỹ năng trang bị có alpha tròn, giữ viền vòng nguồn.
- Java và SISX lấy chung mã nguồn UI.

Kiểm tra: UiJewelryCheck 102 mục trên 320×240, 640×480 và 640×360, gồm luồng nhập số lượng → xác nhận → túi chính → mặc → mở lại RMS. FullPetUiCheck 8129 mục gồm mặt nạ tròn, 27 pet, icon kỹ năng, atlas và 89 vật phẩm pet. Backend JewelryCheck 8680, JewelryTcpCheck 107 đều qua.

Không coi kiểm tra giả lập là đo FPS trên điện thoại thật.

## Chỉnh sửa thao tác tiếp theo (chỉ mã nguồn)

- Túi chính: bấm trang sức lần đầu xem tooltip, lần hai mặc trực tiếp; bấm trang sức đang mặc lần hai để tháo. Animation chuyển icon giữa ô túi và ô trang bị; Online chờ trạng thái xác nhận.
- Linh Lộ Đơn: lần hai mở nhập số lượng và hiển thị tiến độ. Mỗi viên +10 điểm; đủ 20.000 điểm lên 4 sao, tối đa 1.000 viên/lần. Công thức hiện tại chỉ nâng pet dưới 4 sao lên 4 sao.
- Vui vẻ từ 80% giữ nguyên chỉ số bẩm sinh; từ 50% đến dưới 80% giảm 20% chỉ số bẩm sinh; dưới 50% pet không tham chiến. Thức ăn phục hồi độ vui vẻ.
- UiJewelryCheck: 107 kiểm tra trên ba độ phân giải; PetStarUiCheck: 8 kiểm tra số lượng, tiến độ, giới hạn sao và vui vẻ. Không build bộ cài cho lần sửa này.

Build cuối: `python client/build_all.py --target all` PASS. Ba JAR và hai SISX có sources_match/collected_match đúng trong `client/build/releases/release-parity.json`; bộ cài ở cùng thư mục. Log: `client/build/pet-jewelry-final.log`. Chưa push hoặc triển khai server.


## Túi Pet và thao tác trực tiếp

- Bỏ bảng kỹ năng riêng và nút Cho ăn/Mặc-bỏ ở giữa bảng. Dùng vật phẩm trực tiếp trong lưới; shop vẫn hiện catalog đầy đủ, túi chỉ hiện số lượng đang sở hữu lớn hơn 0.
- Mở bảng chọn pet; OK vào túi phải. Trái ở đầu hàng chuyển sang trang bị pet; xuống qua ba ô tới Nhận/Chọn/Thu, xuống tiếp tới kỹ năng. Phải từ cuối hàng kỹ năng sang vòng kỹ năng trang bị; OK gỡ, phím mềm trái xem tooltip.
- Trang bị pet: lần đầu tooltip, lần hai mặc/tháo, chuyển icon 320ms. Online chỉ chạy khi nhận trạng thái xác nhận; đổi pet/tài khoản hoặc giao dịch bị từ chối hủy animation chờ.
- Kỹ năng học: lần đầu tooltip, lần hai gắn vào ô trống (hoặc ô đang chọn khi đầy); gắn lại kỹ năng đã có để gỡ. Không mở bảng cũ.
- Tim được căn theo tọa độ bitmap nền thường/wide, thay tọa độ quy đổi cũ.
- Hai Hỏa Khuyển pet053–058 có nhãn attack fallback thành stand trong dữ liệu xuất. Chọn action beatA thật của nguồn khi attack trỏ stand; đồng bộ duration client/backend và preload. Không thêm animation tự vẽ hoặc đổi sát thương.
- Kiểm tra: PetInventoryUiCheck 38 mục ở ba kích thước, PetStarUiCheck 8, FullPetBattleCheck 216 và PetTurnSequenceCheck ở cả client/backend; PetBattleHudCheck 1612 ở E6. Chỉ kiểm tra mã nguồn, chưa build JAR/SISX hoặc triển khai server.


## Cỡ số, khung tròn và pet mới nhận

- Số HP/Công/Thủ/Nhanh/May dùng font PC thường như nhãn, căn phải, bỏ teamText thu nhỏ trên E72.
- Tách vòng kỹ năng gốc từ bitmap 457 của petsbag.swf; giữ tỷ lệ cả cụm, không kéo riêng chiều cao. Tọa độ vẽ, chọn và tooltip dùng chung wheelPanel/wheel. Ba ô trang bị có chiều rộng bằng chiều cao.
- Nguồn ảnh được giữ trong source-assets/pets/layout kèm SHA-256 SWF. Chạy `python client/tools/pet_layout_assets.py` để tạo lại panel trống và cụm vòng từ ảnh gốc; assets1/assets2 đã được cập nhật.
- Theo yêu cầu thiết kế mobile, mọi pet nhận mới bắt đầu Lv1, 1 sao, EXP sao bằng 0. Các record V2/V3 đã lưu vẫn giữ nguyên sao; V1 chưa có sao giữ rarity lịch sử khi đọc. Không hạ cấp pet cũ.
- Chỉ số và tăng trưởng dùng bảng PetFullGrowth gốc; bốn pet cổ có đầy đủ bảng 1 sao. Một số pet hiếm trong catalog chỉ có template 4/5 sao: các hàng thấp dùng template thấp nhất có thật như công cụ nhập hiện hành, không bịa chỉ số PC còn thiếu.
- Mốc tăng sao từ reference/loadpetstarexp.xml: 1→2 cần 480 EXP, 2→3 cần 2.000, 3→4 cần 20.000; 10 EXP/viên. Mỗi giao dịch dừng tại mốc kế tiếp, chỉ trừ đúng vật phẩm cần. Chưa thêm công thức 4→5 khi nguồn hiện tại chưa có.
- Tham khảo: https://gunnypc.vnggames.com/huong-dan/thu-cuoi/tang-sao-tien-hoa.html (sao tăng thuộc tính và tăng trưởng, Linh Lộ Đơn 10 EXP); https://gunnypc.vnggames.com/tin-tuc/cong-dong/bi-kip-chon-pet-3-sao-tot-cho-tan-binh-ga.html (chỉ số gốc và tăng trưởng theo cấp).
- Kiểm tra: PetInventoryUiCheck 46 mục ở ba kích thước, PetBirthCheck 168, PetStarUiCheck 8, FullPetStateCheck 5845, PetSystemCheck 1266; FullPetBattleCheck 216 và PetTurnSequenceCheck ở client/backend. Chưa build bộ cài hay triển khai backend. Không thay đổi cấu trúc blob SQL.


## Cân lại hai bảng Pet

- Bảng trái rộng thêm 16 pixel logic; cụm vòng trở về mốc mặc định y(333), giữ tỷ lệ tròn và giới hạn trong khung ở profile wide.
- Bảng túi phải hẹp về bên phải: mép phải vẫn x=310, mép trái x=184; lưới 5×5 bước ngang 24, nền và header co theo đúng chiều rộng. Icon giữ tỷ lệ, không kéo hình vật phẩm.
- Hai bảng cùng nội dung nâng 4 pixel logic; bảng trái kết thúc trước viền trắng dưới. Tọa độ tooltip, trang, bấm ô và chuyển icon dùng cùng vị trí mới.
- PetInventoryUiCheck 46 mục qua ở ba kích thước, UiJewelryCheck 107 qua để kiểm tra túi thường. Không build bộ cài.
