# Qt cho Nokia E72 thật

SISX E72 đã kèm bộ cài Qt 4.6.3, PIPS, Open C và C++ của Nokia; máy đã có thành phần tương thích sẽ giữ nguyên. Không dùng Qt Anna của E6 và không chép bộ DLL dành cho EKA2L1 vào điện thoại.

Chứng thư Nokia trong bộ Qt gốc có thời hạn 2010–2020; PIPS/Open C/C++ có thời hạn 2009–2019. Đây là thời hạn kiểm tra trực tiếp từ bộ cài gốc. Không thể gia hạn chữ ký Nokia bằng khóa của game. Nếu máy báo **chứng chỉ hết hạn**, cài Qt riêng theo thứ tự:

1. Hủy cài Gunny đang dở. Giải nén `e72-native.zip`, lấy `runtime/qt_installer.sis`.
2. Tạm đặt ngày điện thoại thành **01/07/2015** rồi cài `qt_installer.sis`. Bộ gốc này có đầy đủ các thành phần đi kèm.
3. Đặt lại đúng ngày giờ hiện tại.
4. Cài `GunnyE72.sisx` rồi mở game. Bộ cài sẽ bỏ qua các thành phần Qt đã có.

Cần trả ngày giờ hiện tại trước bước cài Gunny: chứng thư thử nghiệm của game có thời hạn riêng. Nếu chỉ thấy cảnh báo thiếu Qt, đừng bỏ qua để chạy game khi Qt chưa được cài.

Cách xử lý chứng thư hết hạn của runtime Symbian cũng được mô tả trong [thảo luận Qt](https://forum.qt.io/topic/2726/solved-expired-certificate-error-pops-up-when-installing-sis-in-n8/13). Máy EKA2L1 dùng hướng dẫn `Install-EKA2L1.ps1` riêng.
