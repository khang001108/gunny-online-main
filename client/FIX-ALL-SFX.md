# Gunny 7.9.23 — Đồng bộ toàn bộ bộ hiệu ứng đang có (Java)

Bản ghi đè tích lũy từ `Gunny_7.9.23_fix_dong_bo_am_thanh_tran_dau.zip`. Giải nén vào gốc repo. Không thay đổi server, database, giao thức, nhạc nền các map hoặc SISX.

## Tài nguyên
- Giữ nguyên 58 hiệu ứng đã cân bằng trong bản chiến đấu. Thêm 9 hiệu ứng ngoài trận: 008, 014, 040, 047, 048, 063, 064, 150, 158. Lấy từ `am-thanh-src(1).zip` / `wav/` gốc; không tái nén file MP3 cũ. Mục tiêu RMS -16 đến -19 dBFS tùy nhóm; đỉnh WAV không vượt -2 dBFS. Cắt tối đa 360 ms đệm yên lặng, giữ khoảng 20 ms trước onset nếu phát hiện được. Xem `audio-sync-measurements.csv`.
- Tổng 67 asset ID theo namespace sfx/wfx (21 sfx + 46 wfx), 134 file định dạng WAV PCM mono 16 kHz và MP3 mono 32 kbps. Cả assets1 và assets2 giống nhau theo byte. Không gán thêm SoundXXX chưa rõ chức năng; một số tài nguyên có sẵn (014, 047...) không có trigger hiện tại và vẫn không tự phát lại.
- Nhạc nền và nhạc kết quả khi bật BGM giữ pack hiện tại. 063/064 dạng SFX được dùng khi tắt BGM.

## Logic
- TTL: UI/lật thẻ 300 ms, chat/tham gia phòng 450 ms, intro/kết quả 600 ms. Không phát lại âm thanh cũ sau thời điểm này. Gộp sự kiện trùng trong 80 ms cho nhóm UI/social; giữ TTL và ưu tiên chiến đấu trước đó.
- Khi chuyển màn hình, loại bỏ cue cũ đang chờ hoặc đang prefetch; giữ cue bấm mới qua điều hướng trong giới hạn TTL. Loading, trận đấu và phát lại là một scene để không xóa cue chiến đấu trong luồng chuyển mode nội bộ.
- Không buộc chat chờ toàn bộ âm vào phòng: giữ onset tối thiểu 120 ms rồi ưu tiên thông báo nếu còn đúng thời điểm. UI có thể ngắt đuôi hiệu ứng presentation cũ; trận đấu vẫn được ưu tiên. Bỏ cue chạm khi màn hình kết quả chưa cho thao tác. Không phát lại fallback thắng/thua chỉ vì tắt nhạc sau khi nhạc kết quả đã bắt đầu.
- Một SFX decoder, vẫn giữ fallback codec, không thêm mixer nặng. Trên máy không mixing, các cue UI có thể tạm ngắt nhạc; một số hiệu ứng nhỏ bị bỏ khi xung đột với cue quan trọng hoặc driver chậm.

## Kiểm tra thực hiện
- PASS WeaponSoundCheck (76 ánh xạ + fallback + plane + props)
- PASS BattleAudioPolicyCheck (15)
- PASS CombatAudioWorkerCheck
- PASS PresentationAudioWorkerCheck (join/chat, chuyển scene, prefetch cũ, TTL)
- PASS MapSoundCheck (10054) trên MMAPI mock desktop.
- PASS parse 4 file Java thay đổi; giải mã 134 file WAV/MP3 bằng ffmpeg, so sánh assets1/assets2.
- Chưa build JAR bằng SDK CLDC/preverify và chưa chạy trên Nokia thật. Không bảo đảm mọi hiệu ứng đồng thời đều phát đủ trên driver chỉ có một decoder. Nếu repo local mới hơn snapshot đã gửi, merge các thay đổi trước khi ghi đè.
