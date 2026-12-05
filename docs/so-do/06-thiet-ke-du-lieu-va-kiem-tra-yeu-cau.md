# 6. THIẾT KẾ DỮ LIỆU, QUAN HỆ LỚP VÀ ĐỐI CHIẾU YÊU CẦU ĐỀ TÀI 2

## 6.1. Thiết kế các cấu trúc dữ liệu chính

### 1. Thực thể miền (`model`)
| Kiểu dữ liệu | Loại | Trường thành phần | Ràng buộc trong Compact Constructor / Hàm |
|---|---|---|---|
| `SinhVien` | `record` | `maSV`, `hoTen`, `maLop` | Không `null`/rỗng sau `strip()`; không chứa ký tự phân tách `,`, `|`, `\n` |
| `HocPhan` | `record` | `maHP`, `tenHP`, `soTinChi` | `maHP`, `tenHP` không `null`/rỗng; `soTinChi > 0` |
| `Diem` | `record` | `maSV`, `maHP`, `hocKy`, `chuyenCan`, `giuaKy`, `cuoiKy` | Các mã & `hocKy` không rỗng; điểm thuộc `[0.0, 10.0]`, hữu hạn (`Double.isFinite`) |
| `HocLuc` | `enum` | `GIOI(8.0)`, `KHA(6.5)`, `TRUNG_BINH(5.0)`, `YEU(0.0)` | Có `HocLuc.tu(double gpa)` và `switch expression` trả mô tả |
| `KetQuaSinhVien` | `record` | `sinhVien`, `gpa`, `hocLuc` | Dùng cho thống kê & Top 3 mỗi lớp |
| `CanhBaoHocVu` | `record` | `maSV`, `kyTruoc`, `gpaKyTruoc`, `kySau`, `gpaKySau`, `nguong` | Đóng gói kết quả cảnh báo trả về qua `Optional<CanhBaoHocVu>` |

### 2. Quan hệ dữ liệu trong bộ nhớ (`KhoDuLieuDiem`)
```mermaid
erDiagram
    SINH_VIEN ||--o{ DIEM : "maSV -> List<Diem>"
    HOC_PHAN ||--o{ DIEM : "maHP tham chiếu"
    LOP ||--o{ SINH_VIEN : "maLop gom nhóm"
    LOP ||--|| REENTRANT_LOCK : "1 lớp = 1 Lock riêng"
```

- `Map<String, SinhVien> sinhVienMap`: Tra cứu sinh viên theo `maSV` với độ phức tạp trung bình $O(1)$.
- `Map<String, HocPhan> hocPhanMap`: Tra cứu học phần theo `maHP` ($O(1)$).
- `Map<String, List<Diem>> diemTheoSinhVien`: Đúng theo kỹ thuật bắt buộc `Map<String, List<Diem>>` của đề bài. Danh sách điểm bên trong được bảo vệ bởi `ReentrantLock` theo lớp của sinh viên khi ghi, và được sao chép an toàn khi đọc.
- `Map<String, ReentrantLock> khoaTheoLop`: Ánh xạ `maLop -> ReentrantLock` để đảm bảo nhiều giảng viên nhập điểm cho các lớp khác nhau chạy song song, còn cùng một lớp được tuần tự hóa.

### 3. Định dạng tệp lưu trữ & CSV (`data/`)
- `data/sinhvien.csv`: `maSV,hoTen,maLop`
- `data/hocphan.csv`: `maHP,tenHP,soTinChi`
- `data/diem.csv`: `maSV,maHP,hocKy,chuyenCan,giuaKy,cuoiKy`
- `data/bang-diem.csv` (xuất báo cáo): `MaSV,HoTen,MaLop,GPA,XepLoai,CanhBaoHocVu`

---

## 6.2. Kiểm tra thiết kế so với toàn bộ yêu cầu Đề tài 2 (`Đ02`)

