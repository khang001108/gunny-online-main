# Physics lab C++ — bước chuyển tiếp, chưa phải game đầy đủ

Đã thêm một màn thử bắn native sau sảnh và màn hình danh sách phòng. Enter/chạm đi tiếp đến lab. Không đăng nhập hay thay đổi dữ liệu online. Màn hình dùng tọa độ E6 640×480; thế giới vẫn 600×330 đơn vị logic như Java, mỗi đơn vị là 2 pixel E6.

Phần đã hoạt động:

- Bắn một viên, chỉnh góc/lực/gió, đổi bên bắn; nhịp mô phỏng 33 ms thường và 39 ms khi đạn bay, 5 bước vật lý mỗi tick bay. Nhịp vẽ độc lập.
- 19 ID vũ khí hợp lệ: bảng lực, giới hạn góc, hướng, điểm xuất phát, trọng lực, gió và frame đạn theo mã Java. Hỗ trợ hình đạn/nổ thường và POW lấy từ `weapon-combat-*.dat` gốc.
- Ba map 0 (Đu Quay), 1 (Rừng Nhiệt Đới), 40 (Công trường). Đọc nguyên `collision`, `hard`, `spawn`. Va chạm và hố nổ giữ vùng đất cứng. Bán kính đào bằng 90% bán kính đạn, tối thiểu 1, như `Battle.impact` hiện tại.
- Địa hình tách thành đúng 10 dải như Java, giữ mọi pixel; chỉ cập nhật vùng texture bị nổ. Ảnh hero idle và atlas vũ khí được cắt/ghép lại để mỗi trang không vượt 1024×1024, không đổi kích thước sprite, màu hay alpha.
- PNG giải mã ngoài luồng vẽ, giới hạn một ảnh đang tải/chờ upload. Texture GPU giới hạn 12 MiB, cấp chỗ trước upload và loại texture cũ. CPU giữ khoảng 3,02 MiB ảnh địa hình khi ở lab, giải phóng khi về sảnh. Đây không phải tổng RAM của Qt/ứng dụng.
- FPS hiện ở góc trên bên phải để đo trên E6 thật.

Điều khiển:

| Phím | Tác dụng |
| --- | --- |
| ↑ / ↓ | Góc |
| ← / → | Lực |
| Space / Enter / chạm | Bắn |
| W | Vũ khí tiếp theo |
| P | Hình thường / POW |
| M | Chuyển map 0 / 1 / 40 |
| G | Gió từ -30 đến +30 |
| H | Đổi bên bắn |
| R | Khôi phục địa hình |
| Esc | Về sảnh |

Chưa chuyển: HP/sát thương/giáp, lượt đấu hoàn chỉnh, bot, đạo cụ, âm thanh, nhân vật chuyển động và tay cầm/cánh, toàn bộ camera gốc, cutin/launch riêng của Minotaure, vệt đạn đầy đủ, shop/rèn/nhiệm vụ/lưu offline và đấu online. Không dùng lab thay game hiện hành.

## Đối chiếu Java/C++

```powershell
. D:/gunny/e6-native/env-desktop.ps1
python client/symbian/build.py --prepare --check-battle --compiler D:/gunny/e6-native/sdk/mingw/bin/g++.exe --work-dir D:/gunny/e6-native/work
```

Oracle chạy **Battle.java thực tế** từ client, kết hợp dependency server, và bốn phương thức terrain được trích nguyên thân từ `PhoneCanvas.java`. Kiểm tra 1.900 lần phóng của 19 vũ khí, 305.900 trạng thái, hướng frame, bán kính, RNG số nguyên Java; ba bộ collision/hard và toàn bộ pixel địa hình sau tám hố nổ mỗi map. C++ khớp **6.601.611 so sánh**, phần lớn là so pixel; đây không có nghĩa là đã kiểm tra sáu triệu tình huống chơi độc lập.

Kiểm tra GPU trên PC bằng `--smoke-output <folder> --asset-audit`: tải 114 tổ hợp 3 map × 19 vũ khí × 2 chế độ, kiểm tra rời lab giải phóng địa hình và vào lại. Có ảnh idle/bay/nổ và log trong `D:/gunny/e6-native/work/preview`. Chỉ ghi nhận chạy đúng trên GPU PC, chưa phải số FPS/RAM trên E6.

## Bộ thử E6

Chạy `D:/gunny/e6-native/Build-Symbian.ps1` để build ARM và ghi đè bộ thử tại `D:/gunny/e6-native/output/e6-native-preview.zip`. ZIP có SIS ký thử cục bộ và thư mục tài nguyên `GunnyE6Native`; hướng dẫn cài/copy đi kèm trong ZIP. File khóa ký chỉ ở `D:/gunny/e6-native/keys`, không ở repo hay trong ZIP.

SIS này chưa được xác nhận cài/chạy trên E6 thật. Cần thử để biết FPS và RAM trước khi chuyển tiếp toàn bộ gameplay. Web download/bộ Java đang phát hành được giữ nguyên.
