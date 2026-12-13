# Indexed PAK của bản Symbian native

SISX cài cả executable/resource ứng dụng và `!:/data/GunnyOffline/game.pak` trên ổ được chọn. UID ứng dụng vẫn `0xE1247924`. Runtime tìm PAK theo ổ chứa executable. Không dựa vào thư mục assets hoặc cấu hình đường dẫn cũ.

PKG không có file/động tác nào trong `profile`. Khi cài đè cùng ổ, dữ liệu RecordStore cũ tiếp tục ở `data/GunnyOffline/profile`. Giấy phép, hướng dẫn và thông tin build được cài bên cạnh PAK. Qt vẫn là dependency của ứng dụng; runtime Qt trong ZIP là tùy chọn cài riêng, không thay Qt đang có.

## Định dạng v1

Mọi số nguyên dùng big endian. Tài nguyên được lưu nguyên byte, không nén thêm ở tầng PAK. PNG/MP3 vốn đã nén; tránh phải bung một khối lớn khi seek. SISX có thể nén dữ liệu ở bước cài đặt.

| Offset header | Nội dung |
| --- | --- |
| 0 | 8 byte `GNPAK1\0\0` |
| 8 | u32 phiên bản = 1 |
| 12 | u32 số entry |
| 16 | u64 offset chỉ mục |
| 24 | u64 số byte chỉ mục |
| 32 | 20 byte SHA1 chỉ mục |
| 52 | 12 byte dự phòng = 0 |

Payload bắt đầu sau header 64 byte; mỗi tài nguyên canh offset theo 8 byte. Chỉ mục ở cuối file, entry sắp tăng theo tên UTF-8. Mỗi entry gồm u16 độ dài tên, u16 flags=0, u64 offset payload, u64 độ dài payload, SHA1 20 byte, rồi tên UTF-8. Manifest build giữ thêm SHA256 của từng tài nguyên gốc và cả PAK.

Reader giới hạn 10.000 entry, chỉ mục 2 MiB và file nhỏ hơn 2 GiB cho khả năng seek của nền tảng. Kiểm tra magic/version/checksum, UTF-8, tên nguy hiểm, thứ tự/duplicate, phần dư, vùng chồng và mọi offset/length. Không đọc toàn bộ payload khi khởi động.

`AssetStream` là QIODevice seekable chỉ nhìn thấy vùng entry của mình, có EOF riêng và vị trí độc lập. Substream từ một offset trong DAT giúp QImageReader đọc PNG như một file bắt đầu ở offset 0. Cache GPU/CPU và luật gameplay giữ như trước.

Nhạc là ngoại lệ có chủ ý: codec Phonon/Symbian đọc tên file, nên chỉ bài cần phát được materialize ra cache bằng khối 64 KiB, kiểm tra hash, đổi tên sau khi ghi thành công. Không bung ảnh/map hoặc cả PAK. Cache không nằm trong RecordStore và không phải tiến độ.

## Build/kiểm tra

```powershell
python client/symbian/offline/indexed_pak.py --assets D:/gunny/e6-native/work/offline/assets --output D:/gunny/e6-native/work/offline/game.pak
python client/symbian/offline/indexed_pak.py --assets D:/gunny/e6-native/work/offline/assets --output D:/gunny/e6-native/work/offline/game.pak --verify
python client/symbian/offline/check_pak.py --work-dir D:/gunny/e6-native/work/pak-check --pak D:/gunny/e6-native/work/offline/game.pak --qmake D:/gunny/e6-native/sdk/Desktop/Qt/4.8.1/mingw/bin/qmake.exe --make D:/gunny/e6-native/sdk/mingw/bin/mingw32-make.exe
```

Kết quả: 3.330 tài nguyên khớp byte, 15.083 kiểm tra reader/cache/biên đọc đạt. Bộ game đọc PAK đã chạy qua các màn offline và 39 map PvP + 6 ải phó bản trên GPU PC. SISX được build/ký riêng có PAK thật trong payload; không chỉ đổi đuôi SIS cũ. Chưa thử cài trên E6 thật.

Tham khảo định dạng/cài đặt của SDK: [PKG files](https://cortex.p.gen.nz/nokia/symbian/S60%203rd%20Edition%20C%2B%2B%20Developer%27s%20Library%20v1.1/GUID-35228542-8C95-4849-A73F-2B4F082F0C44/html/SDL_93/doc_source/ToolsAndUtilities93/Installing-ref/PKG_format/index.html), [SIS v9 format](https://www.cryer.co.uk/file-types/s/sis/softwareinstallsis.pdf).