| Yêu cầu trong Đề tài 2 (`main.pdf` trang 5–6) | Thành phần thiết kế đáp ứng | Trạng thái |
|---|---|---|
| Sinh viên, lớp, học phần, điểm thành phần | `SinhVien`, `HocPhan`, `Diem` (`chuyenCan`, `giuaKy`, `cuoiKy`), `maLop` + `khoaTheoLop` | Đáp ứng đủ |
| Máy chủ TCP để nhiều giảng viên nhập điểm cùng lúc cho các lớp khác nhau | `MayChuDiem` (`ServerSocket` + `ExecutorService` + `XuLyKetNoiClient`) + `MayKhachGiangVien` | Đáp ứng đủ |
| Lệnh `NHAP`, `XEM`, `TOP` | `BoXuLyLenh` xử lý `NHAP`, `XEM`, `TOP` (kèm `CSV`, `HELP`, `THOAT`) | Đáp ứng đủ |
| Luồng nền tính lại GPA và lưu tệp định kỳ | `TacVuNenService` dùng `ScheduledExecutorService` | Đáp ứng đủ |
| Nhập điểm đồng thời phải khóa theo lớp | `KhoDuLieuDiem` dùng `ReentrantLock` riêng theo `maLop` trong `try ... finally` | Đáp ứng đủ |
| Tính GPA; xếp loại bằng `enum` | `NghiepVuDiem` + `enum HocLuc` | Đáp ứng đủ |
| Nhóm theo lớp và in 3 sinh viên đầu mỗi lớp | `NghiepVuDiem.layTop3MoiLop()` dùng Streams (`sorted`, `limit(3)`) + `BoXuLyLenh` (`TOP`) | Đáp ứng đủ |
| Xuất bảng điểm CSV | `LuuTruTepService.xuatBangDiemCsv(...)` + lệnh `CSV` | Đáp ứng đủ |
| Kỹ thuật bắt buộc: `Record SinhVien` | `public record SinhVien(...)` | Đáp ứng đủ |
| Kỹ thuật bắt buộc: `Map<String, List<Diem>>` | `KhoDuLieuDiem.diemTheoSinhVien` | Đáp ứng đủ |
| Kỹ thuật bắt buộc: `groupingBy` với `averagingDouble` | `NghiepVuDiem.tinhTrungBinhTheoLop()` | Đáp ứng đủ |
| Kỹ thuật bắt buộc: `switch expression` | `BoXuLyLenh.xuLy(...)` và `HocLuc.moTaChiTiet()` | Đáp ứng đủ |
| Kỹ thuật bắt buộc: `Lock` theo lớp | `ConcurrentHashMap<String, ReentrantLock> khoaTheoLop` | Đáp ứng đủ |
| Kỹ thuật bắt buộc: `ScheduledExecutorService` | `TacVuNenService` | Đáp ứng đủ |
| Kỹ thuật bắt buộc: socket đa luồng | `MayChuDiem` + `ExecutorService` + `XuLyKetNoiClient` | Đáp ứng đủ |
| Mở rộng: Cảnh báo học vụ 2 kỳ liên tiếp GPA dưới ngưỡng, trả về `Optional` | `NghiepVuDiem.kiemTraCanhBaoHocVu(...)` trả về `Optional<CanhBaoHocVu>` | Đáp ứng đủ |
| Mở rộng tự chọn: `THEM SV/HP`, `THONGKE`, `CSV LOP` | `BoXuLyLenh`, `NghiepVuDiem.thongKeXepLoai`, `LuuTruTepService.xuatBangDiemCsvTheoLop` | Đáp ứng đủ |
| An toàn đồng thời nâng cao & mạng (`setSoTimeout`, chống deadlock khi đổi lớp, ngắt kết nối giữa chừng, CSV không header/ngoặc kép) | `KhoDuLieuDiem`, `XuLyKetNoiClient`, `MayKhachGiangVien`, `LuuTruTepService`, `MayChuDiem` | Đáp ứng đủ |
