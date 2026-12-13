# Gunny E6 / E72 native — Online và Offline

EKA2L1 0.0.9 d45af36a0: đã khởi động và chạy các màn/trận Offline trên E6 RM-609 Belle và E72 dùng ROM E5 RM-632 FP2. ZIP kèm `Install-EKA2L1.ps1`; E72 có thêm bộ Qt FP2 để xử lý trường hợp trình cài của giả lập bỏ qua payload Qt. Xem [cách cài và kết quả kiểm tra](EKA2L1.md).

Lệnh build chung trong repo: `client/Build.bat` tạo cả JAR lẫn SISX E6/E72, gom bộ cài vào `client/build/releases/`. Xem [hướng dẫn chuẩn bị SDK, khóa ký và build trên máy khác](../../BUILD.md). Mã chỉnh sửa chính ở đây và `client/src/`; SDK, mã C sinh tự động và `output` là dữ liệu build, không phải bản source riêng phải chép vào repo.

Icon ứng dụng trong SISX dùng đúng `icon.png` của bản Java. Build chuyển nguyên pixel sang SVG Tiny rồi SDK tạo MIF, đăng ký trong launcher và đóng vào bộ cài. `package_offline.py` kiểm tra MIF trước khi đóng gói. Bản sửa tài khoản mới giữ nguyên sở hữu server khi tải nhiệm vụ (không tự thêm lựu đạn). Tài khoản mới vẫn mua món đầu miễn phí trong shop rồi tự trang bị. Kiểm tra Online cục bộ bắt đầu bằng hai tài khoản trống, mua/mặc/tháo/mặc lại vũ khí và tải lại nhiệm vụ trước khi đấu; không cấp vật phẩm hay đổi dữ liệu tài khoản thật.

Bản E6 giữ 640×480, Qt 4.7.4/GLES2; bản E72 dùng đúng tài nguyên 320×240, Qt 4.6.3 và renderer CPU, không phụ thuộc OpenGL. Cả hai có đầy đủ Offline và Online: nhấn **O** tại đại sảnh để đăng nhập bằng tài khoản game hiện có, nhấn O lần nữa để về nhân vật Offline riêng. Socket native dùng nguyên worker/giao thức TCP của client, không đổi backend/SQL.

E72: `D:/gunny/e6-native/output/GunnyE72.sisx`, ZIP `e72-native.zip`; PAK và tiến độ nằm tại `<ổ cài>:/data/GunnyOfflineE72`. ZIP kèm runtime S60 Qt 4.6.3 gốc. E6 vẫn giữ UID, tên ứng dụng, file SISX và thư mục cũ để cài đè không tạo nhân vật Offline mới. Tên file E6 còn chữ Offline vì tương thích bản đã cài; bản hiện tại có Online.

**Bộ cài E6: `GunnyE6Offline.sisx`, đã chứa Indexed PAK.** Cài SISX trên ổ E: hoặc C:; trình cài tự đặt `game.pak` vào `<ổ cài>:/data/GunnyOffline`. Mở game là đọc được data, không chép thư mục ảnh, không tải data qua mạng. Qt 4.7.4+ vẫn là thư viện hệ thống cần có; ZIP kèm runtime riêng cho máy thiếu Qt.

Bản này chạy bằng mã máy Symbian C/C++ và Qt 4.7.4/OpenGL ES 2.0. **Không dùng JVM, không mở JAR trên điện thoại; Offline không cần mạng.** Giữ bản Java đang phát hành riêng, không thay server hoặc database.

Luật và các màn offline hiện có được biên dịch trực tiếp từ `client/src` sang C bằng JCGO, rồi liên kết với phần vẽ, phím, tài nguyên, âm thanh và lưu dữ liệu viết bằng C++. Các lớp trong `java/javax/microedition` là cầu nối lúc biên dịch, không phải trình giả lập Java. Cách này giữ cả bot, phó bản, nhiệm vụ, shop, túi, rèn và các trạng thái chiến đấu của nguồn gốc.

