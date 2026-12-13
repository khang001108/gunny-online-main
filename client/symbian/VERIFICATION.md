# Kiểm tra bước đầu — 11/12/2026

Bản hiện tại đã chuyển sang Offline; xem [offline/VERIFICATION.md](offline/VERIFICATION.md) cho kiểm tra các màn, luật chơi và 45 map/ải. Các phần dưới ghi kết quả của nguyên mẫu trước đó, không phải phạm vi hiện tại của bản Offline.

Lệnh: `python client/symbian/build.py --prepare --check` tại gốc repo.

- MSVC 14.29, `/W4 /WX /O2`, biên dịch và chạy phần lõi C++ thành công: **32 kiểm tra đạt**.
- Đối chiếu frame request với `DataOutputStream` của Java bằng `GameRelease.java` hiện hành: giống từng byte. Có NUL, tiếng Việt, surrogate pair, flags, kit và binary body.
- Kiểm tra các điểm phân mảnh phản hồi TCP, status lỗi, phản hồi rỗng, chiều dài độc hại, dữ liệu thừa và UTF quá giới hạn.
- Tọa độ quad giữ 640×480 và UV đúng chiều bộ chuyển ảnh OpenGL.
- 7 tài nguyên được trích từ bộ E6 7.9.23 và đọc lại để đối chiếu SHA256; hai nền vẫn 640×480, không đổi byte PNG/DAT.

Sau khi tải SDK vào `D:/gunny/e6-native`:

- Bộ offline Qt SDK 1.2.1: ZIP CRC hợp lệ, installer MD5 `ef3c33cb8c5aa3104a83cec592da8cc1` khớp bản đối chiếu. Hash từng phần và installer SHA256 lưu trong `downloads/VERIFIED.json`. Không chạy installer toàn hệ thống.
- Build desktop Qt 4.8.1/MinGW thành công. Chạy hai cảnh GPU trên PC, chụp trước swap buffer; `work/preview/native.log` ghi `smoke_passed` và không có GL draw error. Hai ảnh 640×480, bốn điểm nền mỗi ảnh khớp pixel nguồn. Đây không phải kiểm chứng toàn bộ đồ họa game.
- Kiểm tra lõi bằng MinGW cũ trong chế độ GNU C++98: **32 kiểm tra đạt**. Chế độ ISO C++98 nghiêm ngặt không phù hợp header C runtime của MinGW 4.4; script chọn GNU C++98 trên Windows.
- Build ARM release bằng Qt Symbian 4.7.4/GCCE 4.4.1/SBS thành công, `sbs: errors: 0`. Còn cảnh báo từ header/lib SDK cũ; chưa xác nhận ảnh hưởng trên máy thật.
- Đóng gói `work/symbian/GunnyE6Native_unsigned.sis` thành công. Đây là SIS chưa ký của nguyên mẫu hai cảnh, không phải bộ cài game đầy đủ.

Chưa kiểm tra: ký/cài SIS, chạy shader/giao diện trên E6, âm thanh, luật chơi native hoặc FPS/RAM E6. Chưa tạo bản tải native công khai, chưa thay bộ Java trên web.

## Bước physics lab

- `--check-battle`: chạy Battle.java thực và thân phương thức terrain PhoneCanvas nguyên gốc để đối chiếu C++: 1.900 lần phóng / 305.900 trạng thái của 19 vũ khí, thường/POW, gió âm/dương, hai hướng, góc dốc và nguồn đạn ném; kèm RNG và ba bộ mặt nạ/ảnh terrain. **6.601.611 so sánh đạt**, phần lớn là so từng pixel, không phải số tình huống gameplay độc lập.
- GPU PC: bắn đạn, va chạm và cập nhật hố nổ thành công; có ảnh `battle-idle.png`, `battle-flight.png`, `battle-impact.png`. Tải 114 tổ hợp 3 map × 19 vũ khí × 2 chế độ, cache không vượt 12 MiB. Còn phải đo RAM tổng trên E6.
- Build ARM/SIS được cập nhật; `tools/package_preview.py` tạo chữ ký thử cục bộ và `output/e6-native-preview.zip`. Chứng thư thử có hiệu lực 2026–2036; khóa chỉ ở folder tools cục bộ, không nằm trong ZIP/repo. Chưa xác nhận cài trên E6 thật.
- Phạm vi và chức năng chưa chuyển được ghi rõ tại [PHYSICS-LAB.md](PHYSICS-LAB.md). Không thay bộ cài Java trên web.
