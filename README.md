# Đ02: Quản lý điểm sinh viên một khoa (AJP201)

Ứng dụng mạng TCP Client–Server đa luồng bằng Java JDK 17+ (chỉ dùng thư viện chuẩn), hỗ trợ nhiều giảng viên nhập điểm thành phần cùng lúc cho các lớp khác nhau, thêm sinh viên, tính GPA, xếp loại, thống kê Top 3 mỗi lớp, phân bố xếp loại toàn khoa, cảnh báo học vụ và xuất CSV định kỳ.

## 1. Cấu trúc thư mục và gói
- `src/exceptions/DiemKhongHopLeException.java`: Ngoại lệ tự định nghĩa kiểm tra điểm `[0, 10]`, mã sinh viên và ràng buộc lớp.
- `src/models/SinhVien.java`: `record SinhVien(maSV, hoTen, maLop)`.
- `src/models/Diem.java`: `record Diem(maHP, chuyenCan, giuaKy, cuoiKy, hocKy)` và hàm `diemTongKet()`.
- `src/models/XepLoai.java`: `enum XepLoai` phân loại bằng `switch expression`.
- `src/server/QuanLyDiemService.java`: Nghiệp vụ lõi, `Map<String, List<Diem>>`, `ReentrantLock` theo lớp, `Streams` (`groupingBy`, `averagingDouble`, `counting`), `Optional` cảnh báo học vụ, xuất/nạp CSV bằng `try-with-resources`.
- `src/server/QuanLyDiemServer.java`: Máy chủ TCP đa luồng (`ServerSocket` + `ExecutorService`) và `ScheduledExecutorService` chạy luồng nền tính lại GPA & xuất CSV định kỳ.
- `src/client/TeacherClient.java`: Máy khách dòng lệnh cho giảng viên.
- `src/tests/HeThongDiemTest.java`: Bộ kiểm thử tự động & đo thông lượng đa luồng qua TCP.
- `report/main.tex`, `report/refs.bib`: Mã nguồn báo cáo LaTeX theo mẫu Khoa CNTT – DAU.
- `donggoi.bat`, `kiemthu.bat`, `chay-server.bat`, `chay-client.bat`: Script chạy nhanh trên Windows.

## 2. Biên dịch, đóng gói JAR và chạy

### Cách nhanh trên Windows (dùng file `.bat`)
- Chạy `donggoi.bat` để biên dịch và tạo `QuanLyDiemServer.jar`, `TeacherClient.jar`.
- Chạy `kiemthu.bat` để chạy toàn bộ kiểm thử tự động và đo thông lượng.
- Chạy `chay-server.bat` để bật máy chủ, sau đó mở nhiều cửa sổ `chay-client.bat` cho các giảng viên.

### Cách thủ công bằng dòng lệnh
```powershell
javac -encoding UTF-8 -d bin src\module-info.java src\exceptions\*.java src\models\*.java src\server\*.java src\client\*.java src\tests\*.java
jar cfe QuanLyDiemServer.jar server.QuanLyDiemServer -C bin .
jar cfe TeacherClient.jar client.TeacherClient -C bin .
java -jar QuanLyDiemServer.jar
java -jar TeacherClient.jar
java -cp bin tests.HeThongDiemTest
```

## 3. Giao thức lệnh hỗ trợ
- `NHAP <maLop> <maSV> <maHP> <cc> <gk> <ck> <hocKy>` (ví dụ: `NHAP L01 SV01 INT301 9.0 8.5 9.0 2025-2`)
- `NHAP <maLop> <maSV> <maHP> <diemTK> <hocKy>` (dạng rút gọn 1 điểm)
- `THEM SV <maSV> "<hoTen>" <maLop>` (ví dụ: `THEM SV SV13 "Pham Tran Thao Nguyen" L01`)
- `XEM <maSV>` (xem điểm chi tiết, GPA, xếp loại và cảnh báo học vụ nếu có)
- `TOP [maLop|ALL]` (in Top 3 của lớp chỉ định hoặc nhóm theo tất cả các lớp)
- `STATS` hoặc `THONGKE` (thống kê tổng quan, GPA trung bình từng lớp và phân bố xếp loại)
- `CSV` (chủ động tính lại GPA và xuất ngay ra `bangdiem.csv`)
- `HELP` / `EXIT`