## Phần đã đưa vào

- Intro/âm thanh đầu game, tạo nhân vật, đại sảnh, cài đặt và gán phím.
- Túi, mặc/thử trang phục, shop và giỏ mua số lượng; cường hóa, dịch chuyển, dung luyện.
- Nhiệm vụ, thành tích, quà và tiến độ offline; giữ các journal/receipt chống phát thưởng lại của nguồn Java.
- Phòng bot, đội bot, 39 map PvP, sáu ải Hang Kiến/Tà Thần và sân tập tự do.
- Vũ khí, POW, đạo cụ, thiên sứ, buff, đào đất, bản đồ và các hiệu ứng theo mã/dữ liệu gốc.
- Nhạc MP3 nằm trong PAK; bài đang dùng được chép theo từng đoạn sang cache nhỏ cho Phonon. Tone hiệu ứng dùng audio API native. Không giữ cả bài nhạc trong heap của phần luật chơi.

Phím và cảm ứng đi vào cùng các handler của game gốc. Trên PC: mũi tên, Enter, F1/F2 tương ứng điều hướng/OK/phím mềm; các phím chữ giữ như game. Trên E6 có ánh xạ Select/Context1/Context2.

## Tài nguyên và RAM

`game.pak` chứa 3.330 tài nguyên trích nguyên byte từ bộ E6 640×480, bao gồm ảnh, DAT và nhạc. Chỉ mục giữ tên, offset, chiều dài và checksum; runtime chỉ đọc chỉ mục vào RAM rồi seek theo tài nguyên cần dùng. Không lấy ảnh E72 phóng lên, không kéo giãn màn, không giảm màu hoặc độ phân giải. Xem [INDEXED-PAK.md](INDEXED-PAK.md) cho định dạng và kiểm tra.

Ảnh PNG/DAT đọc bằng `AssetStream` có giới hạn vùng, kể cả PNG nằm trong DAT. Không bung toàn bộ PAK khi chạy. Nhạc được cache từng bài để tương thích backend Symbian/Phonon dùng tên file; cache thường giữ hai bài, kiểm tra hash khi dùng lại và có thể xóa mà không mất tiến độ. `assets` rời chỉ còn là đầu vào build/đối chiếu trên PC.

Ảnh được mở bằng handle, đọc kích thước trước, giải mã khi cần. GPU dùng các ô tối đa 512×512 và ghép sprite thành batch, giữ nguyên pixel/transform/alpha. LRU texture giới hạn 16 MiB. Cache ảnh PNG CPU hướng tới 8 MiB; một ảnh đang giải mã có thể vượt mức này, và ảnh mutable đang được game giữ không bị bỏ. Đây **không phải** giới hạn RAM tổng. Heap của phần luật được giới hạn 16 MiB, heap ứng dụng Symbian tối đa 64 MiB, cấp theo nhu cầu.

Đã đăng ký riêng từng static GC root của mã được sinh. Không dựa vào thứ tự linker; nếu bỏ bước này, TinyGC có thể thu nhầm ảnh/font còn được dùng. Trình build luôn biên dịch lại `aot_bridge.c`, vì bộ quét phụ thuộc Qt4 bỏ sót các `.c` được include vào `Main.c`.

### Renderer `draw-stream-2`

Sau phản ánh E6 thật chậm cả đại sảnh và trận đấu, renderer được sửa để giảm tải mà giữ nguyên ảnh:

