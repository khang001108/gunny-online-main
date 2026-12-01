# Font bitmap Army2

Font lấy từ `D:/gunny/repo/Army2_v241_PC/Army2_v241_PC/Army2.exe`, phần ảnh gốc `res/font/fontT/tahoma_7.png`, `tahoma_7b_white.png` và `tahoma_8b.png`. Không chạy EXE và không dùng font cài trong JRE. Dữ liệu được đọc trực tiếp từ ZIP nhúng của chương trình.

- Chữ nhỏ, popup vàng/đen, tooltip và lời thoại NPC/Bot/Boss dùng Tahoma bitmap nét gốc, cao 11 pixel ở E72. Lời hướng dẫn nổi bật và chat dùng bản đậm; dòng chữ lớn dùng bản 14 pixel.
- Đủ dấu tiếng Việt viết hoa/thường; giữ bảng chỉ số 234 ký tự của Gunny. Chuỗi ký tự trong class Army2 PC bị lỗi UTF-8/CP1252: công cụ kiểm tra khôi phục đúng bằng phép mã hóa ngược; không dùng ký tự thay thế làm bảng chữ.
- E6 phóng đúng 2 lần bằng nearest-neighbor, không làm nhòe chữ. Asha dùng atlas 320×240 của E72.
- Đo chiều rộng, căn giữa, rút gọn tên, dòng chat và phân trang NPC dùng cùng thông số với glyph được vẽ. Chat vẫn giữ ba ô tin nhắn và vị trí avatar đã chỉnh; chỉ đổi cách căn chữ bên trong.
- Font được đóng gói sẵn và nạp trước bộ thường dùng. Trong khi vẽ không đổi màu/tạo ảnh glyph hoặc nạp lại từng chữ.
- Không sửa hoặc ghi đè bất kỳ PNG cũ nào. Khung, nút, tiêu đề và ảnh có chữ sẵn giữ nguyên; cả số sát thương/danh hiệu dựng từ ảnh cũng giữ nguyên.

Tái tạo tài nguyên:

```powershell
python -B client/tools/army_font_assets.py --source D:/gunny/repo/Army2_v241_PC/Army2_v241_PC/Army2.exe --seed public/downloads/Gunny-E72-2009-Online-7922.jar
```

Chỉ ghi `army-*.png` và `army-font.dat` vào `client/assets1`/`assets2`. `client/build.py` dùng các atlas có sẵn, không phụ thuộc EXE Army2 lúc build. Script đóng gói Asha hiện tại tự lấy các font mới từ E72.

Kiểm tra: `UiArmyFontCheck` đạt 177 kiểm tra trên từng JAR E72, E6 và Asha, gồm dấu tiếng Việt, phép đo/rút gọn/xuống dòng, popup, chat, NPC/Bot/Boss, màu đỏ Sulan và cache/RNG. `HudSpeechCheck` đạt trên cả ba bản, giữ vị trí bong bóng/emoji khi camera di chuyển. `verify_hud.py` xác nhận HUD V3 trong nguồn và hai JAR E72/E6 khớp nhau. Đối chiếu hash xác nhận tất cả tài nguyên cũ trong nguồn và trong ba JAR không đổi; mỗi JAR chỉ thêm 11 tài nguyên font.

Bài `UiCombatTitlesCheck` cũ chưa đạt: trên E72/E6, bài này yêu cầu vùng dưới trống khi bắn, trong khi bản HUD hiện tại của người dùng cố ý hiển thị lịch sử buff tại y=216. Trên Asha, bài này gọi bản đồ PNG nguyên khối không có trong bộ Lite dùng địa hình dạng dải. Không sửa HUD, đóng gói Lite hoặc bài kiểm tra cũ để ép đạt các yêu cầu đó.

Ảnh trước/sau ở `client/build/army-font-review`; dấu nguồn/hash ở `provenance.json`. Các phép kiểm tra vẽ dùng môi trường giả lập không có cửa sổ trên PC, chưa phải đo hiệu năng trên máy Nokia thật.
