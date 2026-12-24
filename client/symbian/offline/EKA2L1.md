# EKA2L1 — bản Symbian C/C++ không Qt, 13/12/2026

Dùng ARM EXE/SISX thật, không suy ra từ EXE desktop. Môi trường kiểm tra: EKA2L1 0.0.9 d45af36a0, E6 RM-609 Belle và E72 dùng ROM E5 RM-632 S60 FP2. Mọi thử nghiệm được chạy trong bản sao `D:/gunny/e6-native/work/eka-debug/emulator`; không sửa giả lập gốc hoặc save thật.

## Cài

Giải nén hai ZIP native vào cùng thư mục, đóng EKA2L1 rồi chạy:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Install-EKA2L1.ps1 -EmulatorRoot "D:\EKA2L1-Windows-x86_64" -Device both
```

Dùng `-Device e6` / `e72` để cài một bản; `-CheckOnly` để kiểm tra hash/ROM. Với manifest `qt_framework_required=false`, helper **không cài hay chép Qt**. Trên E72 ZIP có PIPS và Standard C++ gốc để cài riêng nếu thiếu. SISX chứa launcher và game, không tự cài các gói runtime. Không cần `eka-qt463-fp2.zip` hoặc Qt trên điện thoại.

SISX giữ nguyên UID, thư mục PAK/profile và tên EXE. Cài cùng ổ để giữ save. E6 còn chữ Offline trong tên SISX do tương thích; cả hai có Online.

## Các kiểm tra

- 31 màn: intro, sảnh, túi, shop, ba mục rèn, nhiệm vụ, thành tích, phòng, luyện tập, đạn Minotaure thường/POW, BPOW đang zoom, bot, phó bản và lưu.
- RMS/clip/8 transform/ảnh mutable, Java GC root khi worker ngủ và tái sử dụng 16 task, phép trộn alpha trên CPU/GPU.
- Cache hiệu ứng bị loại khỏi RAM vẫn cho pixel giống trước, không giải mã PNG lại. Tài nguyên của trận cũ không được giải mã khi chuẩn bị trận mới.
- E6: 13 pha zoom/shade khớp phép tính Java gốc, không cấp hai mảng Java RGB toàn màn hình khi BPOW.
- `--audit`: tải và chạy tiếp 39 map PvP, sáu ải phó bản, qua nhiều lần chuyển cảnh với cache có giới hạn.
- Online cục bộ: đăng nhập, nhiệm vụ, tài khoản trống, mua/mặc/tháo vũ khí, tạo/vào phòng, sẵn sàng, bắn được server xác nhận, rời trận/đăng xuất và giữ nhân vật Offline.
- Mọi PNG được so với decoder cũ: E6 3.060 ảnh/222.152.251 pixel; E72 3.133 ảnh/50.738.633 pixel; 30.000 phép trộn ARGB mỗi bản. Backend sản phẩm không liên kết decoder Qt.
- Gate đóng gói kiểm tra bảng import ARM không chứa Qt/Phonon, E72 không chứa GLES; constructor FP2 đúng `usrt2_2`/target1-abs. Registration trỏ đúng resource icon, không mặc định nhầm RSS_SIGNATURE.

`check_pure_arm.py` chờ cả 31 ảnh, kết quả lưu và `shutdown.result=0`, rồi kiểm tra không có access violation. Java đã lưu và destroyApp trước khi thoát qua API kernel (E6 User::Exit; E72 RProcess::Kill); không gọi dọn pthread/stdio của PIPS. Các lỗi thoát Qt cũ thuộc backend tham chiếu trước chuyển đổi, không dùng làm kết quả của backend mới.

## Giới hạn giả lập

EKA chưa hỗ trợ glCopyTexSubImage2D, bulk upload trong loading cũng từng làm emulator lỗi. Riêng renderer có tên EKA2L1 dùng raw-frame cache đã chuẩn bị và một lần readback/upload cho snapshot BPOW. Máy E6 thật vẫn làm nóng texture/copy GPU. Không đổi ảnh, độ phân giải, alpha hoặc số frame.

Bài đọc framebuffer E6 yêu cầu screen scale factor **1x**. EKA không bù upscale khi glReadPixels; chơi thường có thể dùng Fit the window.

E71/E63 chưa kiểm tra bằng ROM riêng/máy thật. Không lấy FPS/CPU/RAM của EKA hoặc PC làm phép đo E6/E72 thật. Bàn phím, âm thanh, driver và FPS trên thiết bị vẫn cần kiểm tra sau cài.

## Chạy lại

```powershell
python client/symbian/offline/tests/check_pure_arm.py --workspace D:/gunny/e6-native --device e6 --audit
python client/symbian/offline/tests/check_pure_arm.py --workspace D:/gunny/e6-native --device e72 --audit
python client/symbian/offline/tests/check_no_qt.py --workspace D:/gunny/e6-native --device e72
python client/symbian/offline/check_online.py --workspace D:/gunny/e6-native --arm-device e6
python client/symbian/offline/check_online.py --workspace D:/gunny/e6-native --arm-device e72
```

Mỗi lượt dùng profile mới và ghi đường dẫn ảnh/log. `check_no_qt.py` tạm chuyển các DLL Qt ARM khỏi bản sao, luôn phục hồi sau thử nghiệm; không chạy vào thư mục giả lập gốc.
