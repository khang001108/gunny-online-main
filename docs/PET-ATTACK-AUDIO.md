# Tiếng tấn công của pet

Phạm vi: âm thanh, không sửa hình ảnh, sát thương hoặc cơ chế lượt.

## Lỗi và thay đổi

- Nút xem pet đánh trong PetScreen gọi trực tiếp PetPcCatalog.ATTACK_AUDIO. Các dòng mới chủ yếu có giá trị 0, nên bấm không phát tiếng dù bộ phát trong trận đã có fallback. Đổi sang cùng PetFullSounds.event(species, level) dùng trong trận.
- Mã tiếng 600 trở lên trước đây rơi vào ưu tiên mặc định 1, trong khi bốn pet đầu có ưu tiên 7. JAR một decoder có thể bỏ những tiếng này khi nhạc đang chạy. Cho toàn bộ miền âm thanh pet 600–699 cùng ưu tiên 7.
- Giữ nguyên 24 movie có tiếng nhúng gốc và mã 170–173 của bốn pet cổ điển.
- Với 41 movie không có dữ liệu âm thanh, gán 19 cue riêng cho 19 dòng chưa có tiếng; bốn dòng biến thể còn lại giữ sample nhúng của nguồn. Cue mới 624–642 giữ cùng tiếng qua tiến hóa.
- Mẫu mới là lựa chọn từ âm thanh đã có trong src, không phải lời khẳng định mỗi mẫu là tiếng pet gốc PC. Bảng đầy đủ có symbol, SHA256 và thời lượng tại `client/source-assets/pets/full/attack-sound-links.json`.
- MapSound của JAR (cả single/parallel) và SISX cùng phân giải cue mới sang file WFX hiện có. Không nhân đôi WAV hoặc tăng số player/cache; PAK không thêm byte âm thanh. Các sửa quản lý RAM và âm lượng của bản trước được giữ lại.

## Tái tạo và kiểm tra

`python client/tools/pet_attack_audio.py` cập nhật bảng cue và manifest, chạy lại không thay kết quả. `full_pet_support_assets.py --part audio` gọi cùng bước sau khi tạo sample gốc.

- PetSoundCheck: 324 đường dẫn WAV RIFF thật, 19 cue/source riêng, nhất quán qua Lv1/40/50/60, giữ tiếng bốn pet đầu, ưu tiên phát ngang nhau.
- PetAudioWorkerCheck: phát qua worker thật với MMAPI mock cho 27 pet ở cả single decoder và mixer giới hạn.
- CombatAudioWorkerCheck, ParallelAudioWorkerCheck và BattleAudioPolicyCheck: qua hồi quy thứ tự/giới hạn/cleanup/fallback.
- ARM pet-audit được bổ sung bấm trực tiếp vào vùng xem pet đánh ở 81 lượt chọn pet/tiến hóa; kiểm tra log cả 19 cue được phân giải đúng WAV gốc, không có lỗi thiếu/open sample. Kết quả bộ cài cuối sẽ ghi thêm sau khi chạy.

Không coi kiểm tra mock/giả lập là xác nhận chất lượng nghe hoặc âm lượng trên điện thoại thật.

## Kiểm tra bộ cài 20/12

JAR E6/E72 mới: PetSoundCheck 324 trường hợp và PetAudioWorkerCheck 27 pet qua cả hai chế độ phát đều PASS. UI trang sức và pet cũng được kiểm tra trên JAR đóng gói, không dùng lớp production từ thư mục debug.

ARM E6: PASS 114 ảnh, 81 lựa chọn thực ở Lv1/40/60 và bấm xem đánh; đủ 19 cue mới trỏ đúng WAV, bind pet vào trận/dùng kỹ năng, thoát kernel 0. Log client/build/pet-jewelry-e6-arm.log. Hồ sơ disposable pure-20261220-072511.

ARM E72: PASS cùng 114 ảnh và 81 lựa chọn/tiến hóa, đủ 19 cue, dùng kỹ năng trong trận và thoát kernel 0. Log client/build/pet-jewelry-e72-arm.log, hồ sơ disposable pure-20261220-072927. Cả năm bộ cài đã qua release-parity cuối.
