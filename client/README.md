# Client Java ME

Build cả JAR và SISX E6/E72 bằng `client/Build.bat`; chạy riêng Java bằng `--target jar`, riêng SISX bằng `--target sisx`. Nguồn native đầy đủ và script đóng Indexed PAK nằm trong `symbian/offline/`. Xem [BUILD.md](BUILD.md) để chuẩn bị công cụ và lấy bộ cài ở `build/releases/`.

## E72 thiếu RAM ngay lúc mở game

Không nạp HUD, bản đồ mẫu, đạn/vệt đạn của toàn bộ vũ khí hoặc ảnh tạo nhân vật trước màn hình âm thanh. Giữ số liệu font và hồ sơ; atlas chữ, ảnh màn hình và ảnh chiến đấu được nạp lúc cần. HUD nạp trong Loading; fallback đạn/vệt chỉ nạp cho vũ khí/NPC có mặt, gồm vệt Tà Thần dùng ID 0/5/8. Rời trận giải phóng cache này; vào trận sau nạp lại. Không đổi kích thước, hình ảnh, vật lý hay giao thức.

`ColdStartMemoryCheck` chạy trên JAR E72 với `-Xmx8m`, E6 với `-Xmx32m`, kiểm tra màn hình đầu tiên, intro, tạo nhân vật, đại sảnh, đăng nhập, dữ liệu hồ sơ và 20 lần pause/resume. Đây là heap Java giả lập trên máy tính, không phải số RAM yêu cầu đã đo trên Nokia. Xem `../docs/STARTUP-MEMORY-E72.md`.

## Intro mở game và kiểm tra đạo cụ ném

Sau khi chọn bật/tắt âm thanh, game phát lại logo `intro-logo` và hiệu ứng mờ dần gốc khoảng 2,1 giây trước khi vào luồng Offline hiện tại. Khôi phục đường chuyển trạng thái bị bỏ qua; không thay ảnh hoặc cơ chế đăng nhập. Quay lại MIDlet đang mở không phát lại intro. `UiStartupIntroCheck` kiểm tra ảnh thực tế, bàn phím/chạm, bật/tắt nhạc, chặn vào game trước intro và resume trên E72/E6.

HF81 đã đồng bộ máy bay, đạn băng, Nguyên tử và bốn Thiên sứ sang bảng lực, trọng lực và gió của vũ khí đang cầm. Các đạo cụ ném khóa ghép buff hai chiều và đổi vũ khí đến lượt sau; phím bắn ném đúng vật đã chọn. Luyện tập tự do mở từ NPC được cả khi yêu cầu tải nhiệm vụ chạy nền. Bốn hộp đạo cụ/đá/tài lộc/thời trang dùng artwork gốc riêng; hộp thưởng được phân trang cùng các ô phần thưởng, không còn dòng chữ tràn mép dưới. Xem `../docs/HF81-throws-practice.md` về nguồn ảnh và kiểm tra. Cập nhật cả backend và client HF81, không cần SQL.

## Xác nhận nhận thưởng Online

`questclaim3` có phần kết quả receipt cuối phản hồi: `0x52` và boolean cho biết giao dịch vừa được áp dụng hay đã nhận trước đó. Client chỉ báo nhận quà mới khi server xác nhận; phản hồi từ server cũ thiếu phần này hiện thông báo trung tính. Trạng thái Online vẫn lấy theo tài khoản trên server, không dùng RMS máy để quyết định trả thưởng. Điểm danh đồng thời lấy kết quả từ giao dịch đã lưu thay vì trạng thái trước giao dịch. Cần cập nhật backend và client, không đổi SQL.

`QuestClaimReceiptCheck` kiểm tra retry, khác phiên bản giao thức, nhiều yêu cầu đồng thời và đổi ngày thật trên server. `QuestReinstallFixture` + `QuestReinstallUiCheck` chạy TCP thật với hai JVM/RMS sạch: E6 nhận 10 nhiệm vụ rồi E72 đăng nhập cùng tài khoản, so sánh ví/túi quà và gửi lại phiếu cũ. Đây là kiểm tra local; chưa xác nhận tài khoản người báo đã thực sự được cộng quà lặp trên production.

