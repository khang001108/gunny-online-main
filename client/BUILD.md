# Build JAR và SISX E6/E72

Nguồn để sửa game nằm trong repo. `src/` chứa gameplay và UI dùng chung; `symbian/offline/java/` là lớp nền tảng native; `symbian/offline/native/` chứa renderer C++, mạng, lưu dữ liệu, âm thanh và cache. Build native biên dịch nguồn dùng chung sang C, rồi build ARM bằng SBS/MMP trực tiếp và ký SISX không Qt, xuất Indexed PAK riêng trong ZIP của từng máy. E6 giữ tài nguyên 640×480 và GLES2; E72 giữ tài nguyên 320×240 và renderer CPU.

## Một lệnh build

Từ gốc repo trên Windows:

```bat
client\Build.bat
```

Hoặc bấm đúp `client/Build.bat`. Mặc định build Java trước, sau đó SISX E6 và E72 từ cùng nguồn hiện tại. Không đổi gameplay, ảnh, giao thức hay database. Có thể chạy riêng:

```bat
client\Build.bat --target jar
client\Build.bat --target sisx
client\Build.bat --target sisx --device e72
client\Build.bat --check
```

`--check` chỉ kiểm tra đầu vào, không tải hay build. Script kiểm tra công cụ trước khi build; bước nào lỗi sẽ dừng, không báo thành công hoặc gom bộ phát hành dở dang. Tắt giả lập đang giữ JAR trước khi build.

## Đầu ra

Tất cả bộ cài vừa build được gom vào **`client/build/releases/`**, có `SHA256SUMS.txt`:

| Nền tảng | Bộ cài |
| --- | --- |
| Java E6 | `e6.zip`, JAR/JAD E6 |
| Java E72 | `e72.zip`, JAR/JAD E72 |
| Java 640×360 tại máy | `640x360.zip`, JAR/JAD; trang tải vẫn tắt bản này |
| Symbian E6 | `GunnyE6Offline.sisx`, `e6-native-offline.zip` |
| Symbian E72 | `GunnyE72.sisx`, `e72-native.zip` |

Tên E6 còn chữ Offline để giữ tương thích bộ cài/UID cũ; cả hai SISX có Online và Offline. SISX mặc định không cần Qt Framework. ZIP E72 kèm PIPS và Standard C++ gốc dưới dạng bộ cài riêng tùy chọn, giúp giảm số hộp thoại khi cài SISX. Launcher hiện mã lỗi khi EXE không nạp được; xem launcher.log ở thư mục dữ liệu. Cài đè cùng ổ giữ save; không đổi UID hoặc đưa save vào bộ cài. Giải nén ZIP native đúng máy, cài SISX, sau đó chép thư mục data từ ZIP vào gốc ổ E: (hoặc ổ cài ứng dụng). Mở game lần đầu và chọn file game.pak. Có thể đổi đường dẫn bất kỳ lúc nào tại Thiết lập > Tính năng > Đường dẫn dữ liệu; mở lại game để áp dụng.

Java vẫn ghi đè ba ZIP chuẩn và SHA trong `public/downloads/` theo quy định repo. Bản native gốc còn ở `<native-workspace>/output/`. `client/build/`, SDK, PAK sinh ra, khóa ký và file cài rời không đưa vào Git. Không tự đăng bộ cài lên web, commit hoặc push.

## Công cụ trên máy hiện tại

Tự nhận `D:/gunny/GunnyNokia/tools` và `D:/gunny/e6-native` nếu đã có. Không cần chép source từ `output`; đó chỉ là kết quả build. Có thể đặt nơi khác:

```bat
client\Build.bat --tools D:\tools\java-me --workspace D:\tools\gunny-native
```

Hoặc dùng biến môi trường `GUNNY_JAVA_TOOLS`, `GUNNY_NATIVE_WORKSPACE`. Nếu chưa có workspace cũ, mặc định dùng `client/build/native`. Tên thư mục workspace nên không có dấu cách vì SDK Symbian cũ có giới hạn đường dẫn.

## Tải repo về máy khác

1. Cài Git LFS và lấy đủ tài nguyên: `git lfs pull`. Các ZIP chuẩn là đầu vào ảnh/âm thanh của game; file LFS pointer chưa tải không dùng để build được.
2. Cài JDK 17+, Python 3.10+ và 7-Zip; có Windows PowerShell. Thêm `java`, `javac`, Python vào PATH.
3. Đặt `ecj.jar`, `proguard.jar`, `cldcapi11.jar`, `midpapi20.jar` trong `client/tools/` hoặc truyền `--tools`. Đây là công cụ Java ME, không phải nguồn game. Không commit JAR vào repo.
4. Cài thư viện ảnh và chuẩn bị/build native:

```bat
python -m pip install -r client\symbian\offline\requirements.txt
client\Build.bat --prepare --tools D:\tools\java-me --workspace D:\tools\gunny-native
```

`--prepare` chỉ tải bộ công cụ còn thiếu. SDK E6 Qt 1.2.1 và SDK E72 Qt 1.1.2 lịch sử cần vài GB tải và nhiều GB trống để giải nén. Script kiểm tra checksum, đọc installer như dữ liệu, không chạy installer toàn máy. Không dùng Qt 5/6 thay SDK này. Nguồn/hash SDK lưu trong `symbian/offline/sdk.lock.json`; JCGO/TinyGC/GNU Classpath được khóa trong `toolchain.lock.json`. Các thư viện bên thứ ba được khôi phục bằng script, không nhét SDK/binary lớn vào Git.