- Gom các lệnh vẽ thành stream có thứ tự, lọc state lặp; đọc pixel, tạo/hủy ảnh và upload RGB là điểm đồng bộ. Kết thúc paint luôn flush. Buffer cố định 64 KiB, không cấp phát theo từng glyph.
- Texture dùng khóa số theo handle và ô 512×512. Ảnh mutable cập nhật bằng `glTexSubImage2D` trên ô thực sự bị đổi; không tạo texture mới cho mỗi version của cả bản đồ.
- Cache tối đa 256 hình nguyên thủy/512 KiB pixel cho arc, roundrect, triangle và fallback text; không tạo/xóa/upload lại cùng hình mỗi khung. Giữ clipping và thứ tự lớp.
- Tái sử dụng vertex storage, attribute locations và trạng thái scissor. Không copy ảnh trung gian khi blit CPU không biến đổi. Không cấp depth/stencil/multisample buffer không sử dụng.
- Tái sử dụng vùng RGB/texture cho khung POW và portrait thay vì cấp/xóa mỗi lần `drawRGB`; pool tối đa 2 MiB/4 ảnh, bỏ sau khoảng 3 giây không dùng. Pixel và alpha giữ nguyên.
- Chỉ submit một frame theo một nhịp cập nhật gốc (thường 33 ms, đạn theo pacer gốc). Timer hẹn theo deadline sau khi vẽ; không vẽ khung trùng ở 60 Hz hoặc thêm chờ cố định sau frame chậm. Không đổi tốc độ mô phỏng, góc/lực, luật hoặc asset.

`<ổ cài>:/data/GunnyOffline/profile/performance.log` ghi revision/GPU, FPS, thời gian tick/paint/presentation, số native call/draw, số decode, byte upload và heap mỗi 3 giây. Log xoay khi vượt khoảng 256 KiB, không chứa thông tin đăng nhập. Số đo desktop không xác nhận FPS trên E6. Nếu E6 vẫn chậm, lấy log này thay vì suy đoán từ dung lượng PAK.

Đối chiếu ngày 11/12/2026 trên cùng route smoke desktop, cửa sổ 3 giây của mode 19: native call/frame giảm từ 927 xuống 25 (97,3%); byte upload giảm từ 91.845 xuống 3.464 KiB (96,2%). Đây là giảm lượng công việc của renderer; không phải mức tăng FPS đo trên điện thoại. Asset PAK vẫn giữ SHA256 `b385e0feac288b1df76fed7236a43bb2adfbb06c82b8bc6aab90cd5abe55b657`.

Smoke kiểm tra thêm rollover của buffer, hai target xen kẽ và read barrier; bài kiểm tra GPU đối chiếu 307.200 pixel với CPU qua tám transform, clipping vượt ô 512, primitive cache và cập nhật ảnh mutable. Các primitive đường chéo trong fixture tránh tọa độ nửa pixel vì rasterizer QPainter/Bresenham cũ có quy tắc làm tròn khác nhau tại điểm hòa.

## Thử trên PC: `test.bat`

Bấm `D:/gunny/test.bat` (hoặc `test.bat` ở gốc repo) để mở ngay bản native E6 trên PC. Không mở SISX/JAR bằng giả lập. Máy hiện tại dùng SDK/runtime đã chuẩn bị trong `D:/gunny/e6-native`; khi tải repo sang máy khác cần build desktop trước theo hướng dẫn bên dưới. Launcher không tải/cài thư viện hay thay đổi cài đặt CPU của máy.

```bat
test.bat
test.bat -Effects
test.bat -Effects -LegacyEffects
test.bat pc
test.bat e72
```

