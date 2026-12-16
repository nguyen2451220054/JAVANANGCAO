# GIẢI THÍCH CODE VÀ HƯỚNG DẪN HỌC TẬP – ĐỀ TÀI 2 (AJP201)

Tài liệu này được cập nhật sau mỗi chức năng hoàn thành để bạn nắm chắc toàn bộ mã nguồn, liên hệ với 6 chương slide Java và tự tin trình bày khi bảo vệ.

> **Xem thêm:** Bản giải thích chi tiết từng đoạn code theo số dòng của đủ **17 tệp Java** nằm tại [giai-thich-chi-tiet-tung-doan-code.md](giai-thich-chi-tiet-tung-doan-code.md). Slide thuyết trình Canva: https://canva.link/dzw9ji7mpixjz9q

---

## CHỨC NĂNG 1 (`CN01`): MÔ HÌNH DỮ LIỆU, XẾP LOẠI VÀ NGOẠI LỆ NGHIỆP VỤ

### 1. Danh sách file đã tạo trong `CN01`
| File | Package | Vai trò |
|---|---|---|
| `src/vn/dau/cntt/diem/model/DuLieuKhongHopLeException.java` | `vn.dau.cntt.diem.model` | Ngoại lệ khi dữ liệu đầu vào sai (rỗng, ngoài `[0, 10]`, chứa ký tự cấm) |
| `src/vn/dau/cntt/diem/model/KhongTimThayException.java` | `vn.dau.cntt.diem.model` | Ngoại lệ khi không tìm thấy sinh viên, học phần hoặc lớp |
| `src/vn/dau/cntt/diem/model/KiemTraDuLieu.java` | `vn.dau.cntt.diem.model` | Lớp tiện ích dùng chung để chuẩn hóa chuỗi và kiểm tra điểm hợp lệ |
| `src/vn/dau/cntt/diem/model/SinhVien.java` | `vn.dau.cntt.diem.model` | `record` bất biến lưu thông tin sinh viên (kỹ thuật bắt buộc của đề) |
| `src/vn/dau/cntt/diem/model/HocPhan.java` | `vn.dau.cntt.diem.model` | `record` bất biến lưu mã, tên và số tín chỉ học phần |
| `src/vn/dau/cntt/diem/model/Diem.java` | `vn.dau.cntt.diem.model` | `record` bất biến lưu điểm thành phần và tính điểm tổng kết |
| `src/vn/dau/cntt/diem/model/HocLuc.java` | `vn.dau.cntt.diem.model` | `enum` nâng cao mang ngưỡng điểm và `switch expression` xếp loại |
| `src/vn/dau/cntt/diem/model/KetQuaSinhVien.java` | `vn.dau.cntt.diem.model` | `record` gom `SinhVien`, `gpa`, `HocLuc` phục vụ thống kê Top 3 |
| `src/vn/dau/cntt/diem/model/CanhBaoHocVu.java` | `vn.dau.cntt.diem.model` | `record` lưu thông tin cảnh báo học vụ 2 kỳ liên tiếp dưới ngưỡng |
| `test/vn/dau/cntt/diem/TestHelper.java` | `vn.dau.cntt.diem` | Tiện ích kiểm thử thuần Java 21 (`chayTest`, `assertEquals`, `assertThrows`...) |
| `test/vn/dau/cntt/diem/CN01Test.java` | `vn.dau.cntt.diem` | Bộ test cho `CN01` (7 test case bình thường + biên) |

### 2. Giải thích chi tiết từng lớp và phương thức

#### a) `DuLieuKhongHopLeException` & `KhongTimThayException`
- **Vai trò**: Đại diện cho lỗi nghiệp vụ cụ thể của miền quản lý điểm thay vì dùng `RuntimeException` chung chung.
- **Kế thừa**: `extends RuntimeException` (ngoại lệ *unchecked* — **Chương 6, trang 17 & 19**).
- **Constructor**:
  - `(String thongDiep)`: truyền thông báo lỗi lên lớp cha qua `super(thongDiep)`.
  - `(String thongDiep, Throwable nguyenNhan)`: giữ lại vết lỗi gốc (`cause`) nếu bọc từ ngoại lệ khác (nhắc trong phần *Lỗi hay gặp* ở **Chương 6, trang 19**).