Nếu đã có ba phần ZIP SDK E6 trong một folder, chuẩn bị offline từ cache:

```bat
python client\symbian\offline\prepare_build.py --workspace D:\tools\gunny-native --archives D:\cache\qt121 --sevenzip "C:\Program Files\7-Zip\7z.exe"
```

Lệnh này vẫn cần cache hoặc mạng cho AOT/SDK E72 nếu chúng chưa có. E72 dùng lại `downloads/QtSdk-Win-1.1.2.exe` đã kiểm tra checksum nếu có; các archive AOT giữ trong `downloads/`. Không phải tải lại sau mỗi lần sửa code.

Máy mới tạo cặp khóa/chứng thư ký thử riêng trong `<native-workspace>/keys/`. Cặp đã có luôn được giữ lại. Muốn ký bản cập nhật bằng đúng chứng thư cũ thì sao lưu và đặt lại **đúng cặp khóa cũ** ở máy mới; không đưa khóa vào Git hay ZIP phát hành.

Tạo chứng thư mới dùng OpenSSL đi kèm Git for Windows; nếu đặt OpenSSL chỗ khác, khai báo `GUNNY_OPENSSL` trỏ tới `openssl.exe`. Công cụ `makekeys` quá cũ không được dùng cho bước này.

## Build trực tiếp và kiểm tra native

`build.py` vẫn là lệnh build riêng Java; không phá lệnh/CI cũ:

```bat
python client\build.py --tools D:\tools\java-me
powershell -NoProfile -ExecutionPolicy Bypass -File client\symbian\offline\Build-Offline.ps1 -Device e6 -Platform desktop -Workspace D:\tools\gunny-native
python client\symbian\offline\check_online.py --workspace D:\tools\gunny-native
python deploy\check_repository.py
```

Chi tiết renderer, bộ nhớ, kiểm tra gameplay và bài test PC: [symbian/offline/README.md](symbian/offline/README.md). Test Online dùng tài khoản dùng một lần trên backend cục bộ, không đụng tài khoản/database thật.

## Kiểm tra đồng bộ các bản

Build mặc định chỉ báo `BUILD OK` sau khi kiểm tra đủ ba JAR và hai SISX: mã Java trong JAR phải trùng bản vừa biên dịch, tài nguyên phải đúng độ phân giải, mã nguồn ghi trong bộ cài phải khớp checkout hiện tại, ZIP và bản trong `releases/` phải cùng nội dung. Kết quả lưu ở `client/build/releases/release-parity.json`.

Có thể kiểm tra lại mà không build:

```bat
python client/check_release_parity.py --target all --workspace D:/gunny/e6-native
```

Các mục dùng chung gồm phím P, thoại bot và chuẩn bị chân dung POW khi Loading. Java ME giải mã atlas vũ khí trong lúc Loading; native bổ sung raw-frame cache và chuẩn bị texture/raster trong lớp nền tảng dùng chung cho cả E6 và E72. Không mang cache GLES hay ngân sách RAM của E6 sang Java/E72. Bản 640×360 vẫn được kiểm tra mã dùng chung và lưu nội bộ; trang tải vẫn tạm dừng bản này.

Kiểm tra P, cache POW/ảnh gốc và đủ 165 câu thoại trực tiếp trên cả ba JAR đã đóng gói (test không được nạp class game biên dịch riêng):

```bat
python client/tests/check_release_runtime.py --microemu D:/tools/java-me/microemulator.jar
```

## Build SISX nhanh hơn (cache theo nội dung)

Mặc định vẫn build đủ 5 bản. Khi test riêng native, chọn đúng máy để không build lại JAR hoặc máy còn lại:

```bat
client\Build.bat --target sisx --device e72
client\Build.bat --target sisx --device e6
client\Build.bat --target sisx --device e72 --no-cache
client\Build.bat --target sisx --device e72 --verbose
```

- Lần đầu tạo cache mới: phải chạy AOT/biên dịch như bình thường. Các lần tiếp theo tái sử dụng Java đã stage, C/H AOT và Indexed PAK khi hash đầu vào/đầu ra khớp; kiểm tra file thiếu, sửa hoặc hỏng sẽ tạo lại. Nếu đổi source Java, AOT vẫn phải chạy lại vì game được dịch thành C nguyên khối. Không thay đổi chất lượng ảnh/nhạc.
- Giữ timestamp của C/C++ và runtime không đổi để SBS/make có thể tái sử dụng object. Vẫn chạy qmake, compiler/linker, ký SISX, đóng ZIP, kiểm tra parity và hash theo quy trình chính thức. Không cam kết compiler cũ sẽ luôn build incremental.
- Cảnh báo đầy đủ nằm ở `<workspace>/work/offline-symbian/native-build.log` (E6) hoặc `offline-e72-symbian/native-build.log` (E72). Mặc định console tóm tắt; khi lỗi hiện 100 dòng cuối. `--verbose` hiện toàn bộ như trước. `--no-cache` buộc tạo lại tài nguyên/AOT, không xóa SDK, khóa ký hoặc dữ liệu người chơi; không phải lệnh xóa toàn bộ object SBS.
- Cache riêng theo workspace/thiết bị, không commit lên Git. Chạy tuần tự, không chạy hai build cùng workspace đồng thời. Kiểm thử cache trên máy phát triển: `python client/symbian/offline/tests/test_build_cache.py`.
