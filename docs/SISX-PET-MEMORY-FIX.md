# SISX: bộ nhớ ảnh, hiệu ứng và âm thanh pet

Người chơi báo E6 lag cả đại sảnh, lag nặng khi vào trận/hiệu ứng, mở Pet đôi khi thoát và có lần điện thoại treo phải tháo pin. Bài smoke cũ gọi System.gc sau mỗi thao tác nên không đủ chứng minh việc chơi liên tục an toàn.

## Thay đổi

- Ảnh tạo bằng RGB/cắt ghép chiếm native heap, trong khi Java chỉ thấy handle nhỏ. Thêm ngưỡng thu hồi theo 2 MiB ảnh native hoặc 96 handle mới; kiểm tra cả khi tạo ảnh ngoài paint và sau mỗi frame. Chờ finalizer chỉ ở ngoài khóa paint để tránh chặn finalizer đang giải phóng ảnh.
- Cache texture E6 giới hạn 8 MiB thay vì 16 MiB. Giữ nguyên pixel, màu và số khung hình.
- SISX tải trước những hành động của pet có trong trận vào file raw. Chuẩn bị và tải lên GPU đúng hình chữ nhật từng frame, không đưa toàn atlas lớn lên cho một frame nhỏ. Ngân sách raw pet là 48 MiB E6 / 16 MiB E72 trên ổ lưu trữ, không phải ngân sách ảnh giải nén giữ trong RAM. JAR giữ ngân sách cũ.
- Pet có tiếng nhúng giữ tiếng gốc. Pet không có tiếng riêng dùng WAV đánh/buff/hồi phục có sẵn trong game; không khẳng định đó là tiếng riêng PC của từng pet. Tiếng đạn/va chạm vẫn theo BallList.
- Hai player hiệu ứng MMF tái sử dụng sample đang mở khi phù hợp. Sau khi hiệu ứng khởi tạo, phát lại, kết thúc hoặc đổi mức âm lượng, đặt lại mức nhạc đã chọn để tránh giữ mức hiệu ứng làm mức nhạc. Firmware điện thoại thật vẫn cần kiểm tra lại; giả lập không chứng minh độc lập âm lượng trên mọi máy.

## Kiểm tra

- NativeAdaptersCheck tạo/bỏ 1.024 ảnh RGB 128×128 (tổng 64 MiB native) mà không chèn GC riêng trong vòng lặp. Kiểm tra phần ảnh giữ lại dưới 4 MiB qua từng nhóm; dùng cơ chế thu hồi thật của bản chơi.
- Có chế độ `check_pure_arm.py --pet-audit`: 31 màn hình thường, 81 lựa chọn pet (27 dòng × Lv1/40/60), một trận có pet được bind từ hồ sơ và một lần dùng kỹ năng: tổng 114 ảnh. Chuỗi lựa chọn pet không gọi System.gc riêng trong bộ kiểm tra. Hồ sơ thử được đặt đúng cấp 70 và bỏ hướng dẫn NPC; có kiểm tra Pet UI sẵn sàng/đã nạp icon, tránh chụp nhầm phần hướng dẫn hoặc bảng khóa cấp 25.
- PetSoundCheck trên JAR mới: 324 trường hợp trỏ tới WAV RIFF thật. Battle 216 và UI 8.127 kiểm tra qua lại trên JAR E6 mới.
- Bản E6 đầu có ngưỡng thu hồi đã qua smoke 31 màn hình và kiểm tra 64 MiB churn; log `client/build/sisx-memory-e6-smoke.log`. Đây chưa phải bằng chứng điện thoại thật hết treo hoặc đạt FPS cụ thể.

## Kết quả cuối trên ARM/EKA2L1

- E6: PASS 114 ảnh, 81 lựa chọn/tiến hóa, bind pet từ hồ sơ, kích hoạt kỹ năng, lưu/thoát kernel 0. Log `client/build/sisx-memory-e6-final-audit.log`, hồ sơ disposable `D:/gunny/e6-native/work/eka-debug/emulator/data/drives/e/data/GunnyOffline/pure-20261219-174216`.
- E72: PASS cùng 114 ảnh, thoát kernel 0. Log `client/build/sisx-memory-e72-final-audit.log`, hồ sơ `D:/gunny/e6-native/work/eka-debug/emulator/data/drives/rm-632/e/data/GunnyOfflineE72/pure-20261219-174632`.
- Sau bài churn 64 MiB, cả hai báo 64 KiB pixel native và 4 image handle. Sau chuỗi Pet UI, E6 báo 4.650 KiB pixel / 432 handle, E72 2.769 KiB / 463 handle. Đây không phải tổng RAM toàn tiến trình hoặc toàn điện thoại.
- Kiểm tra dịch vụ native E6 biên dịch từ code audio mới: PASS MP3 + PCM WAV đồng thời, callback/âm lượng/đường dẫn, timer, file và TCP. Chạy với volume 0: `client/build/sisx-memory-audio-probe.log`. Không suy diễn từ kiểm tra im lặng thành xác nhận mức nghe 50%/100% trên firmware thật.
- Không có lỗi PAK/raw/GPU trong hai log thử cuối. Các phép thử này không thay cho kiểm tra E6/E72 thật; chưa cam kết FPS hoặc khẳng định loại bỏ mọi nguyên nhân treo.

SQL và gameplay không thay đổi trong lần sửa này. Không yêu cầu người chơi xóa hồ sơ hay cài lại dữ liệu tài khoản.

Bộ cài cuối đã đối chiếu thành công cả ba JAR và hai SISX với mã nguồn hiện tại: `client/build/sisx-memory-final-parity.log` và `client/build/releases/release-parity.json`. E6 SISX 597.917.916 byte, E72 SISX 203.968.792 byte, nằm trong `client/build/releases`; ZIP chuẩn và SHA256SUMS đã cập nhật. Chưa push hoặc triển khai server thật.

## Đính chính bộ kiểm tra tiến hóa (20/12)

Bộ kiểm tra ngày 19/12 gán PetScreen.data bằng trạng thái tạm, nhưng draw() lại nạp trạng thái tài khoản. Vì vậy 81 lần chọn đã chạy UI, chưa chứng minh các mốc Lv40/60 được giữ trên màn hình. Bộ kiểm tra hiện đã chuyển sang PetLocal thật trong hồ sơ disposable; đặt kỹ năng hợp lệ Lv60 và validate trước lưu, bấm xem đòn đánh thực để kiểm tra âm thanh. Kết quả mới ghi ở PET-ATTACK-AUDIO.md, không dùng kết quả cũ để khẳng định phủ đủ các tiến hóa.
