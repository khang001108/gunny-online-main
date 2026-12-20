# Trang sức

85 mẫu gốc trong SRC: 35 nhẫn, 23 vòng tay, 27 dây chuyền. 252 icon gốc và bảng số liệu cấp có sẵn được giữ trong client/source-assets/jewelry. Các bản Java và SISX dùng chung cơ chế.

- Shop > Trang bị > T.sức: mua nhiều bản độc lập, hai ô nhẫn, hai ô vòng và một ô dây chuyền; mở túi riêng từ ô trang sức hoặc phím J.
- Đá cường hóa dùng như vũ khí đến +15 theo yêu cầu. Mốc có trong SRC dùng đúng số liệu; mốc ngoài SRC tiếp tục hệ số 1.1 từ mốc gốc cuối cùng. Đây là quy tắc Java, không phải khẳng định PC có +15 cho mọi trang sức.
- Giá 100–8000 tiền là bảng giá riêng của bản Java, không phải bảng giá cash của PC. Chưa áp dụng hiệu ứng bộ trang sức sự kiện hoặc dung luyện trang sức lấy EXP.
- Nhanh nhẹn cộng thể lực theo Agility/30; dây chuyền tăng HP theo Property1 phần trăm như mã nguồn PC. Dữ liệu rèn/cấp của từng bản sao độc lập.
- Online dùng RPC khóa hàng và biên nhận chống mua/rèn trùng khi mất kết nối. Offline dùng journal lưu chung ví/vật liệu/trang sức. Không thay snapshot của client cũ.

Kiểm tra: JewelryCheck 8680; JewelrySqlCheck 100; JewelryTcpCheck 107; UiJewelryCheck 95 trên từng màn hình 320×240, 640×480, 640×360; SingleSqlCheck 45; CatalogSqlCheck 1727. SQL duy nhất là supabase/GUNNY-ALL.sql, chưa đưa lên máy chủ thật.

Nguồn đối chiếu: https://gunnypc.vnggames.com/gioi-thieu-2020/gioi-thieu-28/trang-suc.html và TemplateAlllist.xml trong SRC. PNG gốc có URL/SHA256 trong assets.json.