#### b) `KiemTraDuLieu`
- **Vì sao cần lớp này?**: Cả `SinhVien`, `HocPhan`, `Diem`, `CanhBaoHocVu` đều phải kiểm tra chuỗi không rỗng và kiểm tra điểm trong `[0, 10]`. Thay vì viết lặp lại cùng một đoạn `if` ở 4–5 nơi, ta gom vào `KiemTraDuLieu` để tái dùng một chỗ duy nhất.
- **Constructor `private KiemTraDuLieu()`**: Ngăn người khác tạo `new KiemTraDuLieu()` vì lớp chỉ chứa các hàm `static` tiện ích.
- **`chuanHoaChuoi(String giaTri, String tenTruong)`**:
  1. Kiểm tra `giaTri == null` → ném `DuLieuKhongHopLeException`.
  2. Gọi `giaTri.strip()` (tương tự `String::strip` ở **Chương 2, trang 9**) để cắt khoảng trắng hai đầu.
  3. Nếu rỗng hoặc chứa `,`, `|`, `\n`, `\r` (các ký tự phân tách của giao thức TCP và tệp CSV) → ném `DuLieuKhongHopLeException`.
  4. Trả về chuỗi sạch.
- **`kiemTraDiem(double diem, String tenTruong)`**:
  - Dùng `Double.isFinite(diem)` để chặn cả `Double.NaN` lẫn `Infinity` (vì trong Java, `NaN < 0.0` và `NaN > 10.0` đều trả về `false`, nếu chỉ viết `diem < 0 || diem > 10` sẽ bị lọt `NaN`!).

#### c) `SinhVien` (`record`), `HocPhan` (`record`), `Diem` (`record`)
- **Kiến thức Java (`record`)**: **Chương 6 (trang 6–8)** và **Chương 2 (trang 35, 39)**.
  - Từ Java 16, `public record SinhVien(String maSV, String hoTen, String maLop)` tự sinh các trường `private final`, hàm dựng, getter cùng tên (`maSV()`, `hoTen()`, `maLop()`), `equals()`, `hashCode()`, `toString()`.
  - **Tính bất biến (Immutability — Chương 6, trang 22)**: Sau khi tạo, `SinhVien` không thể bị sửa đổi trạng thái, nên an toàn tuyệt đối khi chia sẻ giữa nhiều luồng TCP và luồng nền.
- **Compact constructor** (ví dụ `public SinhVien { ... }`): Không cần liệt kê lại tham số; chạy *trước* khi Java gán giá trị vào các trường `final`. Khi viết `maSV = KiemTraDuLieu.chuanHoaChuoi(maSV, ...);`, tham số đã được chuẩn hóa trước khi lưu vào trường của `record`.
- **`Diem.tinhDiemTongKet()`**: Tính `0.1 * chuyenCan + 0.3 * giuaKy + 0.6 * cuoiKy` dùng các hằng `public static final` (**Chương 1, trang 11**).

#### d) `HocLuc` (`enum` nâng cao)
- **Kiến thức Java**: **Chương 6 (trang 15)** (*Enum nâng cao*) và **Chương 6 (trang 10)** (*Biểu thức switch*).
- Mỗi hằng (`GIOI`, `KHA`, `TRUNG_BINH`, `YEU`) mang theo ngưỡng điểm `nguong` và tên hiển thị `tenHienThi`.
- **`HocLuc.tu(double gpa)`**: Kiểm tra GPA hợp lệ `[0, 10]`, sau đó kiểm tra từ ngưỡng cao nhất (`8.0` → `6.5` → `5.0` → còn lại `YEU`).
- **`moTaChiTiet()`**: Dùng `switch (this) { case GIOI -> ... }` trả trực tiếp chuỗi mô tả, không cần `break` và không rơi xuyên nhánh.

### 3. Quy trình hoạt động & Kiểm thử `CN01`
- **Luồng kiểm tra dữ liệu**: Người gọi `new SinhVien(...)` / `new Diem(...)` → Compact constructor gọi `KiemTraDuLieu` → Nếu hợp lệ: tạo đối tượng bất biến; nếu sai: ném `DuLieuKhongHopLeException`.
- **Kết quả kiểm thử TDD**:
  1. Viết `CN01Test.java` trước → chạy `javac` báo 69 lỗi chưa có package/class `model` (xác nhận thất bại đúng lý do chưa triển khai).
  2. Triển khai các lớp `model` → biên dịch lại thành công → chạy `CN01Test`: **7/7 test đạt, 0 lỗi**.

### 4. Câu hỏi tự hiểu để chuẩn bị bảo vệ (`CN01`)
1. **Vì sao đề tài yêu cầu `record SinhVien` thay vì `class SinhVien` thông thường?**
   - `record` ngắn gọn, tự sinh `equals`/`hashCode`/`toString`, và quan trọng nhất là **bất biến** (`final`), an toàn khi nhiều luồng đọc/dùng trong `Map` và `Streams`.
2. **Nếu bỏ `Double.isFinite(diem)` trong `KiemTraDuLieu.kiemTraDiem` thì chuyện gì xảy ra?**
   - Nếu có người truyền `Double.NaN`, điều kiện `diem < 0.0 || diem > 10.0` đều là `false`, nên `NaN` lọt qua hàm kiểm tra và làm hỏng toàn bộ kết quả tính GPA!
