# Đề tài 2 (AJP201): Hệ thống Quản lý Điểm Sinh viên Một Khoa

## 1. Tên dự án
**Hệ thống Quản lý Điểm Sinh viên Một Khoa** (`Đ02 – Quản lý điểm sinh viên một khoa`, môn Lập trình Java Nâng cao AJP201, sử dụng Java 21).

---

## 2. Mục tiêu
Xây dựng ứng dụng quản lý điểm theo mô hình **Client – Server qua TCP** bằng Java 21 thuần (không phụ thuộc thư viện bên ngoài), đáp ứng:
- Cho phép nhiều giảng viên kết nối đồng thời để nhập điểm thành phần và tra cứu điểm theo lớp.
- Đảm bảo an toàn đồng thời khi nhập điểm bằng cơ chế khóa theo từng lớp (`ReentrantLock`).
- Tự động tính lại GPA, điểm trung bình theo lớp và lưu dữ liệu định kỳ trên luồng nền (`ScheduledExecutorService`).
- Vận dụng các kỹ thuật Java hiện đại và cốt lõi trong 6 chương học phần: `record SinhVien`, `Map<String, List<Diem>>`, `Collectors.groupingBy` với `averagingDouble` & `counting`, `switch expression`, `enum` có hành vi, `Optional`, Streams API, `ExecutorService`, TCP `ServerSocket`/`Socket`, đóng gói `jar`.

---

## 3. Chức năng chính
1. **Quản lý dữ liệu cốt lõi**: Sinh viên (`record SinhVien`), lớp học, học phần (`HocPhan`), điểm thành phần (`Diem`: chuyên cần 10%, giữa kỳ 30%, cuối kỳ 60%), xếp loại học lực (`enum HocLuc`).
2. **Máy chủ TCP đa luồng (`MayChuDiem`) & Client Console (`MayKhachGiangVien`)**:
   - `NHAP <maSV> <maHP> <hocKy> <diemCC> <diemGK> <diemCK>`: Nhập/cập nhật điểm thành phần (khóa đồng thời theo mã lớp).
   - `THEM SV <maSV> "<hoTen>" <maLop>` | `THEM HP <maHP> "<tenHP>" <soTinChi>`: Thêm/cập nhật sinh viên hoặc học phần mới ngay từ Client.
   - `XEM SV <maSV>` | `XEM LOP <maLop>` | `XEM ALL`: Xem bảng điểm chi tiết, GPA tích lũy, xếp loại và cảnh báo học vụ.
   - `TOP` | `TOP ALL` | `TOP <maLop>`: Nhóm theo lớp, tính GPA trung bình mỗi lớp (`groupingBy` + `averagingDouble`) và in **3 sinh viên đầu mỗi lớp**.
   - `THONGKE` | `STATS`: Thống kê số lượng sinh viên theo từng bậc xếp loại (`groupingBy` + `counting`).
   - `CSV [tenTep.csv]` | `CSV LOP <maLop> [tenTep.csv]`: Xuất bảng điểm toàn khoa hoặc từng lớp ra tệp CSV chuẩn UTF-8 trong `data/`.
   - `HELP` / `THOAT`: Xem hướng dẫn và đóng kết nối an toàn.
3. **Luồng nền định kỳ (`TacVuNenService`)**: Định kỳ tính lại cache GPA toàn khoa và lưu dữ liệu xuống thư mục `data/`.
4. **Mở rộng (trong đề)**: Cảnh báo học vụ khi sinh viên có **2 học kỳ liên tiếp** GPA dưới ngưỡng (`< 5.0`), trả về `Optional<CanhBaoHocVu>`.

---

## 4. Cấu trúc thư mục