## Gán phím · 7.9.23

Bản sửa bảng xếp hạng: đọc ID nguyên bộ theo `GarmentCatalog` (gồm bộ 10–15 dùng chung nam/nữ), thay giới hạn cũ 0–9. Lỗi dữ liệu trong phản hồi bảng xếp hạng chỉ đóng bảng và báo thử lại; không hủy phiên TCP hoặc hồ sơ đang đăng nhập. `RankingLoginFixture` + `RankingLoginUiCheck` kiểm tra bằng TCP thật với đủ 32 tổ hợp giới tính/nguyên bộ và phản hồi lỗi, không cần đổi SQL.

Thiết lập → Gán phím mở bảng vàng ngay trên Canvas, có danh sách phân trang, chọn bằng phím hoặc chạm. Chọn một chức năng để mở popup nhận phím thô từ bàn phím/tay cầm qua giả lập; Esc hoặc nút Hủy bỏ lần gán. Mục trùng phím đã gán riêng bị từ chối. Nút Mặc định khôi phục toàn bộ. Giữ nguyên định dạng RMS `gunny-keybindings` phiên bản 1 nên cấu hình cũ vẫn được nạp.

Modal nhận phím trước các phím tắt gameplay, không truyền bấm/nhả vào trận bên dưới; chờ nhả phím OK dùng mở popup trước khi nhận phím mới. Khung vàng và nút dùng artwork có sẵn, bố cục vừa E72/E6 và bản 640×360 dùng tại máy. Kiểm tra bằng `KeyBindingsUiCheck` trên ba độ phân giải.

## Đạn và hiệu ứng nổ thường / Bpow trên E72

Tám vũ khí đang mở dùng đúng cặp Common/Special trong tài nguyên gốc: Lựu đạn 101/111, Pháo 161/171, Tủ thuốc 341/351, Lu gạch 381/391, Tủ lạnh 321/331, Phi tiêu 121/131, Giỏ đồ 401/411, Sấm sét 141/151. Tủ lạnh bắn thường dùng TV; khi Bpow dùng tủ lạnh. VIP Thương Cổ dùng Bpow pike2 `492`, nổ thường/Bpow `481`/`491`; giữ nguyên giáo thường 32 hướng và điểm cầm hiện tại. Bpow Thương Cổ dùng cùng nhịp quay với Bpow Tủ lạnh (16 hướng, 10 bước tuổi đạn mỗi hướng).

`WeaponCombatArt` dùng 16 hướng đạn, giữ các frame động của điện/kéo, vệt bay theo chế độ bắn và 25 mốc hiệu ứng nổ. Ảnh được xoay, cắt và đóng gói sẵn trong `assets1/weapon-combat-*.dat` (E72) / `assets2` (E6); chỉ giải mã vũ khí có mặt lúc Loading và trước khi đổi vũ khí. Trong lúc vẽ đạn/nổ không đọc file, xoay ảnh hoặc tạo ảnh mới. Các atlas được giải phóng khi rời trận.

Source `Battle.java` của client và server giữ cờ Bpow từ viên đạn sang vụ nổ. Snapshot dùng bit cao còn trống của byte bán kính hiệu ứng, giữ nguyên độ dài gói và phần bán kính thấp; client cũ không dùng bán kính hiệu ứng để tính sát thương. Cần cập nhật cả backend và JAR để người xem online nhận đúng nổ Bpow. Sát thương, đào đất, quỹ đạo và nhịp mô phỏng giữ nguyên.

Nguồn và SHA256 nằm trong `source-assets/weapon-combat/manifest.json`. Sinh lại tài nguyên:

```powershell
python client/tools/weapon_combat_assets.py --resource D:/gunny/Resource --ffdec D:/gunny/GunnyNokia/tools/ffdec/ffdec.jar
```