3. **Nếu thay đổi trọng số điểm thành phần trong `Diem` thì ảnh hưởng thế nào?**
   - Chỉ cần sửa 3 hằng `TRONG_SO_*` tại một nơi duy nhất trong `Diem.java`, toàn bộ tính GPA và xếp loại tự cập nhật theo.

---

## CHỨC NĂNG 2 (`CN02`): KHO DỮ LIỆU `Map<String, List<Diem>>` VÀ KHÓA `ReentrantLock` THEO LỚP

### 1. File đã tạo
- `src/vn/dau/cntt/diem/luutru/KhoDuLieuDiem.java` (`vn.dau.cntt.diem.luutru`)
- `test/vn/dau/cntt/diem/CN02Test.java` (`vn.dau.cntt.diem`)

### 2. Giải thích chi tiết lớp `KhoDuLieuDiem`
- **Các thuộc tính**:
  - `sinhVienMap` (`ConcurrentHashMap<String, SinhVien>`): Tra cứu sinh viên theo `maSV` trong $O(1)$, an toàn đa luồng.
  - `hocPhanMap` (`ConcurrentHashMap<String, HocPhan>`): Tra cứu học phần theo `maHP`.
  - `diemTheoSinhVien` (`ConcurrentHashMap<String, List<Diem>>`): Đáp ứng yêu cầu `Map<String, List<Diem>>` của đề bài.
  - `khoaTheoLop` (`ConcurrentHashMap<String, ReentrantLock>`): Mỗi mã lớp ánh xạ tới đúng 1 `ReentrantLock` riêng.
- **Các phương thức chính**:
  - `layKhoaTheoLop(String maLop)`: Chuẩn hóa `maLop`, dùng `computeIfAbsent` để lấy khóa hiện có hoặc tạo mới nguyên tử (atomic), bảo đảm hai luồng gọi cùng lúc không tạo nhầm 2 khóa khác nhau cho cùng 1 lớp.
  - `nhapDiem(Diem diem)`:
    1. Kiểm tra `diem != null` và tìm `SinhVien` theo `diem.maSV()`.
    2. Lấy `ReentrantLock` của lớp `sv.maLop()` và gọi `lock.lock()`.
    3. Trong khối `try`: kiểm tra `HocPhan` tồn tại, tìm xem `(maHP, hocKy)` đã có trong `List<Diem>` chưa (nếu có thì ghi đè tại chỗ, nếu chưa thì `add`).
    4. Trong khối `finally`: luôn gọi `lock.unlock()` để nhả khóa dù có ném `KhongTimThayException`.
  - `layDiemCuaSinhVien(String maSV)`: Cũng khóa theo lớp của sinh viên để trả về bản sao bất biến `List.copyOf(ds)`, tránh `ConcurrentModificationException` khi vừa đọc vừa ghi.
  - `layBanSaoTatCaDiem()`: Tạo snapshot bất biến toàn bộ `Map<String, List<Diem>>` cho luồng nền và xuất CSV.
- **Liên hệ slide**:
  - **Chương 3 (trang 5, 19–20, 31)**: `Map`, `HashMap`, tra cứu $O(1)$.
  - **Chương 4 (trang 15–19)**: Tránh *race condition* bằng `ReentrantLock` + `try ... finally { lock.unlock(); }`.
  - **Chương 5 (trang 23, 38)**: `ConcurrentHashMap` bảo vệ cấu trúc dùng chung giữa nhiều luồng.
- **Kết quả kiểm thử TDD**: `CN02Test` đạt **4/4**, hồi quy `CN01Test` đạt **7/7**.
- **Câu hỏi bảo vệ cần nhớ**:
  - *Nếu bỏ `lock.unlock()` khỏi `finally` để ra ngoài sau `try` thì sao?* Nếu `layHocPhanBatBuoc` ném `KhongTimThayException`, khóa lớp đó sẽ bị giữ vĩnh viễn và làm treo mọi giảng viên nhập điểm lớp đó về sau!
  - *Vì sao khóa theo từng lớp thay vì khóa toàn bộ `KhoDuLieuDiem`?* Để giảng viên lớp `K21A` và `K21B` nhập điểm song song thực sự, đúng yêu cầu đề bài.

---

## CHỨC NĂNG 3 (`CN03`): TÍNH GPA, XẾP LOẠI VÀ THỐNG KÊ STREAMS API

### 1. File đã tạo
- `src/vn/dau/cntt/diem/nghiepvu/NghiepVuDiem.java` (`vn.dau.cntt.diem.nghiepvu`)
- `test/vn/dau/cntt/diem/CN03Test.java` (`vn.dau.cntt.diem`)

