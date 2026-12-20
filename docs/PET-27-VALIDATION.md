# 27 pet: dữ liệu, tài nguyên và kiểm chứng

## Nội dung trong mã hiện tại

- 27 dòng pet, 199 mẫu PC (sao/hình thái), 65 movie nguồn; chỉ mục 0–3 và dữ liệu pet cũ giữ nguyên.
- 380 mã kỹ năng, 178 icon kỹ năng gốc. Mở kỹ năng/cấp tối đa 60; EXP 1–50 giữ nguyên, 51–60 lấy bảng nguồn có cùng 50 mốc đầu.
- Các trạng thái đứng/đi/đánh/tiến hóa/đói/hiệu ứng có trong từng movie được giữ dưới dạng atlas riêng. Chỉ nạp movie và các hành động cần dùng, cache có giới hạn.
- 24 loại đạn nguồn, 22 movie va chạm và 47 movie hiệu ứng kỹ năng/element được trích từ SWF gốc.
- 24/65 movie có WAV nhúng; 41 movie nguồn không có âm thanh nhúng được giữ im lặng, không chế thêm tiếng giả. Âm thanh đạn/va chạm theo BallList vẫn riêng. Hai WAV Sound154/Sound152 được trích từ audio.swf.
- 89 vật phẩm: 7 thức ăn, Linh Lộ Đơn, 81 trang bị chia 3 ô. Dùng chung cho 27 dòng theo cấp trang bị; không tự nhận có thêm vật phẩm mà catalog không chứa.
- State v3: 27 pet, 1.248 byte (đọc được catalog cũ 980/1.232 byte); đọc được save v1/v2, ghi projection v2 240 byte cho client cũ. SQL master chấp nhận cả hai envelope, không reset tài khoản/ví/pet.
- TCP kind 5 cho pet đầy đủ, ID kỹ năng 16 bit, trạng thái tạm và sát thương chờ đồng bộ. Kind 1/3/4 giữ cấu trúc cũ và ẩn pet không hỗ trợ.
- Sát thương trực tiếp của kỹ năng chờ hết animation; đòn pet thường chờ hết animation trước chuyển lượt. Dữ liệu chờ được ghi trong snapshot, chỉ giải quyết một lần.

## Kiểm tra đã chạy

- FullPetStateCheck: 5.845 kiểm tra (27 sở hữu, cấp/chỉ số/kỹ năng, migration và wire >255).
- FullPetCoverageCheck: thực thi thành công 164/164 handler kỹ năng chủ động trong điều kiện hợp lệ. Đây là kiểm tra dispatch/điều kiện, không phải chứng nhận mọi tổ hợp chiến đấu đúng PC.
- FullPetBattleCheck: 216 kiểm tra animation/sát thương trì hoãn, không đánh hai lần, xuyên giáp, chí mạng, shield, Nộ, lượt phụ, lượng hồi HP/MP và hút máu.
- PetSystemCheck: 1.266 kiểm tra hồi quy 4 pet cổ điển; vòng kỹ năng cổ điển giới hạn ID <100, kỹ năng mới có suite điều kiện riêng.
- PetTcpCheck 31; FullPetTcpCheck 65 (TCP thật: cả 27 pet, đăng nhập, lưu tài khoản, projection không làm mất pet mới).
- PetSqlCheck 15; SingleSqlCheck 45; CatalogSqlCheck 1.727.
- FullPetUiCheck: 8.127 kiểm tra trên mỗi E72, E6 và 640×360; 27 màn hình pet và biên/atlas tất cả 65 movie.
- ARM thuần E6 và E72: 31 màn hình mỗi bản, lưu hồ sơ, kiểm tra hình/cache và thoát kernel sạch. Đây là EKA2L1, không phải xác nhận FPS trên điện thoại thật.

## Phạm vi chưa thể gọi là bản sao PC đầy đủ 100%

Tài nguyên và cây kỹ năng đã đủ 27 dòng, nhưng 380 mô tả không đồng nghĩa 380 cơ chế đã được chứng minh. Bản source 4.1 thiếu handler; đối chiếu thêm source 12.5 tìm được 429/542 liên kết element, còn 113 element không có ánh xạ source chắc chắn. Các kỹ năng phức tạp dùng adapter trong PetSpecialSkills; nhiều tương tác bị động/ma công/ma kháng cần đối chiếu thêm với server PC tương ứng. Không nên công bố toàn bộ cơ chế như PC đã hoàn tất.

Bốn dòng biến thể Kind 19/20/22/23 không có cây riêng trong XML hiện có: dùng cây Kiến/Gà/Đấu Sĩ/Mầm Xanh tương ứng, nhưng hình và tăng trưởng riêng. Giá trang bị/pet là cân bằng mobile, không khẳng định giá PC. Ngân sách năng lượng/lượt của mobile khác hệ tốc độ PC. Nộ Rồng Băng dùng adapter 1 điểm/lần khi nguồn không cung cấp chi phí riêng. Không tự tạo cơ chế tiến sao 4→5 nếu thiếu công thức nguồn.

## Nguồn và tái tạo

Dữ liệu giữ trong `client/source-assets/pets/reference` và `full`. Nguồn ảnh/SWF: https://gunny.vcdn.vn/; mã đối chiếu: https://github.com/ThaiDat202/Gunny12.5/tree/d022650fdca96a04d310c737cb9dff7ad7e1db08; EXP đầy đủ: https://github.com/tohru48/DDT-6600/blob/c6212049519ffac3249db2bac9c4f5b655179d99/Request/petlevelinfo.xml.