Sinh riêng Thương Cổ bằng cách thêm `--weapons 8`; các pack khác được giữ nguyên.

Kiểm tra: `backend/tests/WeaponCombatCheck.java`, `backend/tests/ProjectileSpinHF46Check.java` và `client/tests/UiWeaponCombatCheck.java` (MicroEmulator 320×240 / 640×480), gồm bắn thường/Bpow, toàn bộ frame, đổi vũ khí, nhiều đạn/nổ, cache và snapshot online.

Mã nguồn client được lấy từ `D:/gunny/GunnyNokia/src` để có thể sửa và build ngay trong repo này. Không đưa thư viện build hoặc tài nguyên trùng lặp vào Git; tài nguyên được giữ từ các JAR phát hành hiện có.

Trong màn hình đăng nhập/đăng ký, chọn **Máy chủ**:

- **4G / mạng khác:** `socket://gunnyjava.xubi.org:22123`.
- **Wi-Fi cùng Pi:** `socket://192.168.1.127:22123`.

Có thể sửa cả hai địa chỉ. Chọn mạng rồi bấm **Lưu**. Địa chỉ được lưu trên điện thoại và được ưu tiên hơn mặc định trong JAD khi mở lại game. **Trở về** bỏ các thay đổi chưa lưu. Hai địa chỉ mặc định cũ ở cổng 22122 được chuyển sang 22123.

Cài lại bộ cài mới để có màn hình này; chỉ thay JAD không cập nhật được giao diện trong JAR. Hệ điều hành điện thoại có thể hỏi có giữ dữ liệu ứng dụng khi cập nhật.

## Dung luyện đá và dịch chuyển cường hóa

Thứ tự ba tab dọc bên trái là Cường hóa, Dịch chuyển, Dung luyện; hai tab chưa chọn chìm dưới viền vàng của bảng; chỉ tab đang chọn mở thông sang bảng thao tác và túi 5×5 bên phải, giữ nguyên cỡ icon và phân trang 25 món. Hai bảng cùng rộng 136 điểm, cao bằng nhau và phủ kín lòng khung, ba tab nằm ở mép trái. Cường hóa dùng nền đỏ và viền vàng strengthBG, nút StrengthBtn từ store.swf; bố trí riêng hai ô, tỷ lệ và bùa; Dung luyện khôi phục nguyên vùng đen và mũi tên xuống trong FusionBG: bốn ô nguyên liệu trên, ô thành phẩm dưới căn đúng giữa vùng đen, icon căn trong toàn bộ khung 45×44. Hàng dưới chỉ hiển thị số tiền cần cùng icon Ngưng Tụ và bùa; chạm tiền hoặc nhấn Q để chọn số lần, thông tin chi tiết/tỷ lệ hiện trong xác nhận. Nút Dung luyện nằm hàng dưới cùng; Dịch chuyển có hai ô trang bị, mũi tên hai chiều, chi phí và nút gốc. Nền và viền của Dung luyện lấy từ FusionBG màu cam, Dịch chuyển lấy từ transfBG màu xanh, áp dụng cho cả vùng thao tác và túi, không dùng lại viền Cường hóa. Ba tab là ảnh nguyên bản của store.swf. Nhấn `0` để chọn tab bằng phím lên/xuống rồi OK; `*`/`#` đổi mục nhanh, hoặc chạm tab. Mỗi độ phân giải có bố cục riêng. Popup Tiệm Rèn xuống dòng theo chiều rộng thực, căn trái với giãn dòng 13 điểm, nút tách khỏi nội dung; thông báo dài cuộn bằng phím lên/xuống hoặc chạm nửa trên/dưới. Ô nhập số lần giữ cỡ gốc và căn giữa cả trên màn 640×360.