### 2. Giải thích chi tiết lớp `NghiepVuDiem`
- **Vai trò**: Chứa toàn bộ logic tính toán GPA, xếp loại `HocLuc`, tính điểm trung bình từng lớp và lọc Top 3 sinh viên mỗi lớp.
- **Các phương thức chính**:
  - `tinhGpaTuDanhSach(List<Diem> danhSachDiem)` (*private helper*): Dùng chung cho cả GPA tích lũy lẫn GPA theo từng học kỳ; duyệt từng bản ghi `Diem`, nhân `tinhDiemTongKet()` với `soTinChi` của `HocPhan`, chia cho tổng tín chỉ (trả về `0.0` nếu rỗng để tránh chia cho 0).
  - `tinhGpaTichLuy(String maSV)` và `tinhGpaTheoKy(String maSV)`: Dùng `Collectors.groupingBy(Diem::hocKy, TreeMap::new, Collectors.toList())` để gom điểm theo kỳ và giữ học kỳ theo thứ tự tăng dần.
  - `xepLoai(String maSV)`: Gọi `HocLuc.tu(tinhGpaTichLuy(maSV))`.
  - `tinhTrungBinhTheoLop()`: Dùng đúng yêu cầu đề bài:
    `Collectors.groupingBy(SinhVien::maLop, TreeMap::new, Collectors.averagingDouble(sv -> tinhGpaTichLuy(sv.maSV())))`.
  - `layTop3MoiLop()` & `layTop3TheoLop(String maLop)`: Dùng Stream `.map(this::taoKetQua).sorted(SAP_XEP_TOP).limit(3).toList()` trong đó `SAP_XEP_TOP` sắp giảm dần theo GPA, nếu đồng GPA thì tăng dần theo `maSV`.
  - `capNhatCacheGpa()`: Cập nhật bộ đệm `ConcurrentHashMap` để luồng nền (`CN06`) sử dụng.
- **Liên hệ slide**:
  - **Chương 2 (trang 27–36, 39)**: Streams API (`filter`, `map`, `sorted`, `limit`), `Collectors.groupingBy` với `averagingDouble`, tham chiếu phương thức `::`.
  - **Chương 3 (trang 27–29)**: `Comparator.comparingDouble(...).reversed().thenComparing(...)`.
- **Kết quả kiểm thử TDD**: `CN03Test` đạt **4/4**, hồi quy `CN01Test` + `CN02Test` đạt toàn bộ.
- **Câu hỏi bảo vệ cần nhớ**:
  - *Nếu lớp chỉ có 2 sinh viên thì `.limit(3)` có bị lỗi vượt chỉ số không?* Không, `limit(3)` của Stream tự dừng khi hết phần tử (trả về 2 sinh viên).
  - *Vì sao phải thêm `.thenComparing(kq -> kq.sinhVien().maSV())`?* Để khi nhiều sinh viên bằng GPA nhau, thứ tự Top 3 luôn ổn định và nhất quán.

---

## CHỨC NĂNG 4 (`CN04` – MỞ RỘNG TRONG ĐỀ): CẢNH BÁO HỌC VỤ 2 KỲ LIÊN TIẾP (`Optional`)

### 1. File đã cập nhật / tạo
- Cập nhật `src/vn/dau/cntt/diem/nghiepvu/NghiepVuDiem.java` (thêm `kiemTraCanhBaoHocVu`)
- `test/vn/dau/cntt/diem/CN04Test.java`

### 2. Giải thích chi tiết
- **`kiemTraCanhBaoHocVu(String maSV)`** và **`kiemTraCanhBaoHocVu(String maSV, double nguong)`**:
  1. Kiểm tra `nguong` hợp lệ trong `[0, 10]`.
  2. Gọi `tinhGpaTheoKy(maSV)` để lấy `TreeMap<String, Double>` (các học kỳ đã được sắp tăng dần theo tên kỳ như `2024-1`, `2024-2`, `2025-1`).
  3. Nếu số kỳ `< 2` → trả về `Optional.empty()`.
  4. Duyệt từng cặp 2 kỳ liền kề `(i, i + 1)`: nếu **cả hai** có GPA `< nguong` thì trả về `Optional.of(new CanhBaoHocVu(...))`; ngược lại hết vòng lặp trả về `Optional.empty()`.
- **Liên hệ slide**: **Chương 6 (trang 13–14)** (`Optional.empty()`, `Optional.of()`, xử lý trường hợp rỗng tường minh bằng `.map(...)` / `.orElse(...)` thay vì trả về `null` dễ gây `NullPointerException`).
- **Lỗi gặp khi cài đặt & cách sửa**: Khi thêm phương thức vào `NghiepVuDiem`, biên dịch báo thiếu `import vn.dau.cntt.diem.model.CanhBaoHocVu;` tại các dòng 167, 174, 185 → bổ sung `import` và biên dịch lại đạt 100%.
- **Kết quả kiểm thử TDD**: `CN04Test` đạt **4/4**, hồi quy `CN01`–`CN03` đạt toàn bộ.

