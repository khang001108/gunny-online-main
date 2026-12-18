7.9.23 - PATCH NUT TUI DO CHU NAM NGANG
Cài sau patch Gunny-7.9.23-patch-Bag-3Tab-Pet-Rieng.zip.

1. Sao lưu client/src/BagScreen.java trong dự án hiện tại.
2. Chép thư mục client từ ZIP vào thư mục gốc dự án; chấp nhận ghi đè BagScreen.java.
3. Đóng giả lập, build lại bằng client/Build.bat như trước.
4. Test Túi đồ và Pet bằng cảm ứng và D-pad.

Thay đổi:
* Ba mục giữ nguyên tên đầy đủ, nằm ngang phía trên kho bên phải.
  Thứ tự cũ vẫn là Trang bị / Đạo cụ / Thời trang.
* Dùng bộ vẽ nút có sẵn NativeUi.button và font hiện tại của dự án. Bỏ dùng
  bag3-tab-* (icon cắt từ ảnh chụp), không chép/ghép thêm bất kỳ PNG nào.
  Đây không phải bản sao bitmap tab của bản game thương mại. Trong bản export
  client được cung cấp không có đủ ba tab ngang dạng ảnh đã xác nhận.
* Không giảm kích thước 25 ô chứa đồ. Tên món/filter chuyển lên thanh đầu
  bên phải; thông tin VIP vẫn có ở bảng chỉ số phía trái.
* Up từ hàng đầu kho tới tab gần nhất; Left/Right di chuyển giữa các tab;
  Down quay về hàng đầu kho; OK chọn tab như cũ. P/L/# và cảm ứng giữ nguyên.
* Pet vẫn là mục riêng, kho bên phải dùng chung ba tab, không đổi PetScreen.
* Không chỉnh dữ liệu vật phẩm, logic Pet, nhẫn, animation, server hay SQL.
  Các ảnh bag3-tab-* cũ có thể để nguyên; patch không còn gọi tải chúng.

Kiểm thử:
- Biên dịch mã client 177 lớp nguồn dự án với adapter Java của Symbian
  (không thực hiện chuyển đổi/build bộ cài native và JAR).
- 840 kiểm tra Java về hitbox, không giao ô trang bị/kho, điều hướng tab
  và vị trí trên 320x240 và 320x180 đều qua.
- Đo font của assets1 và assets2: 36/30/45 px, vừa giới hạn 46 px mỗi tab.
- Chưa chạy giả lập hoặc Nokia thật. Cần test hiển thị skin nút, màu sắc
  và điều hướng thực tế sau khi build.