- Dung luyện 4 đá cùng cấp: Lv1→2 100%, Lv2→3 90%, Lv3→4 75%, Lv4→5 60%. Mỗi lần bắt buộc 1 Ngưng Tụ; tùy chọn duy nhất bùa vàng 25%, cộng thẳng 25 điểm %, tối đa 100%. Thành công mất 4 đá, nhận 1 đá cấp kế; thất bại chỉ mất 2 đá. Ngưng Tụ, bùa đã chọn và phí 1.000 xu luôn tiêu hao. Ghép nhiều lần cần đủ 4 đá, một Ngưng Tụ và bùa (nếu chọn) cho từng lần; bảng kết quả ghi riêng thành công/thất bại.
- Shop Đạo cụ bán Ngưng Tụ 50 tiền mua sắm, bùa vàng Dung luyện 25% giá 200, vé đỏ Cường hóa 15% giá 150 và vé đỏ Cường hóa 25% giá 300. Vé đỏ nhân tỷ lệ gốc 1,15 hoặc 1,25 (40% thành 46% hoặc 50%); nhấn/chạm mục May để chuyển tắt → 15% → 25% → tắt. Ba loại có tồn kho riêng, không thay thế nhau. Bùa Dung luyện 5/10/15/20% cũ vẫn giữ nguyên tồn kho nhưng ngừng bán và sử dụng.
- Dịch chuyển 100%, phí 40.000 **xu vàng**. Chọn hai trang bị cùng loại, nguồn cao hơn nhận. Nguồn về +1; đích nhận cấp của nguồn, tiến độ của cả hai về 0. Không hoán đổi, cộng dồn, chuyển chỉ số gốc hoặc hoàn đá. Có bảng xác nhận; hỗ trợ vũ khí, áo, nón và kính.
- Online lưu Supabase bằng giao dịch và biên nhận chống trùng, kể cả gửi lại sau khi Admin đổi cấu hình. Offline lưu riêng trên máy, có nhật ký ghi nguyên khối xu/đá/cấp rèn/nguyên liệu để khôi phục sau khi tắt giữa chừng. Web Admin → Tiệm Rèn cho sửa bốn tỷ lệ, phí dung luyện và giá Ngưng Tụ/vé đỏ 15%/bùa vàng 25%; lưu có hiệu lực ngay, bền qua khởi động lại trong `forge.json` cạnh cấu hình cân bằng. Hai khóa giá bùa cũ 5/10% vẫn được giữ để đọc cấu hình cũ nhưng không còn hiện trong Admin. Offline dùng cấu hình mặc định hoặc cấu hình đã tải gần nhất khi Online. Giá đã đổi sẽ yêu cầu tải lại trước giao dịch mới.
- Cập nhật backend, chạy lại duy nhất `supabase/GUNNY-ALL.sql` rồi dùng bộ cài mới. Máy chủ cần `forgeexchange:3` để bán và sử dụng bùa mới. SQL nối thêm hai ô kho vào sau năm ô cũ; Offline đọc kho phiên bản 2 và ghi phiên bản 3. Không reset tiền hoặc tồn kho; biên nhận giao dịch cũ vẫn gửi lại an toàn.

Nền, tab, ô đặt đồ, mũi tên, nút hành động và icon lấy từ SRC PC, nguồn và SHA256 trong `source-assets/forge-pc/manifest.json`. Vé đỏ 15%/25% dùng toàn bộ `unfrightprop/symbol1`/`symbol3`; bùa vàng dùng toàn bộ `luckscroll`. `gunny-launcher` chỉ đóng gói chương trình mở game, không chứa các ảnh này. Nút Mua dùng bitmap 121 `asset.shop.BtnPurchase` từ `shop.swf`, có hình tiền và chữ Mua gốc, không chồng chữ runtime. Tạo lại bằng `python client/tools/forge_pc_assets.py`. Giữ nguyên tỷ lệ ảnh khi chuẩn bị từng độ phân giải, không vẽ lại hay cắt mất phần trăm trên vé. Icon trong các ô được bỏ lề trong suốt và căn theo vùng hình nhìn thấy, giữ tỷ lệ và không phóng to.