---

## CHỨC NĂNG 5 (`CN05`): LƯU TRỮ BỀN VỮNG VÀ XUẤT BẢNG ĐIỂM CSV

### 1. File đã tạo
- `src/vn/dau/cntt/diem/luutru/LuuTruTepService.java` (`vn.dau.cntt.diem.luutru`)
- `test/vn/dau/cntt/diem/CN05Test.java` (`vn.dau.cntt.diem`)

### 2. Giải thích chi tiết lớp `LuuTruTepService`
- **Vai trò**: Lưu toàn bộ dữ liệu khoa (`sinhvien.csv`, `hocphan.csv`, `diem.csv`) ra ổ đĩa, nạp lại khi khởi động và xuất báo cáo `bang-diem.csv`.
- **Các phương thức chính**:
  - `luuDuLieu(KhoDuLieuDiem kho)`: Lấy bản sao dữ liệu an toàn từ kho rồi gọi `ghiTepAnToan(...)` trong khối `synchronized (khoaGhiTep)`.
  - `napDuLieu(KhoDuLieuDiem kho)`: Kiểm tra tồn tại tệp; nếu chưa có trả `false`, nếu có thì xóa kho hiện tại và đọc từng dòng qua `docCacDong(...)`, kiểm tra đúng số cột rồi tái tạo lại `SinhVien`, `HocPhan`, `Diem`.
  - `xuatBangDiemCsv(...)`: Sắp xếp sinh viên theo mã lớp → mã SV, tính GPA, xếp loại `HocLuc`, lấy cảnh báo học vụ bằng `Optional.map(...).orElse("Khong")`, xuất ra CSV chuẩn UTF-8.
  - `ghiTepAnToan(...)`: Dùng `try-with-resources` mở `BufferedWriter` ghi vào tệp `.tmp` trước, sau đó `Files.move(..., REPLACE_EXISTING)` để không làm hỏng tệp gốc nếu mất điện giữa chừng.
- **Liên hệ slide**: **Chương 6 (trang 18)** (`try-with-resources`, `BufferedReader`), **Chương 5 (trang 15–16)** (luồng ký tự), **Chương 4 (trang 18)** (`synchronized` bảo vệ thao tác ghi tệp).
- **Lỗi gặp khi cài đặt & cách sửa**: Trong `CN05Test`, `napDuLieu` ném checked `IOException` nên không truyền thẳng vào `Runnable` của `assertThrows` được (dòng 130) → bọc `try-catch` chuyển `IOException` thành `RuntimeException` ngay trong test.
- **Kết quả kiểm thử TDD**: `CN05Test` đạt **3/3**, hồi quy `CN01`–`CN04` đạt toàn bộ.

---

## CHỨC NĂNG 6 (`CN06`): LUỒNG NỀN TÍNH LẠI GPA VÀ LƯU TỆP ĐỊNH KỲ (`ScheduledExecutorService`)

### 1. File đã tạo
- `src/vn/dau/cntt/diem/nghiepvu/TacVuNenService.java` (`vn.dau.cntt.diem.nghiepvu`)
- `test/vn/dau/cntt/diem/CN06Test.java` (`vn.dau.cntt.diem`)

### 2. Giải thích chi tiết lớp `TacVuNenService`
- **Vai trò**: Tự động chạy định kỳ trên luồng nền để tính lại GPA toàn khoa (`capNhatCacheGpa`) và lưu dữ liệu xuống ổ đĩa (`luuDuLieu`).
- **Thuộc tính chính**:
  - `ScheduledExecutorService scheduler`: Bộ lập lịch thuộc `java.util.concurrent`.
  - `AtomicInteger soLanChay`: Bộ đếm an toàn luồng theo dõi số chu kỳ đã hoàn thành.
  - `volatile boolean dangChay`: Cờ trạng thái nhìn thấy ngay giữa các luồng (**Chương 4, trang 20**).
- **Phương thức chính**:
  - `batDau(long chuKyMs)`: Dùng `Executors.newSingleThreadScheduledExecutor(...)` tạo luồng daemon tên `"tac-vu-nen-gpa"`, lên lịch bằng `scheduleAtFixedRate(this::chayMotChuKyAnToan, chuKyMs, chuKyMs, TimeUnit.MILLISECONDS)`.
  - `chayMotChuKyAnToan()`: Bọc `try-catch` quanh `chayMotChuKy()` để nếu một lần ghi tệp gặp lỗi tạm thời thì không làm `ScheduledExecutorService` ngừng các chu kỳ tiếp theo.
  - `dung()` / `close()`: Gọi `scheduler.shutdown()`, chờ bằng `awaitTermination`, sau đó chạy lưu dữ liệu lần cuối trước khi tắt hẳn.
