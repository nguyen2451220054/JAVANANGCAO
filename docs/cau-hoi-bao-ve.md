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