Kiểm tra: `ForgeExchangeCheck`, `ForgeWireCheck`, `ForgeExchangeSqlCheck.mjs`, `SingleSqlCheck.mjs`, `CatalogSqlCheck.mjs` và `ForgeWorkshopUiCheck` trên cả ba độ phân giải. Đây là bộ quy tắc thiết kế cho Gunny Java.

## Build bộ cài

Cần Java, Python và thư mục công cụ chứa `ecj.jar`, `proguard.jar` (6.2.2), `cldcapi11.jar`, `midpapi20.jar`:

```powershell
python client/build.py --tools D:/gunny/GunnyNokia/tools
```

Script biên dịch CLDC 1.1 / MIDP 2.0, preverify và cập nhật hai JAR/JAD 7.9.23 trong `public/downloads`. Cần giữ các bộ cài hiện tại làm nguồn tài nguyên khi build. `client/build` chỉ chứa file sinh ra.

## Kiểm thử màn hình và lưu cấu hình

Cần thêm `microemulator.jar`, `mmapi.jar` trong thư mục công cụ:

```powershell
javac --release 17 -encoding UTF-8 -cp 'public/downloads/Gunny-E6-Online-7923.jar;D:/gunny/GunnyNokia/tools/microemulator.jar' -d client/build/test client/tests/ServerSettingsCheck.java
java -Djava.awt.headless=true -cp 'client/build/test;public/downloads/Gunny-E72-2009-Online-7923.jar;D:/gunny/GunnyNokia/tools/microemulator.jar;D:/gunny/GunnyNokia/tools/mmapi.jar' ServerSettingsCheck 1
java -Djava.awt.headless=true -cp 'client/build/test;public/downloads/Gunny-E6-Online-7923.jar;D:/gunny/GunnyNokia/tools/microemulator.jar;D:/gunny/GunnyNokia/tools/mmapi.jar' ServerSettingsCheck 2
```

Cổng client 22123 là cổng bên ngoài của `gunny-xubi`. Cổng lắng nghe bên trong container có thể vẫn là 22122 nếu Docker ánh xạ `22123:22122/tcp`; thay đổi này không sửa cấu hình máy chủ đang chạy.

## Về phòng sau trận

Nhận đủ lượt sẽ mở cả bộ thẻ để xem thưởng; không cộng thêm vật phẩm từ các thẻ chưa chọn. Phó bản qua ải trung gian tiếp tục sang ải sau. Server xác nhận mọi phần thưởng và cập nhật HP theo cấp giống client.

Ảnh rèn gốc và ảnh thay thế nằm trong `client/assets1` / `client/assets2`; build chèn các ảnh này vào đúng bộ cài và loại hình đá cũ. Xem `client/ASSETS.json` cho nguồn tài nguyên.


## VIP / cánh

Chọn thẻ VIP trong Túi → OK để dùng. Vào Thời trang chọn cánh → OK để mặc/tháo; ô Cánh ở góc dưới bên trái cũng tháo bằng OK. Shop có tab VIP ngay sau Đạo cụ. Toàn bộ thay đổi chờ server xác nhận.

`Ui790Check` chạy bằng cách thay tên lớp test ở ví dụ trên. Kiểm tra thêm VIP, cánh, crash tên rỗng ở danh sách mời, Bpow và xoay khung hình khi màn hình dọc. Dọc 240×320/480×640 xoay toàn bộ khung game và ánh xạ lại vị trí chạm; màn ngang không cấp phát thêm ảnh đệm này.

Asset còn thiếu và nguồn ảnh: `client/VIP-ASSETS.json`. Source chỉ có badge VIP1–9, dùng chữ rõ cấp cho VIP10–12. Vòng 12 mức được phối từ 3 mẫu gốc; thẻ dùng ảnh vipcard/vippack gốc kèm nhãn cấp. Chưa có đủ bộ icon/animation riêng 12 cấp để tái hiện nguyên bản hoàn toàn.

## Tà Thần