- **Liên hệ slide**: Mở rộng từ gói `java.util.concurrent` (**Chương 4, trang 22–27**), `volatile` (**Chương 4, trang 20**), `AutoCloseable` (**Chương 6, trang 18**).
- **Kết quả kiểm thử TDD**: `CN06Test` đạt **2/2**, hồi quy `CN01`–`CN05` đạt toàn bộ.

---

## CHỨC NĂNG 7 (`CN07`): BỘ XỬ LÝ GIAO THỨC LỆNH TCP (`BoXuLyLenh`)

### 1. File đã tạo
- `src/vn/dau/cntt/diem/mang/BoXuLyLenh.java` (`vn.dau.cntt.diem.mang`)
- `test/vn/dau/cntt/diem/CN07Test.java` (`vn.dau.cntt.diem`)

### 2. Giải thích chi tiết lớp `BoXuLyLenh`
- **Vai trò**: Đóng vai trò cầu nối giữa tầng mạng TCP và tầng nghiệp vụ/lưu trữ. Nhận 1 dòng văn bản từ client, phân tích và trả về `KetQuaLenh(List<String> cacDong, boolean dongKetNoi)`.
- **Kỹ thuật nổi bật (`switch expression` – Chương 6, trang 10)**:
  - Chuẩn hóa từ khóa lệnh (`NHAP`, `XEM`, `TOP`, `CSV`, `HELP`, `THOAT`) và điều phối trực tiếp qua `switch (tuKhoa) { case "NHAP" -> ... }`.
  - Dùng thêm `switch expression` trong `xuLyXem(...)` cho `SV` / `LOP`.
- **Bảo mật & xử lý biên**:
  - Bắt `DuLieuKhongHopLeException`, `KhongTimThayException`, `IOException` và trả về dòng `ERR|...`, bảo đảm dữ liệu sai từ một giảng viên không làm sập máy chủ.
  - Khi xuất CSV theo tên tệp tùy chọn (`CSV <tenTep>`), kiểm tra `tepDich.startsWith(thuMucGoc)` để chặn lỗi thoát thư mục (*path traversal* như `../`).
- **Kết quả kiểm thử TDD**: `CN07Test` đạt **3/3**, hồi quy `CN01`–`CN06` đạt toàn bộ.

---

## CHỨC NĂNG 8 (`CN08`): MÁY CHỦ TCP ĐA LUỒNG (`MayChuDiem`, `XuLyKetNoiClient`)

### 1. File đã tạo
- `src/vn/dau/cntt/diem/mang/XuLyKetNoiClient.java` (`vn.dau.cntt.diem.mang`)
- `src/vn/dau/cntt/diem/mang/MayChuDiem.java` (`vn.dau.cntt.diem.mang`)
- `test/vn/dau/cntt/diem/CN08Test.java` (`vn.dau.cntt.diem`)

### 2. Giải thích chi tiết
- **`XuLyKetNoiClient` (`implements Runnable`)**:
  - Mỗi kết nối `Socket` từ giảng viên được giao cho một đối tượng `XuLyKetNoiClient` chạy trong bể luồng của `MayChuDiem`.
  - Dùng `try-with-resources` mở `Socket`, `BufferedReader` (UTF-8), `PrintWriter(..., true, UTF-8)` (`autoFlush = true`).
  - Sau mỗi phản hồi từ `BoXuLyLenh`, gửi kèm dòng đánh dấu `<<END>>` (`MayChuDiem.DAU_KET_THUC`) để client biết chính xác điểm kết thúc phản hồi nhiều dòng.
- **`MayChuDiem` (`implements AutoCloseable`)**:
  - Dùng `ServerSocket` nhận kết nối và `ExecutorService` (`Executors.newFixedThreadPool`) để phục vụ nhiều giảng viên song song (*thread-per-connection*).
  - Tích hợp `TacVuNenService` (`ScheduledExecutorService`) tính lại GPA và lưu tệp định kỳ.
  - Hỗ trợ `napHoacTaoDuLieuMau` để tự nạp lại dữ liệu từ `data/` khi khởi động lại, hoặc tạo dữ liệu mẫu sẵn nếu chạy lần đầu.
  - Có `dung()` đóng `ServerSocket`, tắt pool và gọi `tacVuNen.dung()` lưu tệp lần cuối.
- **Liên hệ slide**: **Chương 5 (trang 12–23)** (`ServerSocket`, `Socket`, `auto-flush`, `ExecutorService`, `ClientHandler implements Runnable`), **Chương 6 (trang 18)** (`try-with-resources`).
- **Kết quả kiểm thử TDD**: `CN08Test` đạt **2/2**, hồi quy `CN01`–`CN07` đạt toàn bộ.

---