- Mặc định E6: cửa sổ 640×480 nguyên pixel, affinity một CPU logic, Job Object giới hạn Windows committed memory 256 MiB, nhịp game gốc khoảng 30 FPS. CPU ARM11 680 MHz và Broadcom BCM2727 trong bảng là thông số tham chiếu theo yêu cầu, **không được giả lập**. X86 một nhân vẫn khác ARM11; GPU thực vẫn là GPU PC. RAM tổng điện thoại không đồng nghĩa với heap ứng dụng; giới hạn Windows commit cũng không phải phép đo RAM trên Symbian. Native trên E6 vẫn giữ heap ứng dụng tối đa 64 MiB, heap luật 16 MiB và cache CPU/GPU 8/16 MiB.
- `-Effects`: tự chạy 400 frame với 1, 4, 8, 16 hiệu ứng nổ gốc, gồm Minotaure thường/POW và vũ khí 13/2. Không gây sát thương, không viết vào save chơi thường. `-LegacyEffects` chỉ dành cho bài này để đối chiếu đường vẽ atlas 512 cũ với cùng binary, giới hạn và workload.
- `pc`: cùng đồ họa E6, bỏ trần CPU/memory của launcher. `test.bat e72` đã hoạt động: 320×240 gốc, renderer CPU, một CPU logic và trần Windows commit 128 MiB. Không thu nhỏ E6; không coi tốc độ CPU PC là ARM11 600 MHz.
- `-Smoke -Audit` dành cho kiểm tra tự động toàn bộ màn/map. `-Seconds 5` mở rồi đóng bình thường sau 5 giây để kiểm tra launcher; bỏ tham số thì game chạy đến khi người chơi đóng.

Tiến độ chơi PC lưu riêng trong `work/pc-profiles/<device>`. Mỗi lần chạy có `logs/pc/<device>/<timestamp>/console.log`, `frames.csv`, `launch.json`, `summary.json`. Bảng cuối và title cửa sổ ghi FPS thực trên PC, thời gian paint, p95/p99, decode và upload. CSV đo paint/logic, không tự nhận là thời gian xử lý ARM/GPU điện thoại. Histogram percentile có bước 0,1 ms và trần 10 giây; maximum được giữ chính xác riêng. Mỗi lần kiểm tra có file save tách biệt; không sửa profile điện thoại.

### Cache frame nổ `impact-frames-3`

Trong staging native, `WeaponCombatArt.readPack` đăng ký đúng các region IMPACT thường/POW và nạp trước trong loading. GPU cache từng frame thay vì cả ô atlas 512 chứa nhiều sprite không dùng. Byte PNG gốc, crop, alpha, offset, thứ tự lớp và số frame không đổi. Ngân sách hiện tại CPU 8 MiB/GPU 16 MiB; nguồn Java thường và server không đổi. Nếu prewarm GPU chưa hoàn tất, runtime giữ đường tải frame khi cần thay vì làm hỏng trận đấu.

Đối chiếu PC ngày 12/12/2026, một CPU logic/trần commit 256 MiB, bỏ 25 frame đầu mỗi mức: ở 16 vụ nổ, đường cũ giải mã 111 lần và upload 159,445 MiB trong 75 frame tiếp theo; cache frame mới giải mã/upload 0 lần sau warmup. Đây là kiểm tra renderer trên PC, **không phải khẳng định FPS trên E6**. Test GPU so sánh pixel framebuffer trước/sau cache trên Minotaure thường/POW chồng alpha và transform, ngoài fixture 307.200 pixel có sẵn.

## Lưu tiến độ

Lưu trong `<ổ cài>:/data/GunnyOffline/profile`, tách khỏi PAK và dữ liệu của MIDlet Java đã cài. Cài đè SISX trên cùng ổ để cập nhật. Installer không sở hữu hay triển khai file trong `profile`, **giữ thư mục này**. Nếu đổi ổ, cần chuyển profile cũ sang ổ mới. Bộ phát hành không có save thử nghiệm hay khóa ký.

RecordStore native ghi file tạm, kiểm tra chiều dài/hash rồi đổi tên; có phục hồi `.bak` khi gián đoạn đổi tên. Các journal của nhiệm vụ, ví và rèn vẫn chạy trên lớp lưu này. Hiện chưa có công cụ nhập save riêng của Java ME sang native.

## Build và nguồn công cụ

