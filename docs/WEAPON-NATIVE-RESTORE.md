# Khôi phục ảnh vũ khí phóng to từ SRC

E72 dùng ảnh dựng trực tiếp từ SRC cho toàn bộ 19 vũ khí đang hoạt động: đạn thường, BPOW, vệt bay và ảnh cầm ở cả hai chế độ. Kích thước đã zoom, góc xoay, frame và điểm đặt ảnh của Weapon Studio được giữ nguyên. E6 giữ bộ ảnh hiện tại, gồm ảnh cầm gốc của bảy món đã chỉnh scale: Tủ thuốc (2), Sấm sét (9), Búa phá đá (10), Tên nỏ (11), Túi vũ khí (13), Bazooka (17), Búa Minotaure (19).

Nguồn là MovieClip/bitmap của SWF hoặc `image/arm/*/1/0/show.png`. E72 lấy mẫu affine trực tiếp từ nguồn với alpha nhân trước, thu về kích thước vật lý cuối và làm rõ chi tiết nhỏ. Không phóng ảnh đạn 14px đã thu nhỏ thành đạn 25–50px. Vùng atlas và mọi bảng frame/offset GWC1 giữ nguyên byte, nên kích thước ảnh giải mã/RAM không tăng. Hiệu ứng nổ và giáo thường 32 hướng giữ nguyên pixel.

Sửa vùng vẽ lớp bàn tay ở lần đầu: dùng đúng bounds nhỏ như các lần lấy từ cache, tránh vùng rỗng toàn thân thành mảng đen che nhân vật/vũ khí trên bộ vẽ MIDP.

`client/config/Weapon-Native-Held.json` lưu phép biến đổi từ SRC cho từng tư thế, bao gồm hash nguồn. Chạy lại không cần suy đoán hoặc căn tay lại. Lần nhập đầu có đối chiếu hình ảnh để tìm hướng nguồn; các ảnh trước/sau đã được kiểm tra trực quan.

`client/config/Weapon-E72-Native.json` lưu riêng phép biến đổi E72 theo vùng atlas cho đạn/vệt/ảnh cầm, kèm hash SRC và bảng hình học đã căn. Script E72 kiểm tra hình học trước khi ghi; nếu đã thay đổi bố cục trong Studio, nhập lại bằng `--calibrate` trên bộ ảnh đã căn và kiểm tra ảnh trước/sau. Không dùng script cũ ghi đè lại phần E72 đã hoàn thiện.

## BPOW Minotaure

Đối chiếu `Tank.Request/bombconfig.xml`: TemplateID 7027 có Common 661, Special 671. `BallList.xml` chỉ định nổ 671 cho BPOW. Tài nguyên gốc gồm:

- `blastout671.swf / bullet671`: quả lửa hồng có ba khung trong MovieClip con. Parent chỉ có một khung, nên cách xuất trước làm đứng hình. Nay xuất đầy đủ ba khung, mỗi khung đủ 16 hướng.
- `blastout671.swf / shootMovie671`: hiệu ứng chém và lửa tím lúc ra đòn. Nạp trước cùng vũ khí, phát theo thời gian attackTicks đang có. Chỉ hiện khi đạn/nổ xác nhận powered; bao gồm người chơi khác và AI. Đòn thường, đóng băng và bay không kích hoạt.
- `bullet671.swf / blastOutMovie671`: vụ nổ hiện đầu quỷ Minotaure. Xuất ở độ phân giải SRC đầy đủ, tăng phạm vi hình BPOW từ ô 96 lên 128 để nhìn rõ đầu quỷ. Giữ 25 tick và toàn bộ quy tắc va chạm/sát thương/bán kính.

Quả cầu hồng là đạn BPOW thật trong SRC; không thay thành một chiếc búa bay khác nguồn. Không sửa Battle, backend, vật lý, sát thương hoặc giao thức trong lần sửa này.

## Tái tạo và build

Từ gốc repo, dùng Python có Pillow và Java/FFDec hiện có:

```powershell
python -B client/tools/weapon_e72_native.py --resource D:/gunny/Resource --ffdec D:/gunny/GunnyNokia/tools/ffdec/ffdec.jar
python -B client/build.py --tools D:/gunny/GunnyNokia/tools
```

Build thường dùng ảnh đã dựng sẵn, không cần SRC trên máy người build. ZIP chuẩn `e6.zip`/`e72.zip` được ghi đè; JAR/JAD rời vẫn để chạy tại máy, không đưa vào Git. Không cần SQL.

## Kiểm tra

- JAR E72 cuối: UiWeaponNativeArtCheck đạt 5.037 kiểm tra và UiHairWeaponArtCheck đạt 6.911 kiểm tra với heap 32 MB; mọi vùng atlas, tư thế, lật hướng, ba khung đạn BPOW, vệt chém và cache đều đạt.
- Chạy lặp bốn lần vào/rời trận, 3.200 khung vẽ trong các cảnh hai người, sáu vũ khí lớn và boss Sulan ở heap 32 MB. Tài nguyên trận cũ được thu hồi; không phát sinh tải lại pack vũ khí trong vòng vẽ.
- Bảng GWC1 và kích thước atlas của cả 19 pack E72 giữ nguyên; nổ và giáo thường giữ nguyên pixel. Tái tạo ảnh lần hai cho kết quả byte giống hệt.
- Bộ cài E72 chỉ thay 19 pack hình ảnh. Mọi class và tài nguyên khác trong JAR E72 giữ nguyên; JAR/JAD/ZIP E6 giữ nguyên byte. Không gộp hay ghi đè các chỉnh sửa gameplay đang có trong working tree.
- Kiểm tra trên bộ vẽ MIDP/giả lập, chưa đo trên điện thoại thật. Ảnh kiểm tra sinh lại trong `client/build/weapon-native-review`; báo cáo nguồn tại `client/source-assets/weapon-combat/`.
