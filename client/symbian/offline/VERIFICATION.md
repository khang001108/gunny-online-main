# Kiểm tra bản Offline — 11/12/2026

## SISX tích hợp Indexed PAK

- `game.pak`: 3.330 entry, 167.981.657 byte, chỉ mục 183.587 byte. SHA256 `b385e0feac288b1df76fed7236a43bb2adfbb06c82b8bc6aab90cd5abe55b657`. Từng entry khớp byte ảnh/DAT/MP3 gốc.
- Reader Qt4: **15.083 kiểm tra đạt**; có seek/EOF/substream, nhiều vị trí độc lập, UTF-8, gói hỏng/offset vượt vùng và cache nhạc hỏng cần tạo lại.
- Chạy EXE với PAK, log `native_asset_store indexed-pak 3330`, qua 1.129 kiểm tra adapter, toàn bộ luồng màn offline, 39 map PvP và 6 ải phó bản. Có `offline_smoke_passed` và `offline_audit_passed`.
- Package sinh PKG mới chứa `!:/data/GunnyOffline/game.pak`, app/resource, giấy phép và hướng dẫn. Không triển khai profile, không gửi assets rời trong ZIP. Giữ UID và nơi lưu tiến độ.
- Đã dùng SDK DumpSIS trích chính SISX: payload `file3` 167.981.657 byte có SHA256 đúng PAK gốc; `file0` khớp executable ARM hiện hành. PKG được dựng lại ghi đúng target PAK và không có target profile. Đây là kiểm tra cấu trúc/nội dung bộ cài trên PC, chưa phải chạy Software Installer trên điện thoại.
- Chưa kiểm tra cài SISX trên E6 thật; Qt vẫn là dependency và runtime tùy chọn nằm riêng trong ZIP.

## Build

- Qt desktop 4.8.1/MinGW: biên dịch C/C++ và mở chương trình native thành công.
- Qt Symbian 4.7.4/GCCE 4.4.1/SBS: ARM release, `sbs: errors: 0`; còn cảnh báo từ SDK cũ.
- Tạo SIS, ký bằng chứng thư thử cục bộ, đóng ZIP và kiểm tra CRC.
- Tài nguyên: 3.330 file, trích nguyên byte từ E6, kiểm tra SHA256 từng file. ZIP không có JAR/JAD/class, profile hoặc private key.
- Đã chạy `bootstrap_tools.py --offline` để phục hồi công cụ từ archive và xác minh pin nguồn.

## Luật và lưu dữ liệu

- JVM và mã máy chạy cùng `NativeRulesCheck`: **1.920.170 giá trị khớp**, digest `4eaf0053773b056d`.
- Có kiểm tra bot thật bắn trả, nhịp đạn 39 ms, 22 trường hợp trở về phòng/sảnh, vũ khí thường/POW, sát thương, cấp độ, cường hóa/dịch chuyển và serialize nhiệm vụ.
- `NativeAdaptersCheck`: **1.129 kiểm tra đạt**, gồm tám phép biến đổi ảnh, đọc RGB, clip/translate, scanline âm và ghi/đóng/mở lại RecordStore.
- Kiểm tra qua nhiều lần mở EXE với cùng profile; các màn/túi/nhiệm vụ vẫn đọc được save native. Dữ liệu Java cũ không bị đổi.

## Giao diện và tài nguyên trên GPU PC

- Luồng 28 bước: intro/tạo nhân vật, sảnh, túi, ba nhóm shop, ba tab rèn, nhiệm vụ/thành tích, phòng đơn/đội, phòng phó bản, phòng tập, bắn, đổi bên, bot, Hang Kiến, Tà Thần, về sảnh và lưu. Log có `offline_smoke_passed`.
- Audit **39 map PvP và 6 ải phó bản**: vào trận, vẽ cảnh, rời trận, đổi map; log có `offline_audit_passed`.
- Có ảnh 640×480 tại `D:/gunny/e6-native/work/offline/smoke` và `audit`. Đã xem ảnh sảnh, rèn, phòng tập và đạn đang bay.
- Theo log audit: GPU cache không vượt 12 MiB. Cache CPU có trường hợp vượt mục tiêu 8 MiB khi giữ một atlas lớn; không coi đây là RAM tổng.
- Đã sửa lỗi TinyGC không giữ static roots khi linker sắp lại section; build sinh bảng đăng ký từng root. Có giới hạn heap luật 16 MiB và kiểm tra lại sau các lần thu gom/chuyển cảnh.

## Phần chưa thể xác nhận trên PC

**Chưa có kết quả cài/chạy trên E6 thật.** Chưa xác nhận driver GLES2, bàn phím/cảm ứng thực, phát nhạc/tone, RAM tổng, thời gian chuyển cảnh hoặc FPS E6. Các số FPS trong log PC được đo bằng GPU máy tính, không phải cam kết FPS điện thoại.

Không thay web download, bộ JAR đang phát hành, server, database hoặc chức năng Online. Bản native này không có capability mạng và báo chỉ hỗ trợ Offline khi chọn chuyển sang Online.
