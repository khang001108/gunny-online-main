# EKA2L1 — kiểm tra ngày 12/12/2026

Bản E6 đã lên hình và chạy trận trên ROM E6 RM-609 Belle. Bản E72 đã chạy trên ROM E5 RM-632 S60 FP2. Phiên bản giả lập kiểm tra: **0.0.9, master d45af36a0**. Kiểm tra bằng ARM EXE trong giả lập, không suy ra từ kết quả EXE desktop.

## Cài bộ mới

Giải nén `e6-native-offline.zip` và `e72-native.zip` vào cùng một thư mục. Đóng EKA2L1 rồi chạy:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Install-EKA2L1.ps1 -EmulatorRoot "D:\EKA2L1-Windows-x86_64" -Device both
```

Dùng `-Device e6` hoặc `-Device e72` để cài riêng; `-CheckOnly` chỉ kiểm tra. Các tham số `-E6Rom` và `-E72Rom` cho phép chỉ định mã ROM khác đã cài. Script kiểm tra checksum và đường dẫn, không reset profile hoặc sửa thiết lập giả lập.

E5 ROM thiếu Qt. Trình cài Qt 4.6.3 nguyên gốc có điều kiện hãng máy khiến CLI của bản EKA này bỏ qua phần Qt thực. ZIP E72 bổ sung `runtime/eka-qt463-fp2.zip`: 38 file nguyên byte từ Qt 4.6.3 của SDK, gồm plugin S60 FP2. Script chỉ thêm file thiếu và từ chối ghi đè một thư viện Qt khác. Đây là cách chuẩn bị **giả lập**, không chép các DLL này vào điện thoại thật. Điện thoại dùng trình cài Qt SIS gốc kèm ZIP.

## Những lỗi đã sửa

- E72: dùng các hàm chia ARM có sẵn trên FP2, không import ordinals 222/223 ngoài bảng drtaeabi của ROM.
- E72: liên kết `.init_array` dạng địa chỉ tuyệt đối, đúng với startup `usrt2_2`. Package kiểm tra cả import và constructor.
- E72: chọn codec UTF-8 có sẵn trước khi tạo QApplication, tránh lỗi Qt 4.6.3 khi dò plugin locale. Văn bản game vẫn UTF-16.
- Cả hai: TinyGC và bộ lập lịch JCGO dùng chung khóa. Luồng nhường khóa lưu thanh ghi và stack để bộ thu gom quét an toàn; không gọi executive ThreadContext 0x67 chưa được EKA này hỗ trợ. Không vô hiệu hóa GC.
- Cả hai: tối đa tám worker nền tái sử dụng, stack 256 KiB mỗi worker. Java task vẫn kết thúc, join và gỡ GC root; tránh đường đóng pthread của Open C gây lỗi completion trên EKA FP2. Kiểm tra tám lượt GC/16 MiB cấp phát và 16 task liên tiếp.
- E6: gửi mỗi shader GLSL trong một chuỗi hoàn chỉnh. Đường Qt4 chia shader thành nhiều chuỗi khiến driver giả lập báo “no program defined”. Giữ nguyên shader math, ảnh, alpha và GPU renderer.
- E6: kiểm tra lỗi upload texture riêng, tránh loại bỏ một ảnh upload thành công vì lỗi còn lưu từ thao tác Qt trước đó.

## Kiểm tra

Route smoke đi qua 29 bước: âm thanh/intro, sảnh, túi, shop, ba mục rèn, nhiệm vụ, thành tích, phòng, luyện tập, bay/đạn Minotaure, bot và phó bản, lưu tiến độ. Fixture so pixel bao gồm biến đổi/cắt ảnh, cập nhật terrain và chồng alpha của hiệu ứng Minotaure trước/sau cache. Kiểm tra bổ sung có 39 map PvP và 6 ải phó bản.

Khi chạy fixture đọc pixel trên E6, đặt **Settings → General → Screen scale factor: 1x** cho GunnyOffline. EKA bản này đọc framebuffer GLES không bù hệ số upscale; 2x/Fit the window làm ảnh chụp trong game bị cắt, trong khi hình trên cửa sổ vẫn đầy đủ. Chơi bình thường có thể dùng Fit the window. Không thay độ phân giải trong game.

Logic JVM/native đã khớp **1.920.170 giá trị**, digest `4eaf0053773b056d`. PAK giữ nguyên hash: E6 `b385e0feac288b1df76fed7236a43bb2adfbb06c82b8bc6aab90cd5abe55b657`; E72 `0889bc056efd1f7cc20f5089254e83de43e586020d4da1216ea75f9539cb5b12`.

Log và ảnh kiểm tra ở `D:/gunny/e6-native/work/eka-debug`. Bộ giả lập gốc và save được giữ nguyên trong khi điều tra bằng bản sao. Không lấy FPS của giả lập làm FPS điện thoại thật; âm thanh, driver, RAM tổng và Online trên máy thật cần kiểm tra riêng.

## Kiểm tra đồng bộ ngày 13/12/2026

Cả E6 RM-609 và E72 dùng E5 RM-632 đã chạy đủ 29 bước kiểm tra màn hình/trận với bộ cài dùng chung cache POW mới. Hai bản PC cũng chạy đủ 29 bước; ba JAR được kiểm tra trực tiếp từ class đã đóng gói về P, preload POW, ảnh gốc và đủ 165 câu thoại.

EKA2L1/E72 vẫn có hạn chế: một lượt khởi động bị kẹt trước game trong Qt (`Select thread was unable to open a pipe`); mở lại thì chạy đủ kiểm tra. Sau khi game thoát, ROM E5 vẫn ghi lỗi tại `0x80309c7a`/`0x80309c89`, cùng dấu hiệu đã có ở lượt kiểm tra trước khi đổi cache dùng chung. Không coi đây là xác nhận đã hết lỗi khởi động/thoát trên EKA2L1. Chưa xác nhận phím và FPS trên máy E6/E72 thật.

### Kiểm tra bổ sung zoom/cài đặt/Qt (13/12/2026)

Smoke hiện có 31 ảnh, thêm BPOW đang zoom và kiểm tra dùng snapshot/preloaded portrait thay vì hai mảng RGB toàn màn hình trên E6. Bộ zoom so sánh 13 pha với phép tính Java gốc. EKA2L1 chưa hỗ trợ copy framebuffer bằng `glCopyTexSubImage2D`, nên chỉ với renderer có tên EKA2L1, snapshot một lần dùng readback/upload; điện thoại vẫn dùng copy GPU. Sau vẽ zoom luôn gán lại chương trình GLES chính, không dựa vào truy vấn current-program của giả lập. Không đổi ảnh/alpha/số frame.

PAK bổ sung tám ảnh thiết lập PC; hash và số mục hiện tại lấy từ manifest đi kèm bộ cài, thay cho hash lịch sử ở trên. SISX E72 nhúng các bộ cài Qt 4.6.3/PIPS/Open C/C++ gốc có điều kiện chỉ cài khi thiếu. Helper runtime EKA tiếp tục dành riêng cho giả lập.

EKA E6: nạp hàng loạt texture trong loading đã gây lỗi access violation của chính emulator (`eka2l1_qt.exe+0x1064e0`). Đường tương thích nhận diện renderer EKA2L1 chỉ chuẩn bị toàn bộ frame RGBA trong cache file, để texture được đưa lên GPU khi vẽ; không giải mã lại PNG. E6 thật và bản PC vẫn làm nóng texture GPU trong loading. Quad của shader zoom được giữ trong bộ nhớ ổn định, không trỏ vào mảng trên stack. E6 và E72 đã chạy đủ 31 cảnh với đường tương thích này; lỗi thoát Qt cũ trên ROM E5 vẫn được ghi nhận riêng.