Ba ải theo video người dùng: 20 lính bộ lạc (tối đa 6 lính cùng lúc, không bắt buộc hạ chiến sĩ), anh em Bulan, Sulan vàng → đỏ. Sau mỗi 2 lượt boss gọi bù lính vàng 3+1, đỏ 3+2; lính có lượt đánh, chọn cả cây đậu và nhân vật. Cần cập nhật cả server và JAR/JAD. Xem `../docs/TA-THAN-VIDEO.md`.

## Danh hiệu chiến đấu

Sáu danh hiệu dùng ảnh gốc SRC, server xét điều kiện cho PvP/phó bản/Bot và client hiện lần lượt mỗi ảnh 1,5 giây. Danh hiệu trượt từ phải sang trái và dừng ở giữa bên phải. Ẩn buff, đạo cụ, nút BPOW và khung góc/lực khi bắn hoặc lượt địch; đến lượt mình ngắm thì hiện lại, vẫn giữ HP/thể lực. Nạp sẵn cả bộ ảnh trước trận cho E72/E6; chí mạng luôn dùng số đỏ kể cả BPOW. Hạt nhân thần chưởng chỉ cần một đợt đủ 3 tia trúng cùng mục tiêu sau combo đã quy định. Cần dùng server và JAR mới cùng nhau. Chi tiết điều kiện, nguồn ảnh và kiểm tra: `../docs/COMBAT-TITLES.md`.

## Map phóng to 125% · HF47

Cả 12 map PvP/phó bản được phóng thật từ 480×264 lên 600×330. Nền và địa hình lớn hơn; giữ cỡ nhân vật, đạn, HUD và các hệ số sát thương/đường đạn. Va chạm, độ cứng, vị trí đứng, camera và bản đồ nhỏ cùng dùng kích thước mới. Không có phần nối thêm đất dưới đáy.

Dùng đồng bộ server HF47 và hai bộ cài tên chuẩn E72/E6. Client cũ HF46 bị chặn để tránh hiển thị và va chạm lệch nhau. `client/build.py` luôn ghi đè hai cặp JAR/JAD tên chuẩn và giữ một file SHA256; không tạo biến thể theo từng lần sửa. Nếu giả lập khóa file, build báo cần đóng file đó rồi chạy lại, không xuất thêm tên khác. Chi tiết nguồn ảnh, kiểm tra và build: `../docs/MAP-SCALE.md`.


### Chọn Offline / Online khi mở game

Game dùng nền sảnh hiện tại, hiện popup **Offline / Online**, mặc định chọn Offline. Lựa chọn này xuất hiện mỗi lần mở game; nếu đã bật **Tự đăng nhập**, có lưu mật khẩu và thông tin đăng nhập hợp lệ, game bỏ qua popup chọn chế độ và đăng nhập Online ngay. Đăng nhập lỗi vẫn cho sửa thông tin hoặc trở lại chọn Offline, không lặp lại yêu cầu tự động trong cùng lần mở game. Thiết lập âm thanh đã lưu vẫn được giữ trong menu Thiết lập.

Offline khôi phục túi, shop, rèn, sảnh đánh Bot, tổ đội local và hai ải Hang Kiến. Cần Lv15 để vào Hang Kiến; Bộ Lạc Tà Thần dùng chế độ Online. Tiền/EXP/trang bị Offline lưu trên máy và không được chuyển vào tài khoản Online. Từ sảnh Offline nhấn **O** để mở popup đăng nhập cũ. Đóng popup đăng nhập sẽ trở lại chọn chế độ; nút Offline trên popup cũng vào được chế độ local đầy đủ.

Kiểm tra luồng khởi động và Offline bằng `UiEntryCheck` ở hai cỡ E72/E6. SQL nhiệm vụ dùng `backend/tests/QuestSqlCheck.mjs` với PGlite; có thể chỉ định thư mục gói qua biến `PGLITE_MODULE`. File migration `supabase/GUNNY-ALL.sql` đã sửa điều kiện CASE có ngoặc và có thể chạy lại mà không mất tiến độ.
