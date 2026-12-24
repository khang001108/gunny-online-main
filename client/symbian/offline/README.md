# Gunny SISX E6 / E72 — Symbian C/C++ thuần

Bản điện thoại mặc định **không phụ thuộc Qt Framework**. E6 dùng Window Server + EGL/OpenGL ES 2.0 ở 640×480; E72 dùng Window Server + framebuffer CPU ở 320×240. Gameplay Java được biên dịch AOT thành mã ARM, không chạy JVM/JAR trên máy.

Giữ nguồn luật/UI trong `client/src`, nguyên byte tài nguyên Indexed PAK, giao thức TCP, UID và thư mục tiến độ cũ. Các thay đổi nền tảng nằm trong `native/pure`, cầu nối AOT và các adapter; không sửa server hoặc bản JAR. Popup nhập liệu dùng chính `NativePopup` và ảnh của game.

## Bộ cài và build

- `client/Build.bat`: build chung JAR và SISX E6/E72.
- `client/Build.bat --target sisx`: chỉ build SISX, giữ bản JAR.
- `client/Build.bat --target sisx --device e72`: một thiết bị.
- Kết quả: `client/build/releases/GunnyE6Offline.sisx`, `GunnyE72.sisx`, `e6-native-offline.zip`, `e72-native.zip`.
- Nguồn SDK/khóa ký/đầu ra: xem [BUILD.md](../../BUILD.md). Tên SDK lịch sử có chữ Qt vì gói SDK chứa toolchain Symbian; binary điện thoại không liên kết Qt và build mới dùng SBS/MMP trực tiếp, không chạy qmake.

E6 còn chữ Offline trong tên file để cài đè bằng cùng UID. **Cả hai có Online và Offline**: nhấn O ở đại sảnh để đăng nhập/đăng xuất, dùng tài khoản và server hiện có.

E6 Anna/Belle có các dịch vụ C/C++/GLES hệ thống. SISX E72 có launcher dùng API hệ điều hành. ZIP kèm bộ cài Open C/PIPS và Standard C++ gốc để cài riêng khi máy thiếu, cùng giấy phép và helper EKA2L1. Không dùng SSL/libz hoặc Qt. Không đưa khóa ký, SDK hoặc file cài rời lên Git.

Cài đè trên **cùng ổ cũ** để giữ tiến độ:

| Bản | UID | PAK và dữ liệu |
| --- | --- | --- |
| E6 | `0xE1247924` | `<ổ cài>:/data/GunnyOffline/` |
| E72 | `0xE1247925` | `<ổ cài>:/data/GunnyOfflineE72/` |

`profile/` không nằm trong payload bộ cài và không bị reset. Online/Offline vẫn tách tiến độ theo cơ chế gốc.

## Các module native

| Chức năng | Mã nguồn / API |
| --- | --- |
| Cửa sổ, focus, phím, cảm ứng | `pure/pure_app.cpp`, RWsSession/RWindow/EventReady/RedrawReady |
| QWERTY/Fn/Shift/Enter/Delete | `native_keyboard.h`, `raw_key_bridge.h`; scan code cho thao tác, ký tự dịch cho nhập chữ |
| Timer và clock | `symbian_timer.*`, `symbian_clock.*`; RTimer/HAL |
| Đọc PAK, cache và RMS | `pure_io.*`, `symbian_file.*`; RFs/RFile, SHA1 và ghi temp/bak |
| PNG và biến đổi ảnh | `pure_png.cpp`, `pure_types.*`; stb được khóa phiên bản/hash, không Qt |
| Vẽ E72 | `pure_cpu.cpp`, `cpu_blit.h`; cache sprite premultiplied |
| Vẽ E6 và BPOW | `pure_gpu.cpp`, `pure_pow.*`; GLES2 trực tiếp, cùng phép tính zoom gốc |
| Âm thanh | `symbian_audio.*`, `native_sound.cpp`; MMF |
| Online TCP | `symbian_tcp.*`; RSocket/RSocketServ và worker gốc |
| GC AOT | `native_gc.cpp`, `symbian_gc.py`; khóa đệ quy native, parked registers/stack |

