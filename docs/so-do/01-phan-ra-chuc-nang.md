# 1. SƠ ĐỒ PHÂN RÃ CHỨC NĂNG

Hệ thống **Quản lý điểm sinh viên một khoa (Đề tài 02 – AJP201)** được phân rã đầy đủ theo mã nguồn thực tế (`CN01–CN10`):

```mermaid
flowchart TD
    Root["Hệ thống Quản lý Điểm Sinh viên Một Khoa (Đ02)"]

    Root --> M1["1. Mô hình & Lưu trữ Đồng thời (CN01, CN02)"]
    M1 --> M1a["SinhVien (record), HocPhan (record), Diem (record)"]
    M1 --> M1b["HocLuc (enum) + DuLieuKhongHopLeException / KhongTimThayException"]
    M1 --> M1c["KhoDuLieuDiem: Map<String, List<Diem>>"]
    M1 --> M1d["ReentrantLock theo lớp + Khóa thứ tự từ điển khi đổi lớp"]

    Root --> M2["2. Nghiệp vụ Tính toán & Thống kê (CN03, CN04, CN10)"]
    M2 --> M2a["Tính điểm tổng kết (10% CC + 30% GK + 60% CK)"]
    M2 --> M2b["Tính GPA tích lũy & theo từng học kỳ"]
    M2 --> M2c["Nhóm theo lớp & TB lớp (groupingBy + averagingDouble)"]
    M2 --> M2d["Top 3 sinh viên GPA cao nhất mỗi lớp"]
    M2 --> M2e["Thống kê số SV theo bậc học lực (groupingBy + counting)"]
    M2 --> M2f["Cảnh báo học vụ 2 kỳ liên tiếp < 5.0 (Optional)"]

    Root --> M3["3. Lưu trữ Tệp & Xuất Báo cáo (CN05)"]
    M3 --> M3a["Nạp tệp sinhvien.csv, hocphan.csv, diem.csv (UTF-8, hỗ trợ ngoặc kép)"]
    M3 --> M3b["Ghi tệp an toàn qua tệp tạm .tmp + Files.move"]
    M3 --> M3c["Xuất CSV toàn khoa & CSV riêng từng lớp (CSV LOP)"]

    Root --> M4["4. Luồng nền Định kỳ (CN06)"]
    M4 --> M4a["ScheduledExecutorService (TacVuNenService)"]
    M4 --> M4b["Tính lại cache GPA SV & TB lớp"]
    M4 --> M4c["Lưu tệp định kỳ & lưu lần cuối khi tắt server"]

    Root --> M5["5. Mạng TCP Đa luồng & Client Giảng viên (CN07, CN08, CN09)"]
    M5 --> M5a["MayChuDiem (ServerSocket + ExecutorService pool)"]
    M5 --> M5b["XuLyKetNoiClient (Runnable + setSoTimeout + dấu <<END>>)"]
    M5 --> M5c["BoXuLyLenh (switch expression): NHAP, THEM, XEM, TOP, THONGKE, CSV, HELP, THOAT"]
    M5 --> M5d["MayKhachGiangVien (Console Client + kiểm tra ngắt kết nối)"]
```
