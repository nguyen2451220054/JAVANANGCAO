# GIẢI THÍCH CHI TIẾT TỪNG ĐOẠN CODE – ĐỀ TÀI 2 (AJP201)

Tài liệu này giải thích từng tệp và từng đoạn mã quan trọng trong **17 tệp Java** thuộc gói `vn.dau.cntt.diem` (kèm liên kết tới slide thuyết trình Canva: https://canva.link/dzw9ji7mpixjz9q).

---

## Tổng quan 5 tầng & 17 tệp mã nguồn

```text
giaodien (1 tệp) : MayKhachGiangVien
    ↓ TCP Socket (chuỗi lệnh + dấu kết thúc <<END>>)
mang (3 tệp)     : MayChuDiem  ->  XuLyKetNoiClient  ->  BoXuLyLenh
                                                            ↓
nghiepvu (2 tệp) : NghiepVuDiem, TacVuNenService  <---------+
    ↓                                                       ↓
luutru (2 tệp)   : KhoDuLieuDiem (Map + ReentrantLock), LuuTruTepService (CSV UTF-8)
    ↓
model (9 tệp)    : SinhVien, HocPhan, Diem, KetQuaSinhVien, CanhBaoHocVu,
                   HocLuc, KiemTraDuLieu, DuLieuKhongHopLeException, KhongTimThayException
```

---

## TẦNG 1: `model` (9 tệp)

### 1. `DuLieuKhongHopLeException.java` (dòng 1–15) & `KhongTimThayException.java` (dòng 1–15)
- **Đoạn khai báo lớp (`extends RuntimeException`)**: Định nghĩa hai ngoại lệ miền riêng thay cho ngoại lệ chung chung. Kế thừa `RuntimeException` (unchecked) giúp tầng `model` và `luutru` ném lỗi ngay khi phát hiện sai phạm mà không làm rối chữ ký các biểu thức lambda trong `Streams` hay `Function`.
- **Hai hàm dựng `(String thongDiep)` và `(String thongDiep, Throwable nguyenNhan)`**: Hàm dựng 2 tham số giữ nguyên nguyên nhân gốc (`cause`), ví dụ khi bọc `NumberFormatException` trong `BoXuLyLenh` (dòng 320, 355) hoặc `LuuTruTepService` (dòng 262, 270).

### 2. `KiemTraDuLieu.java` (dòng 1–38)
- **Dòng 8–9 (`private KiemTraDuLieu()`)**: Ngăn khởi tạo đối tượng vì đây là lớp tiện ích thuần `static`.
- **Dòng 14–27 (`chuanHoaChuoi`)**:
  - Kiểm tra `giaTri == null` → ném `DuLieuKhongHopLeException`.
  - Gọi `giaTri.strip()` cắt khoảng trắng hai đầu (hỗ trợ Unicode tốt hơn `trim()`).
  - Nếu rỗng hoặc chứa `,`, `|`, `\n`, `\r` → ném lỗi ngay để ngăn dữ liệu phá vỡ định dạng giao thức TCP (`OK|...`, `ERR|...`) và tệp CSV.
- **Dòng 32–37 (`kiemTraDiem`)**:
  - Kiểm tra `!Double.isFinite(diem)` **trước** `diem < 0.0 || diem > 10.0`. Nếu bỏ `isFinite`, giá trị `Double.NaN` sẽ cho kết quả `false` ở cả hai phép so sánh `< 0.0` và `> 10.0` và lọt qua kiểm tra.

### 3. `SinhVien.java` (dòng 1–13)
- **Dòng 6 (`public record SinhVien(String maSV, String hoTen, String maLop)`)**: Tạo bản ghi bất biến (`private final` các trường, tự sinh `equals`, `hashCode`, `toString`, getter `maSV()`, `hoTen()`, `maLop()`). Nhờ bất biến, đối tượng `SinhVien` đọc đồng thời từ nhiều luồng không bị thay đổi trạng thái giữa chừng.
- **Dòng 8–12 (compact constructor)**: Chuẩn hóa và kiểm tra cả 3 chuỗi qua `KiemTraDuLieu.chuanHoaChuoi` trước khi Java gán vào trường `final`.

### 4. `HocPhan.java` (dòng 1–15)
- **Dòng 8–14**: Chuẩn hóa `maHP`, `tenHP` và kiểm tra `soTinChi <= 0` → ném `DuLieuKhongHopLeException`, bảo đảm mẫu số tổng tín chỉ khi tính GPA không bao giờ âm hoặc bằng `0` do học phần lỗi.

### 5. `Diem.java` (dòng 1–35)
- **Dòng 14–16 (`TRONG_SO_CHUYEN_CAN = 0.1`, `TRONG_SO_GIUA_KY = 0.3`, `TRONG_SO_CUOI_KY = 0.6`)**: Tách trọng số thành hằng `static final` dùng chung.
- **Dòng 18–25 (compact constructor)**: Chuẩn hóa `maSV`, `maHP`, `hocKy` và kiểm tra 3 đầu điểm trong `[0.0, 10.0]`.
- **Dòng 30–34 (`tinhDiemTongKet`)**: Trả về `0.1 * chuyenCan + 0.3 * giuaKy + 0.6 * cuoiKy`.

### 6. `HocLuc.java` (dòng 1–56)
- **Dòng 6–18**: `enum` mang dữ liệu (`nguong`, `tenHienThi`) gồm 4 bậc: `GIOI(8.0, "Giỏi")`, `KHA(6.5, "Khá")`, `TRUNG_BINH(5.0, "Trung bình")`, `YEU(0.0, "Yếu")`.
- **Dòng 31–43 (`tu(double gpa)`)**: Kiểm tra `gpa` hợp lệ rồi so sánh từ ngưỡng cao xuống thấp (`>= 8.0` → `>= 6.5` → `>= 5.0` → `YEU`).
- **Dòng 48–55 (`moTaChiTiet`)**: Dùng `switch expression` (`->`) ánh xạ từng hằng số sang mô tả chi tiết, không cần `break` và được trình biên dịch kiểm tra đủ mọi nhánh `enum`.

### 7. `KetQuaSinhVien.java` (dòng 1–17) & `CanhBaoHocVu.java` (dòng 1–31)
- **`KetQuaSinhVien` (dòng 8–16)**: Gói `SinhVien`, `gpa` và `HocLuc`, kiểm tra khác `null` và `gpa` hợp lệ; phục vụ xếp hạng Top 3 và thống kê xếp loại.
- **`CanhBaoHocVu` (dòng 16–30)**: Lưu 2 kỳ liên tiếp dưới ngưỡng (`kyTruoc`, `gpaKyTruoc`, `kySau`, `gpaKySau`, `nguong`); `taoThongDiep()` định dạng chuỗi `Locale.US` dùng dấu chấm thập phân nhất quán.

---

## TẦNG 2: `luutru` (2 tệp)

### 8. `KhoDuLieuDiem.java` (dòng 1–198)
- **Dòng 24–27**: Dùng 4 `ConcurrentHashMap`: `sinhVienMap`, `hocPhanMap`, `diemTheoSinhVien` (`Map<String, List<Diem>>`), và `khoaTheoLop` (`Map<String, ReentrantLock>`).
- **Dòng 32–35 (`layKhoaTheoLop`)**: Dùng `khoaTheoLop.computeIfAbsent(maLopSach, k -> new ReentrantLock())` để lấy hoặc tạo đúng **1 đối tượng khóa duy nhất cho mỗi lớp** một cách nguyên tử.
- **Dòng 37–81 (`themSinhVien`)**:
  - **Dòng 44–56 (thêm mới hoặc giữ nguyên lớp)**: Lấy khóa của `sv.maLop()`, sau khi vào khóa kiểm tra lại `sinhVienMap.get(sv.maSV())` phòng trường hợp luồng khác vừa chen vào đổi lớp; nếu khớp thì ghi `sinhVienMap.put` và khởi tạo danh sách điểm rỗng nếu chưa có.
  - **Dòng 57–78 (đổi lớp sinh viên `lopCu` → `sv.maLop()`)**: Giành cả 2 `ReentrantLock` theo **thứ tự từ điển cố định** (`lopDau` `<=` `lopSau` qua `compareTo`) rồi mới cập nhật, loại bỏ hoàn toàn nguy cơ deadlock AB–BA khi hai luồng đổi lớp ngược chiều nhau.
- **Dòng 125–142 (`nhapDiem`)**:
  - Gọi `thucThiVoiKhoaSinhVien(diem.maSV(), ...)`. Bên trong vùng khóa của lớp: kiểm tra `HocPhan` tồn tại (`layHocPhanBatBuoc`), duyệt `List<Diem>` xem có bản ghi trùng `(maHP, hocKy)` không; nếu có thì `ds.set(i, diem)` (ghi đè), ngược lại `ds.add(diem)`.
- **Dòng 147–171 (`layDiemCuaSinhVien` & `thucThiVoiKhoaSinhVien`)**:
  - `thucThiVoiKhoaSinhVien` khóa đúng theo lớp của sinh viên và **kiểm tra lại** `svHienTai.maLop().equals(sv.maLop())` sau khi giành khóa (nếu sinh viên vừa đổi lớp trong lúc chờ, vòng `while (true)` tự nhả khóa cũ và lấy khóa lớp mới).
  - `layDiemCuaSinhVien` trả về `List.copyOf(ds)` (bản sao bất biến) nên không bao giờ phát sinh `ConcurrentModificationException` khi vừa đọc vừa ghi.
- **Dòng 184–190 (`layBanSaoTatCaDiem`)**: Chụp toàn bộ bảng điểm sang `Map.copyOf(...)` an toàn cho tác vụ lưu tệp nền.

### 9. `LuuTruTepService.java` (dòng 1–284)
- **Dòng 52–86 (`luuDuLieu`)**: Dưới khóa `synchronized (khoaGhiTep)`, tạo thư mục `data/` nếu chưa có, xuất 3 tệp `sinhvien.csv`, `hocphan.csv`, `diem.csv` chuẩn UTF-8 và `Locale.US`.
- **Dòng 91–122 (`napDuLieu`)**: Nếu cả 3 tệp chưa tồn tại thì trả `false`; ngược lại xóa kho cũ, đọc từng dòng và dựng lại toàn bộ `SinhVien`, `HocPhan`, `Diem`.
- **Dòng 127–184 (`xuatBangDiemCsv`, `xuatBangDiemCsvTheoLop`, `xuatBangDiemCsvChoDanhSach`)**: Hỗ trợ xuất toàn khoa (sắp theo `maLop`, `maSV`) hoặc lọc riêng một lớp; gọi `escapeCsv` bọc ngoặc kép nếu giá trị chứa dấu `,` hoặc `"`.
- **Dòng 186–199 (`ghiTepAnToan`)**: Ghi trước ra tệp tạm `<tên>.tmp` bằng `try-with-resources` (`BufferedWriter` UTF-8) rồi mới gọi `Files.move(tepTam, tepDich, StandardCopyOption.REPLACE_EXISTING)`, tránh hỏng dữ liệu thật nếu tiến trình ngắt giữa chừng.
- **Dòng 201–256 (`docCacDong` & `tachDongCsv`)**:
  - Dòng 216: chỉ bỏ dòng 1 nếu cột đầu khớp tiêu đề (`maSV` hoặc `maHP`), tránh bỏ sót sinh viên đầu tiên khi tệp không có dòng tiêu đề.
  - `tachDongCsv` (dòng 231–256): phân tách từng ký tự theo trạng thái `trongNgoacKep`, xử lý cặp ngoặc kép thoát `""`, và ném lỗi nếu thiếu dấu `"` đóng.

---

## TẦNG 3: `nghiepvu` (2 tệp)

### 10. `NghiepVuDiem.java` (dòng 1–212)
- **Dòng 48–60 (`tinhGpaTuDanhSach`)**: Hàm dùng chung tính tổng `diemTongKet * soTinChi` chia `tongTinChi` (trả `0.0` nếu chưa có điểm để tránh chia cho 0).
- **Dòng 65–82 (`tinhGpaTichLuy`, `tinhGpaTheoKy`)**: `tinhGpaTheoKy` dùng `Collectors.groupingBy(Diem::hocKy, TreeMap::new, Collectors.toList())` để gom điểm theo kỳ và giữ học kỳ theo thứ tự tăng dần (`2024-1`, `2024-2`, ...).
- **Dòng 102–108 (`tinhTrungBinhTheoLop`)**: Dùng đúng kỹ thuật bắt buộc `Collectors.groupingBy(SinhVien::maLop, TreeMap::new, Collectors.averagingDouble(sv -> tinhGpaTichLuy(sv.maSV())))`.
- **Dòng 113–144 (`layTop3MoiLop`, `layTop3TheoLop`)**: Dùng `SAP_XEP_TOP` (dòng 30–32: sắp GPA giảm dần, bằng GPA thì `maSV` tăng dần) và `.limit(3).toList()`.
- **Dòng 149–164 (`capNhatCacheGpa`)**: Tính lại GPA từng sinh viên và trung bình lớp vào `ConcurrentHashMap` phục vụ luồng nền.
- **Dòng 169–197 (`kiemTraCanhBaoHocVu`)**: Duyệt các cặp học kỳ liền kề `(i, i + 1)` trong `TreeMap`; chỉ khi **hai kỳ liên tiếp** cùng `< nguong` (mặc định `5.0`) mới trả về `Optional.of(new CanhBaoHocVu(...))`, còn lại trả `Optional.empty()`.
- **Dòng 202–211 (`thongKeXepLoai`)**: Dùng `Collectors.groupingBy(KetQuaSinhVien::hocLuc, Collectors.counting())` rồi điền đủ 4 bậc vào `EnumMap` (bảo đảm bậc có `0` sinh viên vẫn hiển thị).

### 11. `TacVuNenService.java` (dòng 1–113)
- **Dòng 40–54 (`batDau`)**: Chống gọi trùng bằng `if (dangChay) return;`, tạo luồng daemon `"tac-vu-nen-gpa"` qua `Executors.newSingleThreadScheduledExecutor`, chạy `scheduleAtFixedRate` theo chu kỳ `chuKyMs` (mặc định `5000 ms`).
- **Dòng 63–76 (`chayMotChuKy` & `chayMotChuKyAnToan`)**: Cập nhật cache GPA và lưu toàn bộ dữ liệu xuống `data/`. Bọc `try-catch` trong `chayMotChuKyAnToan` vì theo cơ chế của `ScheduledExecutorService`, chỉ cần một lần văng exception không bắt thì lịch định kỳ sẽ tự ngừng vĩnh viễn.
- **Dòng 81–99 (`dung`)**: Đặt `dangChay = false`, tắt `scheduler` (`awaitTermination` 3 giây), rồi chạy `chayMotChuKyAnToan()` **lần cuối** để không mất dữ liệu trước khi thoát JVM.

---

## TẦNG 4: `mang` (3 tệp)

### 12. `BoXuLyLenh.java` (dòng 1–373)
- **Dòng 33–37 (`record KetQuaLenh`)**: Gói danh sách dòng phản hồi (`List.copyOf`) và cờ `dongKetNoi` báo khi client gửi `THOAT`.
- **Dòng 55–81 (`xuLy`)**: Kiểm tra lệnh rỗng, tách token qua `tachToken`, chuẩn hóa từ khóa chữ hoa rồi định tuyến bằng **`switch expression`**: `NHAP`, `THEM`, `XEM`, `TOP`, `THONGKE`/`STATS`, `CSV`, `HELP`, `THOAT`/`QUIT`/`EXIT`. Bắt `DuLieuKhongHopLeException`, `KhongTimThayException`, `IOException` để trả `ERR|...` thay vì sập server.
- **Dòng 83–112 (`xuLyThem`)**: Xử lý `THEM SV <maSV> "<hoTen>" <maLop>` và `THEM HP <maHP> "<tenHP>" <soTinChi>`.
- **Dòng 128–154 (`xuLyNhap`)**: Chuyển 3 điểm sang `double`, tạo `Diem`, gọi `kho.nhapDiem(diem)`, tính ngay GPA mới + `HocLuc` và đính kèm cảnh báo học vụ nếu `Optional.isPresent()`.
- **Dòng 156–242 (`xuLyXem`)**: Hỗ trợ `XEM SV <maSV>` (hoặc gõ nhanh `XEM <maSV>`), `XEM LOP <maLop>`, `XEM ALL`.
- **Dòng 244–283 (`xuLyTop`)**: Hỗ trợ `TOP`, `TOP ALL` (mọi lớp) và `TOP <maLop>` (một lớp), in kèm GPA trung bình lớp.
- **Dòng 285–314 (`xuLyCsv` & `kiemTraDuongDanCsv`)**: Hỗ trợ `CSV [tenTep]` và `CSV LOP <maLop> [tenTep]`; kiểm tra `!tepDich.startsWith(thuMucGoc)` để **chặn lỗ hổng path traversal** (như `CSV ../secret.csv`).
- **Dòng 324–349 (`tachToken`)**: Tách theo khoảng trắng nhưng giữ nguyên cụm trong dấu ngoặc kép `"..."`, báo lỗi ngay nếu thiếu dấu `"` đóng.

### 13. `XuLyKetNoiClient.java` (dòng 1–74)
- **Dòng 35–66 (`run`)**:
  - Mở `Socket`, `BufferedReader` (UTF-8) và `PrintWriter(..., true, UTF-8)` trong `try-with-resources`.
  - Dòng 45–47: đặt `s.setSoTimeout(thoiGianChoMs)` (mặc định `300_000 ms` = 5 phút) để tự ngắt kết nối nếu client treo giữ luồng quá lâu (`SocketTimeoutException`).
  - Dòng 49–60: gửi lời chào, lặp đọc `in.readLine()` tới khi `null` (client đóng kết nối đột ngột) hoặc `ketQua.dongKetNoi()` là `true`; mỗi lần gửi phản hồi đều kết thúc bằng dòng `<<END>>` (`MayChuDiem.DAU_KET_THUC`).

### 14. `MayChuDiem.java` (dòng 1–270)
- **Dòng 63–91**: Kiểm tra cổng `[0, 65535]`, số luồng `> 0`, chu kỳ nền `> 0`, timeout `>= 0` và khởi tạo `NghiepVuDiem`, `TacVuNenService`, `BoXuLyLenh`.
- **Dòng 97–147 (`khoiDongKhongChan`, `khoiDong`, `vongLapAccept`)**: Tạo `ServerSocket(cong)`, bể luồng `Executors.newFixedThreadPool(20)`, khởi động `TacVuNenService`, rồi chạy vòng `serverSocket.accept()` nộp mỗi kết nối mới cho `XuLyKetNoiClient`. Dùng `dangChay` (`volatile`) để phân biệt lỗi socket do chủ động dừng server (`dung()`) với lỗi mạng thật.
- **Dòng 164–192 (`dung`, `close`)**: Đặt `dangChay = false`, đóng `ServerSocket`, tắt bể luồng `pool`, rồi gọi `tacVuNen.dung()` lưu tệp lần cuối.
- **Dòng 198–227 (`napHoacTaoDuLieuMau`)**: Thử nạp từ `data/`; nếu chưa có tệp nào thì tạo sẵn 3 học phần (`IT101`–`IT103`), 7 sinh viên (`SV01`–`SV07`, thuộc `K21A`, `K21B`) và 9 bản ghi điểm (trong đó `SV03` cố ý có 2 kỳ liên tiếp `< 5.0` để demo cảnh báo học vụ) rồi lưu xuống đĩa.
- **Dòng 229–269 (`main`)**: Hỗ trợ tham số `--khoi-tao-data` (xuất CSV mẫu rồi thoát không mở cổng) hoặc tham số cổng tùy chọn; đăng ký ShutdownHook `may-chu-shutdown` để khi nhấn `Ctrl + C` tự động lưu dữ liệu; bắt `BindException` báo lỗi thân thiện khi cổng đã bị tiến trình khác chiếm.

---

## TẦNG 5: `giaodien` (1 tệp)

### 15. `MayKhachGiangVien.java` (dòng 1–103)
- **Dòng 36–75 (`chayPhien`)**:
  - Nhận `BufferedReader banPhim` và `PrintStream manHinh` từ ngoài thay vì gắn cứng `System.in`/`System.out`, giúp `CN09Test` và `CN11SuaLoiTest` kiểm thử tự động dễ dàng.
  - Kết nối `Socket(host, port)` trong `try-with-resources`, đọc lời chào ban đầu; lặp hiện dấu nhắc `Lệnh > `, bỏ qua dòng trống, gửi lệnh qua `out.println(lenh)`, đọc phản hồi và kiểm tra từ khóa thoát (`THOAT`, `QUIT`, `EXIT`).
  - Bắt `IOException` báo lỗi thân thiện khi server chưa bật hoặc rớt mạng.
- **Dòng 77–86 (`docVaInPhanHoi`)**: Đọc từng dòng từ server và in ra màn hình cho tới khi gặp `MayChuDiem.DAU_KET_THUC` (`<<END>>`) thì trả `true`. Nếu `in.readLine()` trả `null` trước khi thấy `<<END>>` (server ngắt giữa chừng) thì trả `false` để `chayPhien` thông báo mất kết nối và thoát sạch.
- **Dòng 88–102 (`main`)**: Nhận `<host> <port>` từ dòng lệnh (mặc định `localhost:5000`), thiết lập `System.in`/`System.out` chuẩn UTF-8 rồi chạy phiên tương tác.
