# Đ02: Quản lý điểm sinh viên một khoa (AJP201)

Ứng dụng mạng TCP Client–Server đa luồng bằng Java JDK 17+ (chỉ dùng thư viện chuẩn), hỗ trợ nhiều giảng viên nhập điểm thành phần cùng lúc cho các lớp khác nhau, tính GPA, xếp loại, thống kê Top 3 mỗi lớp, cảnh báo học vụ và xuất CSV định kỳ.

## 1. Cấu trúc thư mục và gói
- `src/exceptions/DiemKhongHopLeException.java`: Ngoại lệ tự định nghĩa kiểm tra điểm `[0, 10]`, mã sinh viên và ràng buộc lớp.
- `src/models/SinhVien.java`: `record SinhVien(maSV, hoTen, maLop)`.
- `src/models/Diem.java`: `record Diem(maHP, chuyenCan, giuaKy, cuoiKy, hocKy)` và hàm `diemTongKet()`.
- `src/models/XepLoai.java`: `enum XepLoai` phân loại bằng `switch expression`.
- `src/server/QuanLyDiemService.java`: Nghiệp vụ lõi, `Map<String, List<Diem>>`, `ReentrantLock` theo lớp, `Streams` (`groupingBy` + `averagingDouble`), `Optional` cảnh báo học vụ, xuất/nạp CSV bằng `try-with-resources`.
- `src/server/QuanLyDiemServer.java`: Máy chủ TCP đa luồng (`ServerSocket` + `ExecutorService`) và `ScheduledExecutorService` chạy luồng nền tính lại GPA & xuất CSV định kỳ.
- `src/client/TeacherClient.java`: Máy khách dòng lệnh cho giảng viên (`NHAP`, `XEM`, `TOP`, `STATS`, `HELP`, `EXIT`).
- `src/tests/HeThongDiemTest.java`: Bộ kiểm thử tự động & đo thông lượng đa luồng qua TCP.

## 2. Biên dịch, đóng gói JAR và chạy

### Biên dịch toàn bộ mã nguồn
```powershell
javac -encoding UTF-8 -d bin src\module-info.java src\exceptions\*.java src\models\*.java src\server\*.java src\client\*.java src\tests\*.java
```

### Đóng gói thành file JAR
Tạo JAR chạy Server (`QuanLyDiemServer.jar`) và Client (`TeacherClient.jar`):
```powershell
jar cfe QuanLyDiemServer.jar server.QuanLyDiemServer -C bin .
jar cfe TeacherClient.jar client.TeacherClient -C bin .
```

### Chạy chương trình
1. **Chạy Server** (mặc định cổng `8888`, có thể truyền cổng khác làm tham số):
   ```powershell
   java -jar QuanLyDiemServer.jar
   # Hoặc đổi cổng:
   java -cp bin server.QuanLyDiemServer 9999
   ```
2. **Chạy Client** (mở nhiều cửa sổ cho nhiều giảng viên):
   ```powershell
   java -jar TeacherClient.jar
   # Hoặc chỉ định host/port:
   java -cp bin client.TeacherClient localhost 8888
   ```
3. **Chạy bộ kiểm thử tự động & đo thông lượng**:
   ```powershell
   java -cp bin tests.HeThongDiemTest
   ```

## 3. Giao thức lệnh hỗ trợ
- `NHAP <maLop> <maSV> <maHP> <cc> <gk> <ck> <hocKy>` (ví dụ: `NHAP L01 SV01 INT301 9.0 8.5 9.0 2025-2`)
- `NHAP <maLop> <maSV> <maHP> <diemTK> <hocKy>` (dạng rút gọn 1 điểm)
- `XEM <maSV>` (xem điểm chi tiết, GPA, xếp loại và cảnh báo học vụ nếu có)
- `TOP [maLop|ALL]` (in Top 3 của lớp chỉ định hoặc nhóm theo tất cả các lớp)
- `STATS` (thống kê tổng quan và GPA trung bình từng lớp)
- `HELP` / `EXIT`
