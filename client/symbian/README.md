# E6 chuyển sang Symbian C++

Hướng hiện tại là **hai bản E6/E72 native Online + Offline với SISX tích hợp Indexed PAK**, gồm các màn và luật offline gốc được biên dịch thành mã máy, ghép với renderer/lưu dữ liệu C++. Xem [offline/README.md](offline/README.md) để build bản này. Bộ cài `D:/gunny/e6-native/output/GunnyE6Offline.sisx` tự triển khai app và PAK; ZIP kèm Qt ở `output/e6-native-offline.zip`. Chưa xác nhận cài/chạy hoặc FPS trên E6 thật. Bản Java hiện hành và server được giữ riêng.

Các phần dưới mô tả nguyên mẫu bộ vẽ/physics lab trước bản Offline. Mã PAK Java cũ chỉ giữ tham khảo, không được chương trình native dùng khi chạy.

Mục tiêu: Symbian Anna/Belle trên E6, 640×480, C++98 + Qt 4.7.4/QtOpenGL, tăng tốc GPU OpenGL ES 2.0. Qt là thư viện C++ native, không chạy JAR hay JVM. SDK đời Symbian khác Qt 5/6 hiện đại; xem [tài liệu Qt](https://wiki.qt.io/Support_for_Symbian).

## Phần đã viết

- Bộ vẽ shader ghép sprite bằng GPU, tọa độ pixel 640×480, giữ PNG gốc, alpha và kích thước gốc. Nhãn dùng atlas Army sẵn có, gộp chữ cùng nhãn vào một lệnh vẽ. Không đưa QPainter/software alpha vào vòng vẽ.
- Sảnh và danh sách phòng lấy ảnh từ bản E6, không giả lập danh sách người chơi online. Physics lab có ba map, chỉnh góc/lực/gió, hình đạn/nổ của 19 vũ khí và đào đất theo mặt nạ gốc. Chưa có HP/bot/đấu online hoàn chỉnh.
- Giải mã PNG bằng worker có giới hạn một ảnh đang tải/chờ upload, không đọc file/giải mã/đợi socket trong `paintGL`. Mỗi nhịp tải lên tối đa một texture. Cache texture giới hạn 12 MiB để chứa cảnh map E6 và hiệu ứng vũ khí; cấp chỗ trước upload. CPU giữ ảnh địa hình khi ở lab và giải phóng khi rời lab. Đây không phải giới hạn toàn bộ RAM ứng dụng.
- TCP big endian và Java modified UTF-8 tương thích byte với `TcpTransport.java`, giữ cả cách mã hóa NUL/surrogate. Bộ nhận xử lý TCP bị phân mảnh và chặn phản hồi quá 128 KiB. Header phiên bản được sinh từ `GameRelease.java`, không đổi server.
- Probe TCP **chỉ đọc thông tin phiên bản**, chưa đăng nhập/đồng bộ túi/đấu online.

## Chuẩn bị và kiểm tra trên PC

Tại gốc repo:

```powershell
python client/symbian/build.py --prepare --check
```

`--prepare` lấy dữ liệu từ `public/downloads/Gunny-E6-Online-7923.jar`, kiểm tra nền đúng 640×480, tạo danh sách SHA256. Ngoài ảnh gốc nguyên byte, công cụ cắt địa hình và ghép trang atlas vũ khí/hero không đổi pixel, để tải GPU có giới hạn kích thước; không giảm độ phân giải hay bảng màu. Nếu clone mới chưa có JAR, khôi phục bộ cài Java bằng quy trình build hiện hành. Không lấy ảnh E72 lên làm ảnh E6.

Nguồn xuất tại `client/build/symbian/assets`; header và kiểm tra tại `client/build/symbian`. Tất cả là output sinh lại được, không commit. `--check` dùng JDK và MSVC C++ Build Tools trên Windows; có thể truyền `--compiler <g++/clang++>` cho máy khác. Bộ kiểm tra so byte Java/C++, phân mảnh TCP, giới hạn khung và tọa độ/UV sprite. **Đạt kiểm tra lõi không có nghĩa đã biên dịch hoặc chạy được giao diện Qt/Symbian.**

## Build native khi có SDK

Cần Qt SDK 1.2.x có Qt 4.7.4 cho Symbian Anna/Belle, GCCE, SBS và công cụ đóng gói/ký SIS. Ngày 11/12/2026 đã tải, kiểm tra checksum và giải nén bộ SDK cục bộ tại `D:/gunny/e6-native/sdk`. Có Qt desktop 4.8.1/MinGW, Qt Symbian 4.7.4/GCCE 4.4.1, SBS, Perl. Không chạy installer toàn hệ thống. Không dùng Qt 5/6 thay SDK Symbian.

Máy hiện tại dùng các lệnh sẵn có:

```powershell
& D:/gunny/e6-native/Build-Desktop.ps1
& D:/gunny/e6-native/Build-Symbian.ps1
```

Output và bản source staged để build nằm tại `D:/gunny/e6-native/work`. Script môi trường chỉ thay biến trong tiến trình hiện tại; file tạm nằm trong `D:/gunny/e6-native/tmp`. Xem `D:/gunny/e6-native/README.md`. Có thể dùng `--work-dir` để chọn thư mục output khác khi tái tạo trên máy khác.

```powershell
python client/symbian/build.py --prepare --build --platform symbian --qmake <qmake-cua-Qt-Symbian> --make <make-cua-SDK>
```

Script gọi spec `symbian-sbsv2`, target `release-gcce`. Cấu hình dự án nằm ở `GunnyE6.pro`; UID thử nghiệm `0xE1247923`, tách khỏi game Java. Đã build ARM với SDK thật. Lệnh `Build-Symbian.ps1` còn ký thử và đóng `D:/gunny/e6-native/output/e6-native-preview.zip`; chưa kiểm tra cài trên máy. Không đưa nguyên mẫu lên trang tải thay game.

Để kiểm tra bộ vẽ trên PC, dùng Qt desktop 4.7/4.8 và `--platform desktop`. Chạy chương trình được build:

```text
GunnyE6Native --assets <client/build/symbian/assets> --benchmark
GunnyE6Native --assets <assets> --host <may-chu> --port 22122
```

Enter/chạm: sảnh → danh sách phòng → physics lab; trong lab chạm/Space để bắn, Esc về sảnh. Phím còn lại xem [PHYSICS-LAB.md](PHYSICS-LAB.md). `--benchmark` đổi ba cảnh mỗi 3 giây và ghi render FPS, số lần đổi cảnh, dung lượng texture vào Qt debug output. Trên E6 chép thư mục assets thành `E:/data/GunnyE6Native`, hoặc chọn folder khi mở. Đây là dữ liệu PNG/DAT rời của nguyên mẫu, không phải Java PAK. Không đưa bộ dữ liệu/SDK/binary/khóa ký thử vào Git.

## Các phần còn phải chuyển trước khi dùng chơi

1. Hoàn thiện và build bộ vẽ bằng SDK thật; thử shader, alpha, context, bàn phím/cảm ứng, treo nền và giải phóng tài nguyên trên E6.
2. Chuyển renderer nhân vật/trang bị/cánh/hiệu ứng, map đất có thể phá, âm thanh và loader dữ liệu. Đối chiếu ảnh gốc từng cảnh.
3. Chuyển luật Java sang C++ có kiểm tra đối chiếu trạng thái: số nguyên fixed point, RNG, đường đạn, địa hình, sát thương, buff, bot, phó bản. Giữ nhịp mô phỏng 33/39 ms hiện tại độc lập với nhịp vẽ; không tăng tốc luật chơi để tăng FPS.
4. Chuyển toàn bộ UI, shop/rèn/nhiệm vụ, lưu offline, đăng nhập và giao thức hành động/snapshot/đồng bộ online. Không coi probe TCP là hỗ trợ online hoàn chỉnh.
5. Đo trong trận E6 thật, qua nhiều cảnh và chơi lâu: FPS thấp nhất, thời gian chuyển cảnh, đỉnh RAM/texture, lỗi mất context. Chỉ công bố bộ cài thay Java khi các phần này đạt.

Không có số FPS E6 native đã đo. Chọn C++/GPU tạo điều kiện tối ưu, chưa bảo đảm 30 FPS hay 60 FPS. Trang download và bộ cài Java hiện hành chưa được thay bằng nguyên mẫu.