1. `python client/tools/fetch_full_pet_assets.py`
2. `python client/tools/full_pet_catalog.py`
3. `python client/tools/fetch_full_pet_balls.py`
4. `python client/tools/full_pet_animation_assets.py --ffdec <ffdec.jar> --workers 2`
5. `python client/tools/pack_full_pet_atlases.py`
6. `python client/tools/full_pet_projectiles.py` và `python client/tools/full_pet_fx.py`; đường dẫn FFDec hiện đặt trong công cụ, các manifest giữ đường dẫn gốc.
7. `python client/tools/source_pet_effects.py`
8. `python client/tools/full_pet_support_assets.py` (WAV cần export sound từ các movie và audio-original.swf theo audio-links.json).
9. `python client/build_all.py --target all`

Các file Java/atlas đã sinh đều nằm trong repo; build thường không cần tải lại nguồn hay chạy FFDec. SQL để chủ server tự upload: chỉ `supabase/GUNNY-ALL.sql`. Chưa triển khai lên server thật.

Bộ đóng gói SDK 32 bit mặc định không đủ không gian địa chỉ cho PAK E6 ~596 MB. Packager tạo bản sao công cụ trong workspace với cờ PE LARGE_ADDRESS_AWARE; không sửa SDK gốc, dữ liệu bộ cài hay thao tác ký. Bộ cài vẫn được SDK ký và kiểm tra.

Với PAK lớn, PKG dùng NOCOMPRESS vì nội dung PNG/âm thanh đã nén; tránh thêm bản sao giải nén khổng lồ trong công cụ SIS cũ. Tùy chọn chuẩn được mô tả trong [tài liệu Symbian](https://docs.huihoo.com/symbian/s60-5th-edition-cpp-developers-library-v2.1/GUID-35228542-8C95-4849-A73F-2B4F082F0C44/sdk/doc_source/ToolsAndUtilities94/Installing/HowToSimple.guide.html).

Túi/Shop trang bị chia 4 trang 5×5 bằng mũi tên gốc, phím điều hướng chuyển trang theo lựa chọn. Giữ nguyên 22 chỉ mục đầu của dữ liệu cũ; 63 trang bị và 4 thức ăn thêm sau. SQL chấp nhận v3 980/1.232/1.248 byte và projection v2 240 byte.

Cho ăn tăng nhiều cấp dùng chuỗi thay thế kỹ năng đầy đủ, đã kiểm tra cả 27 dòng từ Lv1→60. Thức ăn có độ vui vẻ dưới 1% hiển thị phần thập phân. Trang bị cuối catalog và thức ăn bổ sung đã được kiểm tra mua/mặc/cho ăn qua TCP thật; projection cũ không làm tháo trang bị mới trên server.

Client cũ nhận chỉ số thật nhưng ẩn pet/hành động mới không hỗ trợ; mã kỹ năng mới không bị cắt xuống 8 bit, trạng thái chờ không tham chiếu actor bị ẩn. Kiểm tra projection mới/cũ qua codec và TCP đã qua.

Gói full-pet dùng HP và thông số buff 32 bit, kiểm tra boss 400.000 HP / buff −200.000 HP và +40.000 công. Client cũ không nhận phần mở rộng pet trên NPC, giữ nguyên HP boss từ snapshot gốc.

Sát thương trực tiếp, đòn diện rộng và sát thương theo thời gian của pet đều tôn trọng trạng thái bất tử/protected của boss. Có kiểm tra riêng để không mở đường bỏ qua cơ chế phó bản.

Đã sửa bộ đọc tham số C#: bool mặc định false không nhận nhầm giá trị true từ nhánh switch khác. Hồi 800/1.000 HP và các chỉ số phẳng không bị nhân nhầm thành phần trăm. Hút máu hồi 30% sát thương thực, chặn POW hai chiều; hồi máu khi bị đánh dùng xác suất và HP tối đa của nạn nhân. Khế ước 579 hồi 20 MP mỗi lượt trong 3 lượt. Đạn Thỏ 1263–1265 giữ 120/150/180% và xóa Nộ theo XML gốc, không dùng hiệu ứng AoE khác của ID được tái sử dụng ở source mới hơn.

Lần kiểm tra cuối: JAR mới E6/E72/640×360 đều qua FullPetUiCheck 8.127 kiểm tra; JAR E6 qua State 5.845, Battle 216 và Coverage 164/164. SQL master qua SingleSqlCheck 45, CatalogSqlCheck 1.727 và PetSqlCheck 15. TCP qua hai bộ 31/65. Kiểm tra parser tham số nguồn và công cụ đóng gói lớn đều qua 2/2.

ARM E6 của lần build cuối qua 31 màn hình, lưu hồ sơ và thoát kernel 0. Log sinh lại được: `client/build/pet27-native-e6-completed.log`; hồ sơ kiểm tra `D:/gunny/e6-native/work/eka-debug/emulator/data/drives/e/data/GunnyOffline/pure-20261219-165501`.

ARM E72 của cùng lần build qua 31 màn hình, lưu hồ sơ và thoát kernel 0: `client/build/pet27-native-e72-completed.log`; hồ sơ `D:/gunny/e6-native/work/eka-debug/emulator/data/drives/rm-632/e/data/GunnyOfflineE72/pure-20261219-165806`. Hai bản kiểm tra không có lỗi PAK/raw/GPU trong log. Đây vẫn là giả lập, chưa chứng minh tốc độ/âm thanh/bàn phím trên E6 hoặc E72 thật.

Build toàn bộ kết thúc thành công: `client/build/pet27-completed-release.log`, `client/build/releases/release-parity.json`. Ba JAR cùng 341 class hiện hành; E6/E72 SISX, ZIP và mã Java/native khớp receipt. SISX E6 597.914.684 byte, E72 203.966.040 byte; file chuẩn ở `client/build/releases`. Chưa push Git hoặc triển khai server thật.