Yêu cầu từ worker được chuyển về đúng thread GUI bằng RequestComplete của RThread. Khi Java kết thúc và lưu xong, bản thuần thoát qua API kernel (E6 User::Exit; E72 RProcess::Kill), tránh đường dọn pthread/stdio của PIPS đã gây lỗi trên EKA. Không bỏ GC hoặc kiểm tra root.

## RAM và tải trước

PAK giữ nguyên PNG/DAT/MP3; chỉ index nằm thường trực trong RAM. Tài nguyên chiến đấu được chuẩn bị trong loading thành các frame RGBA có chỉ mục, tối đa 128 MiB trên ổ cài. Không bung toàn bộ PAK vào RAM. File tạm được thay ở mỗi trận, dọn ở lần khởi động tiếp theo nếu tiến trình đã kết thúc.

Cache ảnh có thể đọc lại: 8 MiB E6 / 4 MiB E72; một ảnh đang dùng có thể lớn hơn giới hạn. Sprite CPU E72 4 MiB, chia trang 512×512 và chỉ đổi cache trang terrain bị sửa; texture GPU E6 16 MiB; primitive cache 256 mục/512 KiB. Ảnh mutable và ảnh không có nguồn đọc lại vẫn được giữ khi game cần. Đây không phải giới hạn tổng RAM. Heap luật AOT 16 MiB E6 / 12 MiB E72; heap ứng dụng tối đa 64/48 MiB.

Nhạc MMF cache tối đa hai bài, kiểm tra hash trước khi tái dùng. E6 thật làm nóng texture trong loading. EKA có lỗi với bulk upload và chưa hỗ trợ glCopyTexSubImage2D: riêng renderer EKA dùng raw-frame cache và một lần readback cho BPOW. Không đổi đường vẽ máy thật hoặc chất lượng ảnh.

Log: `profile/native.log` ghi FPS thực, decode, upload và cache. Không dùng FPS PC/EKA để khẳng định FPS trên điện thoại.

## Kiểm tra

```powershell
powershell -ExecutionPolicy Bypass -File client/symbian/offline/tests/Check-PureCore.ps1
python client/symbian/offline/tests/check_pure_arm.py --workspace D:/gunny/e6-native --device e6 --audit
python client/symbian/offline/tests/check_pure_arm.py --workspace D:/gunny/e6-native --device e72 --audit
python client/symbian/offline/check_online.py --workspace D:/gunny/e6-native --arm-device e6
python client/symbian/offline/check_online.py --workspace D:/gunny/e6-native --arm-device e72
```

Các bài so ảnh trên PC dùng Qt cũ làm **mẫu đối chiếu độc lập**, không phải dependency của SISX. Kiểm tra PNG E6: 3.060 ảnh / 222.152.251 pixel; E72: 3.133 ảnh / 50.738.633 pixel; 30.000 phép trộn alpha mỗi bản, khớp pixel gốc.

ARM smoke kiểm tra 31 màn, RMS, GC, clip/transform, alpha, cache eviction không giải mã PNG lại, đạn Minotaure, 13 pha zoom E6 và thoát tiến trình. `--audit` đi tiếp toàn bộ map/phó bản. Online dùng backend nguyên gốc, tài khoản thử cục bộ, gồm sở hữu/mặc đồ, nhiệm vụ, phòng, bắn, rời trận/đăng xuất và giữ profile Offline.

EKA kiểm tra E6 RM-609 Belle và E72 với E5 RM-632 FP2, phiên bản 0.0.9 d45af36a0. E71/E63 chưa được kiểm tra trên máy thật/ROM riêng. FPS, bàn phím và driver âm thanh máy thật vẫn cần xác nhận sau cài. Xem [EKA2L1.md](EKA2L1.md).

`test.bat` trên PC tiếp tục dùng backend desktop làm đối chiếu. `Build-Offline.ps1 -LegacyQt` giữ đường build cũ để điều tra hồi quy; không phải cấu hình phát hành mặc định.