Công cụ/output để ngoài Git tại `D:/gunny/e6-native`. Qt SDK 1.2.1 đã có ở `sdk`, gồm Qt desktop 4.8.1/MinGW và Qt Symbian 4.7.4/GCCE/SBS/Perl. Không dùng Qt 5/6 để thay SDK Symbian.

Từ gốc repo:

```powershell
# Khi cần khôi phục bộ AOT trên máy khác: tải đúng nguồn đã khóa phiên bản/hash.
python client/symbian/offline/bootstrap_tools.py --workspace D:/gunny/e6-native

# Có sẵn archive trong downloads thì có thể chuẩn bị hoàn toàn offline.
python client/symbian/offline/bootstrap_tools.py --workspace D:/gunny/e6-native --offline

# Build/cài thử trên PC.
./client/symbian/offline/Build-Offline.ps1 -Platform desktop -Launch

# Build ARM, SISX có PAK tích hợp, ký cục bộ và đóng ZIP.
./client/symbian/offline/Build-Offline.ps1 -Platform symbian
```

Script dùng `public/downloads/e6.zip` làm nguồn tài nguyên, đọc JAR nằm trong ZIP trực tiếp trên PC. Có thể truyền `-Seed <JAR/ZIP-E6>`; không đưa JAR lên máy E6. `--work-dir`, `--asset-dir`, `--jcgo`, `--tinygc`, `--qmake`, `--make` của `build_offline.py` cho phép đổi thư mục build.

`toolchain.lock.json` khóa commit JCGO/TinyGC, hash cây nguồn và hash GNU Classpath 0.93. `bootstrap_tools.py` tải/kiểm tra/biên dịch công cụ host, không đưa SDK hoặc output vào repo. Các giấy phép được giữ trong bộ ZIP.

Khóa/chứng thư ký thử nằm trong `<workspace>/keys`; `prepare_build.py` tạo cặp mới bằng OpenSSL khi chưa có và giữ nguyên cặp đã chuẩn bị. Không commit hoặc gửi private key. Bộ Qt SIS nguyên gốc từ SDK được kèm trong `runtime` để có thể cài khi máy chưa có Qt.

## E72 và kiểm tra Online

```powershell
client/symbian/offline/Build-Offline.ps1 -Device e72 -Platform desktop
client/symbian/offline/Build-Offline.ps1 -Device e72 -Platform symbian
python client/symbian/offline/check_online.py --workspace D:/gunny/e6-native
```

