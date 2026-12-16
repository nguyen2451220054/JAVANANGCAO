# CÂU HỎI ÔN TẬP VÀ BẢO VỆ ĐỒ ÁN AJP201 – ĐỀ TÀI 2

Tài liệu tổng hợp các câu hỏi giảng viên thường hỏi khi bảo vệ Đề tài **Đ02 – Quản lý điểm sinh viên một khoa** cùng gợi ý trả lời ngắn gọn, đúng trọng tâm.

---

## Phần 1. Câu hỏi về Thiết kế Hệ thống & Kiến trúc

**Câu 1: Hệ thống của em được tổ chức theo mấy tầng? Vì sao lại tách như vậy?**
- **Trả lời**: Hệ thống chia thành 5 tầng: `model` (thực thể, `enum`, ngoại lệ) → `luutru` (kho bộ nhớ + lưu tệp) → `nghiepvu` (tính GPA, thống kê Streams, cảnh báo, tác vụ nền) → `mang` (máy chủ TCP đa luồng, bộ xử lý lệnh) → `giaodien` (client console). Tách tầng giúp tầng nghiệp vụ không phụ thuộc vào giao diện hay TCP `Socket`, dễ viết kiểm thử độc lập và bảo trì từng phần.

**Câu 2: Giao thức giữa `MayKhachGiangVien` và `MayChuDiem` hoạt động thế nào khi một lệnh trả về nhiều dòng (như `XEM`, `TOP`)?**
- **Trả lời**: Mỗi dòng lệnh kết thúc bằng ký tự xuống dòng `\n`. Khi trả lời, máy chủ gửi lần lượt từng dòng nội dung rồi kết thúc bằng một dòng đánh dấu cố định `<<END>>` (`MayChuDiem.DAU_KET_THUC`). Client đọc liên tục bằng `readLine()` tới khi gặp `<<END>>` thì dừng đọc phản hồi của lệnh đó và cho phép người dùng nhập lệnh tiếp.

---

## Phần 2. Câu hỏi về Lớp, Phương thức và Kiến thức Java 21 (theo 6 slide)

**Câu 3: Vì sao đề yêu cầu dùng `record SinhVien`? `record` khác gì với `class` truyền thống?**
- **Trả lời** *(Chương 6, trang 6–7 & 22)*: `record` tự động sinh các trường `private final`, hàm dựng, phương thức đọc (`maSV()`, `hoTen()`, `maLop()`), `equals()`, `hashCode()` và `toString()`. Quan trọng nhất là `record` **bất biến** (immutable), nên an toàn khi chia sẻ giữa nhiều luồng TCP và luồng nền mà không sợ bị thay đổi ngầm trạng thái.

**Câu 4: Em kiểm tra dữ liệu hợp lệ trong `record` ở đâu và cơ chế chạy như thế nào?**
- **Trả lời** *(Chương 6, trang 8)*: Em dùng **compact constructor** (ví dụ `public SinhVien { ... }`), gọi `KiemTraDuLieu.chuanHoaChuoi(...)` và `KiemTraDuLieu.kiemTraDiem(...)`. Compact constructor chạy *trước* khi Java gán giá trị vào các trường `final` của `record`. Đồng thời em dùng `Double.isFinite(...)` để chặn cả `NaN` và `Infinity`.

**Câu 5: Em dùng `enum HocLuc` như thế nào? Tại sao không dùng `if-else` viết rời rạc ngoài service?**
- **Trả lời** *(Chương 6, trang 15)*: `HocLuc` là enum nâng cao mang trường `nguong` (`8.0`, `6.5`, `5.0`, `0.0`), `tenHienThi`, phương thức tĩnh `HocLuc.tu(double gpa)` và `moTaChiTiet()` dùng `switch expression`. Gom ngưỡng và hành vi vào chính `enum` giúp tránh lặp lại quy tắc xếp loại ở nhiều nơi.

