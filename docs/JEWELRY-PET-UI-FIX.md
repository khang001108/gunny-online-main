# Trang sức và ô kỹ năng pet

- Trang sức chưa đeo được đưa vào tab Trang bị của túi chính, từng bản sao có cấp cường hóa riêng. Không sửa dữ liệu sở hữu hay đặt lại tài khoản.
- Mua trang sức dùng cùng hộp nhập số lượng của đạo cụ, kiểm tra tiền và ô trống trước xác nhận; xác nhận bị bỏ nếu đổi tài khoản, chế độ hoặc phòng.
- Thông tin ở shop và túi dùng nền tooltip nguồn, có chỉ số gốc/cộng thêm và cấp yêu cầu.
- Ô kỹ năng học dùng bagpc-cell nguồn. Icon được căn giữa, vừa ô; icon kỹ năng trang bị có alpha tròn, giữ viền vòng nguồn.
- Java và SISX lấy chung mã nguồn UI.

Kiểm tra: UiJewelryCheck 102 mục trên 320×240, 640×480 và 640×360, gồm luồng nhập số lượng → xác nhận → túi chính → mặc → mở lại RMS. FullPetUiCheck 8129 mục gồm mặt nạ tròn, 27 pet, icon kỹ năng, atlas và 89 vật phẩm pet. Backend JewelryCheck 8680, JewelryTcpCheck 107 đều qua.

Không coi kiểm tra giả lập là đo FPS trên điện thoại thật.

Build cuối: `python client/build_all.py --target all` PASS. Ba JAR và hai SISX có sources_match/collected_match đúng trong `client/build/releases/release-parity.json`; bộ cài ở cùng thư mục. Log: `client/build/pet-jewelry-final.log`. Chưa push hoặc triển khai server.