## CHỨC NĂNG 9 (`CN09`): MÁY KHÁCH TCP CONSOLE CHO GIẢNG VIÊN (`MayKhachGiangVien`)

### 1. File đã tạo
- `src/vn/dau/cntt/diem/giaodien/MayKhachGiangVien.java` (`vn.dau.cntt.diem.giaodien`)
- `test/vn/dau/cntt/diem/CN09Test.java` (`vn.dau.cntt.diem`)
- `test/vn/dau/cntt/diem/KiemThuTatCa.java` (`vn.dau.cntt.diem` – gộp toàn bộ 9 nhóm test)

### 2. Giải thích chi tiết lớp `MayKhachGiangVien`
- **Vai trò**: Giao diện console cho phép nhiều giảng viên mở các cửa sổ riêng, kết nối tới `MayChuDiem` qua `Socket(host, port)` và thao tác nhập/xem/thống kê điểm.
- **Phương thức chính**:
  - `chayPhien(BufferedReader banPhim, PrintStream manHinh)`:
    - Tách `BufferedReader` và `PrintStream` thành tham số (thay vì gắn cứng `System.in`/`System.out`) để dễ dàng kiểm thử tự động trong `CN09Test`.
    - Mở `Socket` trong `try-with-resources`, đọc lời chào, lặp đọc lệnh bàn phím (bỏ qua dòng trống), gửi sang server và gọi `docVaInPhanHoi(...)` đọc tới dòng `<<END>>`.
    - Bắt `IOException` để báo lỗi thân thiện khi máy chủ chưa bật hoặc mất kết nối.
- **Liên hệ slide**: **Chương 5 (trang 17–18)** (Echo client TCP đọc từ bàn phím, giao tiếp hai chiều qua `Socket`), **Chương 6 (trang 18)** (`try-with-resources`).
- **Kết quả kiểm thử TDD**: `CN09Test` đạt **2/2**, toàn bộ bộ kiểm thử `KiemThuTatCa` đạt **31/31 test, 0 lỗi**.

---

## CHỨC NĂNG 10 (`MỞ RỘNG TỰ CHỌN`): `THEM SV/HP`, `THONGKE` VÀ `CSV LOP`

### 1. File đã cập nhật / tạo
- `src/vn/dau/cntt/diem/nghiepvu/NghiepVuDiem.java`: thêm `thongKeXepLoai()`
- `src/vn/dau/cntt/diem/luutru/LuuTruTepService.java`: tách helper `xuatBangDiemCsvChoDanhSach(...)`, thêm `xuatBangDiemCsvTheoLop(...)`
- `src/vn/dau/cntt/diem/mang/BoXuLyLenh.java`: thêm `tachToken(...)` hỗ trợ ngoặc kép `"..."`, thêm nhánh `THEM`, `THONGKE` và `CSV LOP`
- `test/vn/dau/cntt/diem/CN10MoRongTest.java`: kiểm thử mở rộng (3 test case)

### 2. Giải thích chi tiết & câu hỏi ôn tập cho `CN03`–`CN10` (bổ sung theo Giai đoạn 8)

#### a) `NghiepVuDiem.thongKeXepLoai()` (`CN10`)
- **Mục đích**: Đếm số sinh viên ở từng bậc `GIOI`, `KHA`, `TRUNG_BINH`, `YEU`.
- **Liên hệ slide**: **Chương 2 (trang 35)** (`Collectors.groupingBy(..., Collectors.counting())`).
- **Vì sao dùng `EnumMap` sau bước `groupingBy`?** `groupingBy` chỉ tạo key cho những bậc có ít nhất 1 sinh viên; vòng lặp điền vào `EnumMap` bảo đảm cả 4 bậc luôn xuất hiện (với `0L` nếu chưa có ai đạt bậc đó).

#### b) `BoXuLyLenh.tachToken(String dongLenh)` (`CN10`)
- **Mục đích**: Cho phép nhập họ tên sinh viên hoặc tên học phần có dấu cách nằm trong dấu ngoặc kép (ví dụ `THEM SV SV08 "Nguyễn Thị Lan" K21C`), thay vì bị `split("\\s+")` cắt vỡ làm nhiều token.
- **Nếu bỏ `if (trongNgoacKep)` ở cuối vòng lặp thì sao?** Nếu người dùng gõ thiếu dấu ngoặc kép đóng, chuỗi vẫn bị coi là hợp lệ âm thầm thay vì báo lỗi `ERR|Thiếu dấu ngoặc kép đóng`.

