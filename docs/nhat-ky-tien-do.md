# NHẬT KÝ TIẾN ĐỘ DỰ ÁN – ĐỀ TÀI 2 (AJP201)

| Giai đoạn / Bước | Nội dung thực hiện | Sản phẩm / Minh chứng | Trạng thái |
|---|---|---|---|
| **Giai đoạn 1** | Đọc 6 file slide Java (`chuong-01`..`06`) và ảnh chụp đề Đ02 (`main.pdf` trang 5–6), phân tích yêu cầu và kỹ thuật Java | `docs/phan-tich-de-tai.md` | Hoàn thành |
| **Giai đoạn 2** | Chia nhỏ thành 9 chức năng có thứ tự phụ thuộc rõ ràng và lập kế hoạch TDD | `docs/danh-sach-chuc-nang.md`, `docs/ke-hoach-trien-khai.md` | Hoàn thành |
| **Giai đoạn 3** | Thiết kế kiến trúc 5 tầng, phân rã chức năng, UML, tuần tự, lưu đồ lõi, thiết kế dữ liệu & kiểm tra yêu cầu | 6 tài liệu Mermaid trong `docs/so-do/` | Hoàn thành |
| **Giai đoạn 4** | Kiểm tra JDK 21.0.13.1, tạo cấu trúc package `vn.dau.cntt.diem.*`, `test/`, `data/`, `README.md` | Cấu trúc thư mục, `README.md` | Hoàn thành |
| **Giai đoạn 5 (`CN01`)** | Viết test trước -> xác nhận fail biên dịch -> cài đặt `SinhVien`, `HocPhan`, `Diem`, `HocLuc`, exceptions | `CN01Test`: 7/7 đạt | Hoàn thành |
| **Giai đoạn 5 (`CN02`)** | Viết test trước -> cài đặt `KhoDuLieuDiem` (`Map<String, List<Diem>>` + `ReentrantLock` theo lớp) | `CN02Test`: 4/4 đạt | Hoàn thành |
| **Giai đoạn 5 (`CN03`)** | Viết test trước -> cài đặt `NghiepVuDiem` (GPA, `HocLuc`, `groupingBy` + `averagingDouble`, Top 3) | `CN03Test`: 4/4 đạt | Hoàn thành |
| **Giai đoạn 5 (`CN04`)** | Viết test trước -> cài đặt cảnh báo học vụ 2 kỳ liên tiếp trả về `Optional<CanhBaoHocVu>` | `CN04Test`: 4/4 đạt | Hoàn thành |
| **Giai đoạn 5 (`CN05`)** | Viết test trước -> cài đặt `LuuTruTepService` (UTF-8, ghi tệp `.tmp` an toàn, xuất CSV) | `CN05Test`: 3/3 đạt | Hoàn thành |
| **Giai đoạn 5 (`CN06`)** | Viết test trước -> cài đặt `TacVuNenService` dùng `ScheduledExecutorService` | `CN06Test`: 2/2 đạt | Hoàn thành |
| **Giai đoạn 5 (`CN07`)** | Viết test trước -> cài đặt `BoXuLyLenh` dùng `switch expression` (`NHAP`, `XEM`, `TOP`, `CSV`, `HELP`, `THOAT`) | `CN07Test`: 3/3 đạt | Hoàn thành |
| **Giai đoạn 5 (`CN08`)** | Viết test trước -> cài đặt `MayChuDiem` (`ServerSocket` + `ExecutorService`) & `XuLyKetNoiClient` | `CN08Test`: 2/2 đạt | Hoàn thành |
| **Giai đoạn 5 (`CN09`)** | Viết test trước -> cài đặt `MayKhachGiangVien` & bộ tổng hợp `KiemThuTatCa` | `CN09Test`: 2/2 đạt | Hoàn thành |
| **Mở rộng (`CN10`)** | Bổ sung `THEM SV/HP` (hỗ trợ ngoặc kép), `THONGKE` (`groupingBy` + `counting`), `CSV LOP <maLop>` | `CN10MoRongTest`: 3/3 đạt | Hoàn thành |
| **Giai đoạn 6 & 7** | Tạo `donggoi.bat`, `chay-server.bat`, `chay-client.bat`, đóng gói `.jar`, tạo dữ liệu mẫu `data/`, cập nhật tài liệu bảo vệ & chạy `kiemthu.bat` | `dist/*.jar`, `data/*.csv`, `docs/cau-hoi-bao-ve.md`, `docs/ket-qua-kiem-thu.txt` (34/34 đạt) | Hoàn thành |
