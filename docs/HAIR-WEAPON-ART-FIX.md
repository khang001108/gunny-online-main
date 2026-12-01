# Sửa tóc mất búi/ngọn và đạn vũ khí mới — bản vá hình ảnh HF67

Đã xử lý trực tiếp repo và ghi đè3 bộ cài chuẩn7.9.22, giữ wireEpoch67. Không cần SQL mới hoặc thay backend cho bản vá hình ảnh này.

## Nguyên nhân và kết quả

Hiệp sĩ trẻ (nam27, hair70) có búi trong ảnh B của SRC; bộ xuất ảnh trước lấy đường dẫn A đầu tiên, vốn dành cho mũ cần che tóc. Đã rà toàn bộ59 kiểu đang bán/sử dụng trong catalog (32nam,27nữ), lấy B khi không có nón; khi đội nón dùng Property1 của nón theo BaseLayer/PlayerInfo trong SRC để chọn A/B, gồm cả nón/kẹp tóc không cần cắt tóc. Áp dụng ảnh đứng, shop, túi, avatar, POW, lobby/chat/ranking và các lớp nhân vật trong trận.

Ngoài chọn sai A/B,21 kiểu có ít nhất một tư thế B vượt khung crop78×87 cũ. Đã xuất đủ ô nguồn114×95 lên lớp48×48 có đệm, giữ nguyên tỉ lệ và gốc cơ thể32×40 (lệch8trái/4trên), không thu nhỏ đầu/nhân vật. Vẽ thường/lật hướng và ghép mặt dốc đều xử lý phần đệm. E72/E6/Asha có đúng19/27/9 tư thế cho từng kiểu; Asha không dùng nhầm dải19khung cho tóc nam nữa. Icon, ID, giá, sở hữu và chỉ số tóc giữ nguyên.

Đã đối chiếu10vũ khí mới ID10–19 bằng TemplateID trong bombconfig.xml, Common/Special và BombPartical trong BallList.xml. Các mã đạn/nổ trước đã đúng, nhưng bộ xuất lấy từng bitmap con của bullet MovieClip làm các khung liên tiếp: Kiếm Thánh BPOW chẳng hạn có3bitmap thành phần trong1khung, bị vẽ rời từng phần. Nay render toàn bộ MovieClip gốc bằng FFDec để ghép đúng hình, ánh sáng và transform, giữ thứ tự thời gian. Đã xuất lại đạn thường/BPOW, vệt bay và ảnh cầm đạn, cả pack gọn Asha. Nổ được render/kiểm tra đủ25tick từ đúng SRC; pixel khung nổ trước đã đúng nên giữ nguyên. Búa phá đá/Tên nỏ dùng chung nổ thường/BPOW theo BallList, không gán hiệu ứng khác nguồn.

Không đổi Battle, vật lý, vận tốc, sát thương, bán kính, chế độ BPOW, cơ chế chiến đấu, trang bị, kho đồ hoặc số liệu nhân vật. Toàn bộ backend/src giữ nguyên hash. Chỉ sửa chọn ảnh tóc, vẽ phần đệm và quy trình xuất tài nguyên.

## Kiểm tra

- UiHairWeaponArtCheck:6383kiểm tra E72(32MB),7327 E6(128MB),3687 Asha(16MB), chạy trên đúng JAR cuối. Gồm59kiểu, mọi tư thế/mirror, ghép mặt dốc, lựa chọn74nón, toàn bộ khung của10vũ khí ở cả2chế độ, và không giải mã tài nguyên trong vòng vẽ.
- UiWeaponCombatCheck:4026kiểm tra cho mỗi320×240/640×480, gồm lobby/snapshot thật, giới tính và bộ dùng chung. HudSpeechCheck cả2cỡ và fingerprint HUD/class đều đạt.
- Hồi quy tóc nam:2234 backend +149UI; tóc nữ100UI, gồm mua đúng giá, sở hữu/lưu RMS, rèn, dữ liệu server. Cập nhật fixture test để biết6bộ mới đã dùng chung từHF67.
- CRC toàn bộ JAR hợp lệ; tất cả tài nguyên ngoài tóc và pack/fallback10vũ khí mới giữ nguyên. Mỗi JAR cập nhật213tài nguyên hình ảnh, thêm177biến thể tóc đội nón cần thiết. Mọi ảnh icon tóc và vũ khí, các vũ khí cũ0–9, font và UI khác giữ nguyên. Downloads vẫn đúng8file chuẩn;6SHA256 khớp2manifest.

Đo/kiểm tra trên giả lập, chưa đo trên điện thoại Nokia thật. Chi tiết [verification](../client/build/art-fix-review/verification.json), [nguồn tóc và SHA256](../client/source-assets/hair-art/manifest.json), [đối chiếu mã vũ khí](../client/build/art-fix-review/weapon-audit.json).

## Ảnh

- [Hiệp sĩ trẻ đủ búi trong shop](../client/build/art-fix-review/e6/hiep-si-tre-full-bun-2.png)
- [Tóc nữ đầy đủ](../client/build/art-fix-review/e6/female-full-hair-2.png)
- [Đạn trước/sau và nổ của10vũ khí](../client/build/art-fix-review/weapons-before-after.png)
- Toàn bộ59tóc: [trang1](../client/build/art-fix-review/hair-source-ab-1.png), [trang2](../client/build/art-fix-review/hair-source-ab-2.png), [trang3](../client/build/art-fix-review/hair-source-ab-3.png), [trang4](../client/build/art-fix-review/hair-source-ab-4.png), [trang5](../client/build/art-fix-review/hair-source-ab-5.png). Cặp trái/phải là Ađội nón/Bđầy đủ, không phải hai kiểu tóc khác nhau.
