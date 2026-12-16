# Gunny 7.9.23 HF81 — cân bằng âm lượng và đồng bộ âm thanh trận đấu

Bản ZIP ghi đè tích lũy từ `Gunny_7.9.23_fix_mui_ten_huong_dan_N8.zip`. Giải nén ở gốc repo, ghi đè client rồi build JAR/JAD như cũ. Không sửa backend, giao thức hoặc database. Chỉ Java (E72/E6/N8/E7), chưa sửa SISX.

## Thay đổi
- Cân bằng RMS của 46 hiệu ứng vũ khí/máy bay/đạo cụ có projectile về mục tiêu -15 dBFS; 12 hiệu ứng hỗ trợ trong trận về -17/-20 dBFS. Giới hạn đỉnh PCM -2 dBFS bằng soft limiter, không thay mapping. Cắt khoảng đệm yên lặng ở đầu (0–210 ms) giữ khoảng 20 ms để tránh cắt mất onset. `audio-sync-measurements.csv` ghi mức đo từng asset trước/sau, thời lượng và số ms cắt. Cả assets1/assets2 nhận cùng WAV mono PCM 16-bit 16 kHz và MP3 mono 32 kbps giữ sample rate tương ứng của bản trước.
- `BattleAudioPolicy`: chọn cue chiến đấu trước âm thanh phụ; tiếng nổ đang chờ có thể hủy tiếng ném đã lỗi thời. Cửa sổ chờ 350 ms (ném), 450 ms (nổ); khi driver chuẩn bị quá lâu, bỏ cue đã hết hạn thay vì phát muộn. Gộp tiếng nổ cùng mã trong 65 ms. Tiếng ném mới có thể ngắt đuôi nổ cũ. Lấy thời lượng thực qua MMAPI khi có; ưu tiên codec đã phát thành công lần trước, không khởi động nhạc lại giữa hai cue đang chờ.
- `PhoneCanvas`: theo dõi từng bước animate online, không chỉ bước cuối; cập nhật âm đạo cụ khi popup mở; khởi tạo baseline khi vào trận; không phát lại số serial cũ do rollback/reconcile. Giữ mapping vũ khí, máy bay và đạo cụ, rung và các fix giao diện trước.
- `OnlineClient`: reset baseline khi chuẩn bị trận mới. Không thay wire format.

## Kiểm tra
- WeaponSoundCheck: PASS (76 ánh xạ + plane, props, fallback).
- BattleAudioPolicyCheck: PASS (15 kiểm tra).
- CombatAudioWorkerCheck: PASS (mô phỏng MMAPI prefetch chậm, ngắt đuôi nổ bằng lượt bắn mới, reset scene).
- MapSoundCheck: PASS (10054 kiểm tra) với API MMAPI giả lập trên desktop. Không phải SDK hay driver Nokia thực.
- Cú pháp các file Java sửa đã được parse; WAV/MP3 được giải mã kiểm tra.

Giới hạn: 1 SFX decoder để bảo vệ RAM/độ ổn định Nokia. Nhiều va chạm đồng thời vẫn có thể gộp/bỏ một số âm phụ, nhạc nền có thể ngắt trên máy không hỗ trợ mixing. Online snapshot bỏ qua frame trung gian hoặc rollback có thể bỏ lỡ cue; không thể cam kết đồng bộ tuyệt đối khi driver chậm. Chưa build CLDC/JAR/preverify đầy đủ hoặc kiểm thử trên thiết bị thật. Nếu dùng repo mới hơn snapshot đính kèm, đối chiếu các file nguồn đã thay đổi trước khi ghi đè.