**Câu 6: Em đã dùng `switch expression` ở đâu trong dự án? Nó khác `switch` truyền thống điểm nào?**
- **Trả lời** *(Chương 6, trang 10)*: Dùng trong `BoXuLyLenh.xuLy(...)` (điều phối `NHAP`, `XEM`, `TOP`, `CSV`, `HELP`, `THOAT`), `BoXuLyLenh.xuLyXem(...)`, và `HocLuc.moTaChiTiet()`. `switch expression` dùng mũi tên `->`, không bị *fall-through* (rơi xuyên nhánh), và trả về trực tiếp một giá trị biểu thức.

**Câu 7: Đoạn code `groupingBy` với `averagingDouble` nằm ở đâu và hoạt động thế nào?**
- **Trả lời** *(Chương 2, trang 35–36 & 39)*: Nằm ở `NghiepVuDiem.tinhTrungBinhTheoLop()`:
  `kho.layTatCaSinhVien().stream().collect(Collectors.groupingBy(SinhVien::maLop, TreeMap::new, Collectors.averagingDouble(sv -> tinhGpaTichLuy(sv.maSV()))))`.
  Stream gom các `SinhVien` có cùng `maLop` vào từng nhóm của `TreeMap` (sắp theo tên lớp), sau đó bộ gom hạ nguồn `averagingDouble` tính trung bình cộng GPA của các sinh viên trong lớp đó.

**Câu 8: Phần mở rộng cảnh báo học vụ hoạt động ra sao và vì sao trả về `Optional<CanhBaoHocVu>`?**
- **Trả lời** *(Chương 6, trang 13–14)*: `NghiepVuDiem.kiemTraCanhBaoHocVu(...)` tính GPA theo từng học kỳ vào `TreeMap` (tự sắp theo thứ tự học kỳ tăng dần), rồi duyệt các cặp 2 kỳ **liền kề** `(i, i+1)`. Nếu cả 2 kỳ cùng `< 5.0` thì trả về `Optional.of(...)`; nếu không hoặc chưa đủ 2 kỳ thì trả về `Optional.empty()`. Trả về `Optional` giúp tránh trả `null` (tránh `NullPointerException`) và buộc nơi gọi xử lý tường minh bằng `.map(...)`, `.orElse(...)`, `.ifPresent(...)`.

---

## Phần 3. Câu hỏi về Đa luồng, Khóa theo lớp và Mạng TCP

**Câu 9: Tại sao nhập điểm đồng thời phải khóa theo lớp? Em cài đặt khóa này như thế nào?**
- **Trả lời** *(Chương 4, trang 15–19 & Chương 5, trang 23)*: Trong `KhoDuLieuDiem`, em dùng `ConcurrentHashMap<String, ReentrantLock> khoaTheoLop`. Mỗi `maLop` có đúng 1 `ReentrantLock` riêng lấy qua `computeIfAbsent`. Khi hai giảng viên cùng nhập điểm cho **cùng 1 lớp**, luồng thứ hai phải chờ luồng thứ nhất gọi `lock.unlock()` trong khối `finally` để tránh *race condition* làm hỏng `List<Diem>`. Ngược lại, khi nhập cho **hai lớp khác nhau**, hai khóa khác nhau nên chạy song song thực sự.

**Câu 10: Điều gì xảy ra nếu có lỗi bên trong khối khóa (ví dụ không tìm thấy học phần)?**
- **Trả lời**: Vì `lock.unlock()` luôn đặt trong khối `finally`, dù `layHocPhanBatBuoc` ném `KhongTimThayException` thì khóa vẫn luôn được giải phóng, không gây treo lớp (deadlock/starvation).