```text
detai2/
├── README.md
├── kiemthu.bat                   # Biên dịch và chạy toàn bộ 39 ca kiểm thử (CN01 - CN11)
├── donggoi.bat                   # Biên dịch src/ và đóng gói 2 file .jar thực thi vào dist/
├── chay-server.bat               # Khởi động nhanh Máy chủ TCP (từ dist/may-chu-diem.jar)
├── chay-client.bat               # Khởi động nhanh Máy khách Console (từ dist/may-khach-giang-vien.jar)
├── data/                         # Dữ liệu mẫu & dữ liệu lưu trữ bền vững, CSV
├── dist/                         # Tệp .jar thực thi sau khi đóng gói
├── docs/                         # Tài liệu phân tích, sơ đồ Mermaid (docs/so-do/), giải thích code, ôn tập
├── report/                       # Mã nguồn báo cáo LaTeX (main.tex, refs.bib, logo-dau.png)
├── out/                          # Tệp .class khi chạy kiểm thử (src + test)
├── out-app/                      # Tệp .class ứng dụng chính để đóng gói .jar
├── src/
│   └── vn/dau/cntt/diem/
│       ├── model/                # record, enum, custom exceptions
│       ├── luutru/               # KhoDuLieuDiem (Map + Lock), LuuTruTepService
│       ├── nghiepvu/             # NghiepVuDiem (Streams, Optional), TacVuNenService
│       ├── mang/                 # MayChuDiem, XuLyKetNoiClient, BoXuLyLenh
│       └── giaodien/             # MayKhachGiangVien (Console Client)
└── test/
    └── vn/dau/cntt/diem/         # Bộ kiểm thử tự động thuần Java 21 (CN01..CN11, KiemThuTatCa)
```

---

## 5. Cách biên dịch & đóng gói

Chạy một lệnh ở thư mục gốc `detai2\` để tự động tìm JDK 21, biên dịch mã nguồn và đóng gói 2 tệp `.jar` vào `dist\`:

```cmd
donggoi.bat
```

---

## 6. Cách chạy

### Cách nhanh nhất (dùng `.bat` đã đóng gói `.jar`)
1. Mở cửa sổ Terminal 1 tại `d:\java\detai2`, chạy:
   ```cmd
   chay-server.bat
   ```
   *(Mặc định cổng `5000`, dữ liệu lưu tại `data\`. Có thể đổi cổng bằng `chay-server.bat 6000`).*
2. Mở một hoặc nhiều cửa sổ Terminal khác tại `d:\java\detai2`, chạy:
   ```cmd
   chay-client.bat
   ```
   *(Mặc định kết nối `localhost:5000`, hoặc truyền `<host> <port>`: `chay-client.bat localhost 6000`).*

*(Lưu ý: nếu muốn tái tạo lại dữ liệu mẫu và xuất `data\bang-diem.csv` nhanh mà không mở cổng mạng, chạy `chay-server.bat --khoi-tao-data`).*

---

## 7. Cách kiểm thử

Chạy toàn bộ 39 ca kiểm thử (`CN01` – `CN11`) bằng tệp batch ở thư mục gốc:

```cmd
kiemthu.bat
```

---

## 8. Tài nguyên thuyết trình & Giải thích mã nguồn

- **Slide thuyết trình (Canva)**: https://canva.link/dzw9ji7mpixjz9q
- **Giải thích chi tiết từng đoạn code (17 tệp Java)**: [docs/giai-thich-chi-tiet-tung-doan-code.md](docs/giai-thich-chi-tiet-tung-doan-code.md)
- **Tổng hợp giải thích theo chức năng & câu hỏi bảo vệ**: [docs/giai-thich-code.md](docs/giai-thich-code.md) · [docs/cau-hoi-bao-ve.md](docs/cau-hoi-bao-ve.md)
- **Sơ đồ thiết kế hệ thống**: [docs/so-do/](docs/so-do/)
- **Báo cáo LaTeX & gói Overleaf**: [report/main.tex](report/main.tex) · [AJP201_Nhom01_De02_Overleaf.zip](AJP201_Nhom01_De02_Overleaf.zip)