#### c) Luồng tổng thể từ đầu đến cuối khi giảng viên chạy lệnh `NHAP` qua mạng
1. Giảng viên gõ lệnh trên `MayKhachGiangVien` (`Socket`).
2. `XuLyKetNoiClient` (chạy trên một luồng trong `ExecutorService` của `MayChuDiem`) đọc dòng qua `BufferedReader.readLine()`.
3. `BoXuLyLenh.xuLy` tách token, định tuyến bằng `switch expression` tới `xuLyNhap`, chuyển đổi điểm sang `double` và khởi tạo `record Diem` (compact constructor tự kiểm tra `[0, 10]`).
4. `KhoDuLieuDiem.nhapDiem` tìm `SinhVien`, lấy `ReentrantLock` riêng của lớp `sv.maLop()`, kiểm tra `HocPhan`, thêm hoặc ghi đè vào `Map<String, List<Diem>>`, rồi nhả khóa trong `finally`.
5. `NghiepVuDiem` tính lại GPA tích lũy, `HocLuc`, và kiểm tra `Optional<CanhBaoHocVu>`.
6. `XuLyKetNoiClient` gửi phản hồi kèm `<<END>>` về `MayKhachGiangVien` để hiển thị.
7. Song song đó, luồng nền `TacVuNenService` (`ScheduledExecutorService`) định kỳ cập nhật bộ đệm GPA và gọi `LuuTruTepService.luuDuLieu` ghi ra thư mục `data/`.

#### d) Tác động khi thay đổi đầu vào hoặc bỏ đoạn code quan trọng (`CN03`–`CN09`)
- **Nếu bỏ `try-catch` trong `TacVuNenService.chayMotChuKyAnToan()`**: Chỉ cần một lần lỗi I/O tạm thời, `ScheduledExecutorService` sẽ âm thầm ngừng vĩnh viễn mọi chu kỳ lưu tệp tiếp theo.
- **Nếu bỏ `DAU_KET_THUC` (`<<END>>`) trong giao thức TCP**: Với các lệnh trả nhiều dòng (`XEM`, `TOP`, `THONGKE`), `MayKhachGiangVien` không biết khi nào server đã gửi xong dòng cuối và sẽ bị treo ở `in.readLine()`.
- **Nếu thay đổi ngưỡng `HocLuc` hoặc `NGUONG_CANH_BAO_MAC_DINH`**: Chỉ cần sửa tại hằng số ở `HocLuc` / `NghiepVuDiem`, toàn bộ `XEM`, `TOP`, `THONGKE`, và xuất CSV tự động đồng bộ theo.

---

## CHỨC NĂNG 11 (`CN11` – KHẮC PHỤC LỖI ĐỒNG THỜI, MẠNG VÀ CSV)

### 1. Các lỗi đã khắc phục và file chỉnh sửa
1. **`KhoDuLieuDiem.java`** (Phòng tránh tranh chấp khi đổi lớp + deadlock):
   - Khi `themSinhVien` đổi lớp cho sinh viên đã tồn tại (`lopCu -> lopMoi`), giành 2 khóa `ReentrantLock` theo **thứ tự từ điển cố định** (`compareTo`, đúng nguyên tắc chống deadlock ở **Chương 4, trang 21**).
   - `nhapDiem` và `layDiemCuaSinhVien` dùng chung helper `thucThiVoiKhoaSinhVien(...)` để kiểm tra lại xem `maLop` của sinh viên có bị đổi trong lúc chờ khóa không; nếu đổi thì nhả khóa cũ và lấy khóa lớp mới.
2. **`MayKhachGiangVien.java`** (Phát hiện đứt kết nối giữa chừng):
   - Sửa `docVaInPhanHoi`: chỉ trả về `true` khi nhận đúng dấu hiệu kết thúc `<<END>>`; nếu `readLine()` trả `null` trước khi thấy `<<END>>` thì trả `false` để `chayPhien` in thông báo mất kết nối và thoát ngay.
3. **`XuLyKetNoiClient.java` & `MayChuDiem.java`** (Timeout kết nối treo & cổng bị chiếm):
   - Đặt `s.setSoTimeout(thoiGianChoMs)` (mặc định 300 giây) và bắt `SocketTimeoutException` để giải phóng luồng khi client treo quá lâu.
   - Bắt `BindException` và `IOException` tại `MayChuDiem.main` để báo lỗi tiếng Việt dễ hiểu khi cổng đã có chương trình khác sử dụng.
4. **`LuuTruTepService.java`** (Đọc CSV linh hoạt & chuẩn xác):
   - Trong `docCacDong`, chỉ bỏ qua dòng 1 khi cột đầu khớp với tên cột tiêu đề (`maSV` hoặc `maHP`), tránh bỏ sót dòng dữ liệu đầu tiên nếu tệp không có header.
   - Bổ sung `tachDongCsv` hỗ trợ đầy đủ giá trị chứa dấu phẩy được bao trong dấu ngoặc kép `"..."` và cặp ngoặc kép thoát `""`.
5. **Kiểm thử tái hiện (`CN11SuaLoiTest.java`)**: Cả 4 ca kiểm thử đều đạt (**4/4**).