**Câu 11: Máy chủ TCP phục vụ nhiều giảng viên cùng lúc bằng cơ chế nào? Tại sao dùng bể luồng `ExecutorService`?**
- **Trả lời** *(Chương 5, trang 20–23)*: `MayChuDiem` dùng mô hình *thread-per-connection*: luồng chính chỉ chạy `serverSocket.accept()`, nhận `Socket` rồi giao cho `XuLyKetNoiClient implements Runnable` chạy trên `Executors.newFixedThreadPool(...)`. Dùng bể luồng giúp tái sử dụng luồng và giới hạn số luồng tối đa, tránh trường hợp quá nhiều kết nối sinh hàng nghìn `Thread` gây quá tải máy chủ.

**Câu 12: Luồng nền `ScheduledExecutorService` trong `TacVuNenService` có bẫy gì cần chú ý?**
- **Trả lời**: Nếu tác vụ truyền vào `scheduleAtFixedRate` ném ra một ngoại lệ không được bắt (`unchecked exception`), `ScheduledExecutorService` sẽ âm thầm **ngừng chạy** toàn bộ các chu kỳ sau đó. Do vậy trong `TacVuNenService.chayMotChuKyAnToan()`, em luôn bọc `try-catch` để ghi log nếu gặp lỗi I/O tạm thời mà không làm chết luồng nền.

---

## Phần 4. Câu hỏi về Xử lý lỗi, Đóng tài nguyên và Kiểm thử

**Câu 13: Chương trình đóng tài nguyên (`Socket`, tệp, luồng) như thế nào để tránh rò rỉ?**
- **Trả lời** *(Chương 6, trang 18; Chương 5, trang 16)*: Tất cả luồng đọc/ghi tệp (`BufferedReader`, `BufferedWriter`) và kết nối `Socket` trong `XuLyKetNoiClient` và `MayKhachGiangVien` đều dùng `try-with-resources`. `MayChuDiem` và `TacVuNenService` cài `AutoCloseable`, và `MayChuDiem.main` có gắn *shutdown hook* để lưu dữ liệu lần cuối và đóng mọi tài nguyên khi tắt máy chủ.

**Câu 14: Khi có người cố tình gửi lệnh `CSV ../../test.csv` hoặc nhập chữ `"abc"` vào điểm thì sao?**
- **Trả lời**:
  - `BoXuLyLenh.parseDiem` bắt `NumberFormatException` và ném `DuLieuKhongHopLeException` kèm nguyên nhân gốc, trả về `ERR|...` chứ không làm sập luồng phục vụ client.
  - `BoXuLyLenh.xuLyCsv` chuẩn hóa đường dẫn bằng `.normalize()` và kiểm tra `tepDich.startsWith(thuMucGoc)` để chặn lỗ hổng thoát thư mục (*path traversal*).

---

## Phần 5. Trả lời nhanh khi giảng viên hỏi: "Đoạn này có tác dụng gì? Nếu xóa đi thì sao?"

Khi giảng viên chỉ vào một đoạn code bất kỳ, hãy trả lời theo 3 bước: **(1) Mục đích 1 câu → (2) Hậu quả cụ thể nếu xóa → (3) Ca kiểm thử chứng minh**.

