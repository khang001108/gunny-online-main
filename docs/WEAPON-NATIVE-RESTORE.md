# Khôi phục ảnh vũ khí phóng to từ SRC

Áp dụng trực tiếp cho E6/E72. Bảy món có chỉnh scale trong cấu hình Weapon Studio hiện tại: Tủ thuốc (2), Sấm sét (9), Búa phá đá (10), Tên nỏ (11), Túi vũ khí (13), Bazooka (17), Búa Minotaure (19).

Ảnh cầm được dựng lại từ bitmap gốc của SWF hoặc `image/arm/*/1/0/show.png`. Xoay ở độ phân giải nguồn, sau đó thu về kích thước đích một lần. Không phóng lại ảnh nhỏ đã xử lý. Giữ đủ các tư thế, kích thước logic, vị trí tay và phạm vi ảnh đã căn trong repo. Các khung bay, vệt và nổ ngoài phần BPOW Minotaure giữ nguyên pixel.

Sửa vùng vẽ lớp bàn tay ở lần đầu: dùng đúng bounds nhỏ như các lần lấy từ cache, tránh vùng rỗng toàn thân thành mảng đen che nhân vật/vũ khí trên bộ vẽ MIDP.

`client/config/Weapon-Native-Held.json` lưu phép biến đổi từ SRC cho từng tư thế, bao gồm hash nguồn. Chạy lại không cần suy đoán hoặc căn tay lại. Lần nhập đầu có đối chiếu hình ảnh để tìm hướng nguồn; các ảnh trước/sau đã được kiểm tra trực quan.

## BPOW Minotaure

Đối chiếu `Tank.Request/bombconfig.xml`: TemplateID 7027 có Common 661, Special 671. `BallList.xml` chỉ định nổ 671 cho BPOW. Tài nguyên gốc gồm:

- `blastout671.swf / bullet671`: quả lửa hồng có ba khung trong MovieClip con. Parent chỉ có một khung, nên cách xuất trước làm đứng hình. Nay xuất đầy đủ ba khung, mỗi khung đủ 16 hướng.
- `blastout671.swf / shootMovie671`: hiệu ứng chém và lửa tím lúc ra đòn. Nạp trước cùng vũ khí, phát theo thời gian attackTicks đang có. Chỉ hiện khi đạn/nổ xác nhận powered; bao gồm người chơi khác và AI. Đòn thường, đóng băng và bay không kích hoạt.
- `bullet671.swf / blastOutMovie671`: vụ nổ hiện đầu quỷ Minotaure. Xuất ở độ phân giải SRC đầy đủ, tăng phạm vi hình BPOW từ ô 96 lên 128 để nhìn rõ đầu quỷ. Giữ 25 tick và toàn bộ quy tắc va chạm/sát thương/bán kính.

Quả cầu hồng là đạn BPOW thật trong SRC; không thay thành một chiếc búa bay khác nguồn. Không sửa Battle, backend, vật lý, sát thương hoặc giao thức trong lần sửa này.

## Tái tạo và build

Từ gốc repo, dùng Python có Pillow và Java/FFDec hiện có:

```powershell
python -B client/tools/weapon_native_held.py --resource D:/gunny/Resource
python -B client/tools/weapon_minotaure_assets.py --resource D:/gunny/Resource --ffdec D:/gunny/GunnyNokia/tools/ffdec/ffdec.jar
python -B client/build.py --tools D:/gunny/GunnyNokia/tools
```

Build thường dùng ảnh đã dựng sẵn, không cần SRC trên máy người build. ZIP chuẩn `e6.zip`/`e72.zip` được ghi đè; JAR/JAD rời vẫn để chạy tại máy, không đưa vào Git. Không cần SQL.

## Kiểm tra

- Chạy trên JAR cuối: UiWeaponNativeArtCheck đạt 5.037 kiểm tra ở mỗi E72 32 MB/E6 128 MB; mọi vùng atlas, tư thế, lật hướng, ba khung đạn BPOW, vệt chém, kích hoạt theo metadata và cache đều đạt. Khung bàn tay đầu giống hệt khung lấy từ cache.
- UiHairWeaponArtCheck đạt 6.911 kiểm tra E72 và 7.855 E6, giữ các sửa tóc trước đó.
- Đối chiếu từng pixel: các section ngoài phạm vi sửa không đổi; mọi khung cầm giữ nguyên kích thước và offset. Tái tạo ảnh lần hai cho kết quả byte giống hệt.
- Kiểm tra trên bộ vẽ MIDP/giả lập, chưa đo trên điện thoại thật. Ảnh kiểm tra sinh lại trong `client/build/weapon-native-review`; báo cáo nguồn tại `client/source-assets/weapon-combat/`.