Cần chuẩn bị bộ công cụ E6 trước. Build E72 tự gọi `prepare_e72_sdk.py` để lấy SDK Qt 4.6.3 lịch sử, kiểm tra SHA256, đọc installer như dữ liệu và trích vào `sdk112`, không đè SDK E6. Lần đầu cần tải khoảng 1,8 GiB; có tải tiếp từng phần. Import Qt của E72 được giữ ở phiên bản 4.6.3, runtime khởi tạo `usrt2_2`, không dùng thư viện Anna. Theo [Qt](https://wiki.qt.io/Support_for_Symbian), S60 3rd Edition hỗ trợ Qt tới 4.6.3.

Ngân sách E72: heap ứng dụng tối đa 48 MiB, heap luật 12 MiB; ảnh nguồn và cache premultiplied riêng tối đa 4 MiB mỗi loại, không giảm pixel/alpha. Indexed PAK giữ tài nguyên gốc 320×240 và bổ sung ảnh cài đặt PC; hash/số mục hiện tại nằm trong manifest bộ cài.

Online giữ luồng nền, timeout/đóng socket hủy được, buffer vẽ riêng từng luồng và giữ tham chiếu ảnh đến khi submit. TinyGC dùng chung khóa với bộ lập lịch JCGO một mutator: trước khi nhường khóa, mỗi luồng lưu thanh ghi ARM và đầu stack; bộ thu gom quét cả hai dưới cùng khóa. Không cần RThread::Context hoặc tắt GC. Trình build kiểm tra đủ 15 cặp khóa của runtime, gồm Thread.start/sleep, finalizer và JNI. Test giữ một mảng trong luồng ngủ, thu gom ở luồng khác tám lần với 16 MiB cấp phát để kiểm tra tham chiếu còn sống; tiếp tục tạo/join 16 tác vụ để kiểm tra tái sử dụng. Symbian dùng tối đa tám pthread nền, tạo khi cần và tái sử dụng sau khi Java task đã kết thúc/gỡ GC root. Cách này tránh lỗi Open C khi đóng pthread trên EKA FP2; mỗi stack 256 KiB, không tạo thêm luồng vô hạn. Nhạc/prewarm GPU được đưa về luồng giao diện. Không thay luật combat hoặc giao thức mạng.

`check_online.py` dựng backend cục bộ với tài khoản dùng một lần, cho E6/E72 đăng nhập, tạo/vào phòng, sẵn sàng, bắn (backend xác nhận), rời trận và logout. Kiểm tra ví/tên Offline không bị thay đổi. Không kết nối Supabase hoặc tài khoản thật. Lượt kiểm tra 12/12/2026 đã qua; E72 cũng qua 1.213 kiểm tra adapter, fixture 76.800 pixel/alpha, 39 map PvP và 6 ải Offline. Chưa xác nhận SISX, mạng hoặc FPS trên máy thật.

## Output và kiểm tra

- `output/GunnyE6Offline.sisx`: ứng dụng, Indexed PAK, hướng dẫn và giấy phép trong một bộ cài ký thử.
- `output/e6-native-offline.zip`: SISX, hướng dẫn và Qt runtime offline riêng.
- `output/manifest-native.json`: hash nguồn Java/native, công cụ, SISX và PAK.
- `output/e6-native-offline.sha256`: hash ZIP/SISX.
- `work/offline/game.pak`: gói dữ liệu sinh từ tài nguyên gốc, được nhúng vào SISX; không cần chép file này riêng lên điện thoại.
- `work/offline`: EXE kiểm tra trên PC, ảnh/log; `work/offline-symbian/GunnyOffline-indexed.pkg`: danh sách file cài thực tế, không có profile.

`check_rules.py` đối chiếu trực tiếp output của JVM với mã máy, gồm bot bắn, 19 vũ khí thường/POW, sát thương, cấp độ, rèn, dịch chuyển và serialize nhiệm vụ. Lượt kiểm tra ngày 11/12/2026: **1.920.170 giá trị khớp**, digest `4eaf0053773b056d`.

Chạy EXE với `--pak <game.pak> --smoke <folder>` để kiểm tra các màn, lưu/mở record, tám phép biến đổi ảnh và clipping. `--audit` kèm `--smoke` chạy thêm toàn bộ 39 map PvP và sáu ải phó bản. `--assets <folder>` chỉ giữ cho đối chiếu tài nguyên rời trên PC. Đây là kiểm tra trên PC. **Chưa xác nhận cài SISX, audio, RAM tổng hay FPS trên E6 thật; không quy đổi FPS máy tính thành FPS E6.**

Nguyên mẫu physics lab trước đây vẫn ở `client/symbian/src` để tham khảo/đối chiếu, không phải entry point của bản Offline này.

## Phím và chuẩn bị tài nguyên trận đấu

Trên Symbian, điều khiển dùng scan code vật lý để tránh lớp nhập số của E6 đổi R thành 1. Khi nhập đăng nhập/chat/số lượng, game vẫn nhận văn bản do bàn phím hệ thống cung cấp. Mã đã nhấn được giữ đến lúc nhả phím, kể cả khi đổi cửa sổ nhập hoặc trạng thái Fn.

Trong trận, P mở/đóng bảng tạm dừng. Offline và luyện tập dừng mô phỏng; Online chỉ mở menu, trận trên máy chủ vẫn tiếp tục và việc nhả phím bắn vẫn được gửi bình thường.

Bản native chuẩn bị cả đạn, vệt đạn, tư thế cầm, vụ nổ thường/POW, đạo cụ và chân dung POW trong màn hình Loading. Các khung RGBA gốc được lưu vào một file tạm theo trận (tối đa 128 MiB trên ổ cài), đọc theo vị trí khi LRU loại ảnh khỏi RAM. File này được bỏ khi rời trận/thoát; không thuộc dữ liệu người chơi. Không đổi kích thước, màu, alpha hoặc số khung hình. Giữ ngân sách ảnh CPU 8 MiB / GPU 16 MiB trên E6; chỉ giữ ưu tiên tối đa 512 KiB texture nhỏ, để bản đồ và nhân vật vẫn có chỗ trong cache. E72 giữ ngân sách ảnh CPU và cache raster cũ.

Kiểm tra hồi quy: `tests/GameKeysCheck.cpp` kiểm tra scan code, Fn, chữ nhập và phím chức năng; `client/tests/BattlePauseKeyCheck.java` kiểm tra P offline/online/luyện tập và đang giữ bắn. Chế độ `--smoke` của native so sánh từng pixel ở cả tám nhóm animation vũ khí trước/sau chuẩn bị và sau khi cố ý xóa cache CPU/GPU; lần vẽ lại phải không giải mã PNG.

Chân dung POW nay dùng `client/src/PowPortraitCache.java` chung cho cả JAR và SISX; native không còn tạo một bản triển khai riêng khi staging. Cache giải phóng khi rời trận và kiểm tra lại ngoại hình trước khi tái sử dụng.

### Chuẩn bị trận và cài đặt (13/12/2026)

Loading chuẩn bị cả hai hướng của tư thế tay/animation cho từng nhân vật, các frame đạn/nổ/đạo cụ, chân dung BPOW, texture và thiết bị âm thanh. E6 dùng snapshot GLES2 cho zoom BPOW, lấy mẫu và bảng màu giữ nguyên phép tính số nguyên của Java; không cấp phát hai mảng RGB 640×480 hoặc xử lý RGB toàn màn hình mỗi frame zoom. Ngoài LRU texture 16 MiB, bộ zoom có ngân sách cố định khoảng 2.568 MiB; không áp dụng GLES cho E72. Kiểm tra đối chiếu 13 pha zoom/tối từng pixel và cutin thực trong smoke, không phải phép đo FPS trên máy thật.

Thiết lập có hai tab Tính năng/Âm thanh, dùng thanh kéo/nút chọn gốc `setting.swf` và `core.swf` (provenance tại `client/source-assets/settings-pc`). Nhạc và hiệu ứng âm thanh có mức riêng; mức hiệu ứng hình ảnh mặc định 100% giữ hình gốc. Voice/Mic chưa được hỗ trợ nên hiển thị vô hiệu. Đồng ý lưu, Hủy trả về trạng thái cũ. Tất cả JAR và hai SISX dùng chung mã UI này.

SISX E72 chứa nguyên các bộ cài Nokia Qt 4.6.3, PIPS/Open C/C++ có chữ ký gốc, theo điều kiện chỉ cài thành phần chưa có. Không đóng DLL Qt vào UID game hoặc đè Qt mới hơn. ZIP vẫn có runtime và hướng dẫn dự phòng; EKA2L1 có helper riêng vì giả lập có thể bỏ qua điều kiện runtime.

Danh sách prewarm có ranh giới riêng cho từng trận: chỉ ảnh tạo trong loading hoặc được trận hiện tại đăng ký lại được nạp trước. Không làm nóng lại frame/PNG của trận cũ chỉ vì native finalizer chưa giải phóng handle. Fixture giữ ảnh PNG cũ, xóa cache CPU/GPU và bắt đầu lượt chuẩn bị mới; bộ đếm giải mã phải giữ nguyên.