| Tệp & vị trí | Đoạn code quan trọng | Tác dụng | Hậu quả nếu xóa / viết sai |
|---|---|---|---|
| `KiemTraDuLieu.java` (L32–36) | `Double.isFinite(diem)` | Chặn `NaN` và `Infinity` trước khi xét `[0, 10]` | `NaN < 0` và `NaN > 10` đều `false`, nên `NaN` lọt qua và làm hỏng GPA |
| `KiemTraDuLieu.java` (L22–25) | Chặn `,`, `\|`, `\n`, `\r` | Ngăn dữ liệu chứa ký tự phân tách CSV / TCP | Tên hoặc mã có dấu `,` hay xuống dòng làm lệch cột CSV / vỡ gói `OK\|...` |
| `KhoDuLieuDiem.java` (L34) | `khoaTheoLop.computeIfAbsent(...)` | Cấp nguyên tử đúng 1 `ReentrantLock` cho mỗi lớp | Dùng `if (!containsKey) put` có thể sinh 2 khóa khác nhau → mất cập nhật |
| `KhoDuLieuDiem.java` (L158–169) | `lock.unlock()` trong `finally` | Luôn nhả khóa dù bên trong văng `KhongTimThayException` | Gặp lỗi tìm học phần sẽ giữ khóa vĩnh viễn → treo cả lớp |
| `KhoDuLieuDiem.java` (L58–78, L154–171) | Khóa 2 lớp theo `compareTo` & re-check `maLop` | Chống deadlock khi đổi lớp và tránh khóa nhầm lớp cũ | Vừa đổi lớp vừa `nhapDiem` đồng thời có thể deadlock hoặc mất đồng bộ |
| `KhoDuLieuDiem.java` (L150) | `List.copyOf(ds)` | Trả bản sao bất biến cho luồng đọc (`NghiepVuDiem`, CSV) | Trả `ArrayList` gốc sẽ ném `ConcurrentModificationException` khi vừa đọc vừa ghi |
| `LuuTruTepService.java` (L191–198) | Ghi `.tmp` rồi `Files.move(..., REPLACE_EXISTING)` | Ghi tệp nguyên tử | Ghi thẳng tệp chính nếu ngắt giữa chừng sẽ làm hỏng dữ liệu CSV |
| `LuuTruTepService.java` (L216–219) | Kiểm tra cột đầu khớp tiêu đề rồi mới bỏ dòng 1 | Hỗ trợ cả CSV có và không có dòng tiêu đề | Luôn bỏ qua dòng 1 sẽ mất sinh viên/học phần đầu tiên khi file không header |
| `NghiepVuDiem.java` (L59) | `tongTinChi == 0 ? 0.0 : ...` | Xử lý sinh viên mới chưa có điểm | Chia `0.0 / 0` ra `NaN` → `HocLuc.tu(NaN)` ném lỗi ở `XEM`/`TOP`/`THONGKE` |
| `NghiepVuDiem.java` (L76–81) | `TreeMap` trong `tinhGpaTheoKy` | Giữ các học kỳ sắp tăng dần (`2024-1`, `2024-2`, ...) | Dùng `HashMap` làm đảo thứ tự kỳ → cảnh báo **2 kỳ liên tiếp** bị sai |
| `TacVuNenService.java` (L69–76) | `try-catch` trong `chayMotChuKyAnToan()` | Bắt lỗi I/O tạm thời của luồng nền | Nếu văng exception không bắt, `ScheduledExecutorService` ngừng hẳn các chu kỳ sau |
| `MayChuDiem.java` (L30), `XuLyKetNoiClient.java` (L72), `MayKhachGiangVien.java` (L80) | Dòng đánh dấu `<<END>>` (`DAU_KET_THUC`) | Báo kết thúc phản hồi nhiều dòng (`XEM`, `TOP`, `THONGKE`) | Client không biết server đã gửi xong chưa → treo ở `in.readLine()` |
| `XuLyKetNoiClient.java` (L45–47) | `s.setSoTimeout(thoiGianChoMs)` | Tự đóng kết nối treo quá 300 giây | 20 client treo sẽ chiếm cạn bể luồng cố định, chặn client thứ 21 |
| `BoXuLyLenh.java` (L307–314) | `!tepDich.startsWith(thuMucGoc)` | Chặn thoát thư mục (*path traversal*) | Lệnh `CSV ../../file.csv` có thể ghi ra ngoài thư mục `data/` |
| `BoXuLyLenh.java` (L324–349) | `tachToken` xử lý ngoặc kép `"..."` | Giữ nguyên họ tên/tên học phần có khoảng trắng | Dùng `split("\\s+")` làm vỡ lệnh `THEM SV SV08 "Nguyễn Thị Lan" K21C` |
