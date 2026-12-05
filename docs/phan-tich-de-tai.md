# PHÂN TÍCH ĐỀ TÀI 2 – MÔN JAVA AJP201

## 1. Tài liệu đã đọc và tình trạng nguồn dữ liệu

### 1.1. Các tài liệu đã đọc
1. `chuong-01-slide.pdf` (29 trang): Chương 1 – Ôn nền tảng và OOP trong Java (`package`, kiểu nguyên thủy/tham chiếu, `equals`, cấu trúc điều khiển, lớp & đối tượng, `this`, mức truy cập, `static`/`final`, `interface`, `default`/`static` method, lớp ẩn danh, mảng & `Arrays`).
2. `chuong-02-slide.pdf` (40 trang): Chương 2 – Lập trình đa kiểu (`@FunctionalInterface`, `Function`, `Predicate`, `Consumer`, `Supplier`, `::` method reference, Generics & wildcard PECS, Lambda, Streams API, `Collectors.groupingBy`, `averagingDouble`, `joining`, `record`).
3. `chuong-03-slide.pdf` (37 trang): Chương 3 – Cấu trúc dữ liệu tập hợp (`Collection` vs `Map`, `Iterable`/`Iterator`, `ArrayList`/`LinkedList`, `Queue`/`Deque`/`ArrayDeque`/`PriorityQueue`, `HashSet`/`LinkedHashSet`/`TreeSet`, `HashMap`/`LinkedHashMap`/`TreeMap`, `equals` & `hashCode`, `Comparable` & `Comparator`, độ phức tạp Big-O).
4. `chuong-04-slide.pdf` (29 trang): Chương 4 – Kỹ thuật lập trình đa luồng (`Thread`, `Runnable`, vòng đời luồng, race condition, `synchronized`, `ReentrantLock`, `volatile`, deadlock, `java.util.concurrent`: `ExecutorService`, `Executors.newFixedThreadPool`, `Callable`/`Future`, `BlockingQueue`).
5. `chuong-05-slide.pdf` (39 trang): Chương 5 – Kỹ thuật lập trình mạng (mô hình client-server, IP & port, TCP vs UDP, `ServerSocket`, `Socket`, `BufferedReader`, `PrintWriter`, `try-with-resources`, máy chủ đa luồng `thread-per-connection` dùng `ExecutorService`, `ConcurrentHashMap`, `Serializable`, `ObjectInputStream`/`ObjectOutputStream`, UDP).
6. `chuong-06-slide.pdf` (28 trang): Chương 6 – Java hiện đại và thực hành tốt (`var`, `record` + compact constructor, `sealed`, `switch` expression, `text block`, `Optional`, `enum` có trường & hành vi, phân cấp ngoại lệ, `try-with-resources`, custom exception, quy ước đặt tên gói/lớp, tính bất biến, đóng gói `jar`, tính năng Java 8–21).
7. Ảnh chụp đề bài (trang 5–6 của tài liệu `main.pdf`): phần **Đ02 – Quản lý điểm sinh viên một khoa** thuộc **Chương 2. Nhóm A: ứng dụng quản lý dùng chung qua mạng** (Đề tài báo cáo AJP201).

### 1.2. Phần chưa đọc được hoặc còn thiếu
- **Tệp `main.pdf` đầy đủ** chưa có trong thư mục làm việc (`d:\java\detai2\main.pdf`) cũng như thư mục tải xuống (`c:\Users\Asus\Downloads\main.pdf`).
- Hiện tại mới đọc được phần mô tả đề **Đ02** qua ảnh chụp trang 5–6 của `main.pdf`. Các trang khác (ví dụ: trang mở đầu quy định chung, tiêu chí chấm điểm / phần chấm thêm chung cho mọi đề tài, quy định định dạng tệp dữ liệu hoặc giao thức mẫu nếu có) chưa đọc được.

---

## 2. Thông tin chính xác của Đề tài 2

- **Mã và tên chính xác**: **Đ02 – Quản lý điểm sinh viên một khoa**
- **Nhóm đề tài**: Chương 2. Nhóm A: ứng dụng quản lý dùng chung qua mạng (Đề tài báo cáo AJP201)
- **Nội dung nguyên văn từ ảnh chụp `main.pdf` (trang 5–6)**:
  - **Mô tả**: Sinh viên, lớp, học phần, điểm thành phần.
  - **Ứng dụng mạng**: Máy chủ TCP để nhiều giảng viên nhập điểm cùng lúc cho các lớp khác nhau; lệnh `NHAP`, `XEM`, `TOP`.
  - **Đồng thời**: Luồng nền tính lại GPA và lưu tệp định kỳ; nhập điểm đồng thời phải khoá theo lớp.
  - **Dữ liệu và Streams**: Nhập điểm; tính GPA; xếp loại bằng enum; nhóm theo lớp và in ba sinh viên đầu mỗi lớp; xuất bảng điểm CSV.
  - **Kỹ thuật bắt buộc**: `Record SinhVien`, `Map<String, List<Diem>>`, `groupingBy` với `averagingDouble`, `switch expression`, `Lock` theo lớp, `ScheduledExecutorService`, socket đa luồng.
  - **Mở rộng**: Cảnh báo học vụ khi hai kỳ liên tiếp GPA dưới ngưỡng, trả về `Optional`.

---

## 3. Phân tích kiến thức Java theo từng chức năng và đối chiếu với 6 slide

| Chức năng / Thành phần | Kiến thức Java sử dụng | Chương slide tương ứng | Ghi chú mức độ khớp với slide |
|---|---|---|---|
| Mô hình dữ liệu `SinhVien` (bất biến) | `record SinhVien(...)`, compact constructor kiểm tra dữ liệu đầu vào | Chương 6 (trang 6–8), Chương 2 (trang 35, 39) | Có trong slide |
| Mô hình `Lop`, `HocPhan`, `Diem` (điểm thành phần, học kỳ, tín chỉ...) | Lớp/record, đóng gói `private`, `equals`/`hashCode`, `Comparable`/`Comparator` | Chương 1 (trang 8–11), Chương 3 (trang 23–29), Chương 6 (trang 6–8, 22) | Có trong slide |
| Lưu trữ danh sách điểm theo sinh viên | `Map<String, List<Diem>>` (`HashMap` / `ConcurrentHashMap` / `ArrayList`) | Chương 3 (trang 5, 9–10, 19–20), Chương 5 (trang 23), Chương 6 (trang 4) | Có trong slide |
| Tính GPA, tính điểm trung bình theo lớp, lấy Top 3 mỗi lớp | `Streams API`: `stream()`, `map()`, `sorted()`, `limit(3)`, `Collectors.groupingBy(..., Collectors.averagingDouble(...))` | Chương 2 (trang 27–36, 39) | Có trong slide |
| Xếp loại học lực | `enum` nâng cao (chứa ngưỡng điểm, hàm dựng, phương thức phân loại) kết hợp `switch expression` (`->`) | Chương 6 (trang 10, 15) | Có trong slide |
| Xử lý lệnh TCP (`NHAP`, `XEM`, `TOP`...) | `switch expression` phân nhánh lệnh | Chương 6 (trang 10), Chương 1 (trang 6) | Có trong slide |
| Khóa đồng thời theo từng lớp khi nhập điểm | `ReentrantLock` (`lock.lock()`, `try ... finally { lock.unlock(); }`), quản lý ánh xạ mã lớp -> khóa | Chương 4 (trang 19), Chương 5 (trang 23) | Có trong slide |
| Máy chủ TCP đa luồng & Client | `ServerSocket`, `Socket`, `ExecutorService`, `Executors.newFixedThreadPool`, `Runnable`, `BufferedReader`, `PrintWriter(..., true)`, `try-with-resources` | Chương 4 (trang 9, 23), Chương 5 (trang 12–23), Chương 6 (trang 18) | Có trong slide |
| Luồng nền tính lại GPA & lưu tệp định kỳ | `ScheduledExecutorService` (thuộc `java.util.concurrent`) | Chương 4 (mục 5: `java.util.concurrent`) | **Bắt buộc theo đề, API cụ thể nằm ngoài slide** (xem mục 3.1) |
| Lưu tệp định kỳ & xuất bảng điểm CSV | `try-with-resources`, đọc/ghi tệp văn bản (`BufferedReader`/`FileReader` có trong slide; ghi tệp dùng `PrintWriter`/`BufferedWriter`/`FileWriter`) | Chương 6 (trang 18), Chương 5 (trang 15–16) | **Ghi tệp CSV/lưu tệp chưa có ví dụ chi tiết trong slide** (xem mục 3.1) |
| Cảnh báo học vụ 2 kỳ liên tiếp GPA dưới ngưỡng | `Optional<...>` (`Optional.ofNullable`, `Optional.empty`, `Optional.of`) | Chương 6 (trang 13–14) | Có trong slide |
| Xử lý lỗi nghiệp vụ, lỗi mạng, lỗi nhập liệu | Custom `Exception` / `RuntimeException`, `try-catch`, `try-with-resources` | Chương 6 (trang 17–19) | Có trong slide |
| Tổ chức gói & đóng gói chạy | `package` đặt theo tên miền đảo ngược / theo tầng, quy ước đặt tên, `javac`/`jar` | Chương 1 (trang 4–5), Chương 6 (trang 21, 23) | Có trong slide |

### 3.1. Kiến thức ngoài 6 file slide cần giải thích và xin ý kiến
1. **`ScheduledExecutorService` (`Executors.newSingleThreadScheduledExecutor`, `scheduleAtFixedRate`)**:
   - Slide Chương 4 có dạy gói `java.util.concurrent` (`ExecutorService`, `Executors.newFixedThreadPool`), nhưng chưa trình bày lớp con `ScheduledExecutorService`.
   - **Lý do bắt buộc dùng**: Đề tài Đ02 ghi rõ *"Kỹ thuật bắt buộc: ... ScheduledExecutorService"* và yêu cầu *"Luồng nền tính lại GPA và lưu tệp định kỳ"*.
2. **Đọc/ghi tệp văn bản định kỳ và xuất tệp CSV (`BufferedWriter` / `FileWriter` / `PrintWriter` với `StandardCharsets.UTF_8`)**:
   - Slide Chương 6 (trang 18) chỉ minh họa đọc tệp bằng `BufferedReader` + `FileReader`, còn slide Chương 5 (trang 15–16) dùng `PrintWriter` để ghi text qua `Socket`.
   - **Lý do cần dùng**: Đề yêu cầu *"lưu tệp định kỳ"* và *"xuất bảng điểm CSV"*. Việc dùng `BufferedReader` / `BufferedWriter` / `PrintWriter` kết hợp `try-with-resources` hoàn toàn nhất quán với kiến thức I/O trong slide và không cần thư viện ngoài.
3. **Kiểm thử tự động thuần Java (không dùng thư viện JUnit ngoài)**:
   - Quy tắc làm việc không cho phép tự ý thêm thư viện/framework ngoài khi chưa được yêu cầu, và 6 slide không trình bày JUnit.
   - **Đề xuất**: Viết lớp kiểm thử thuần Java 21 (hoặc dùng JUnit nếu người dùng cho phép tải thư viện), chạy tự động qua `kiemthu.bat`. Cần người dùng xác nhận hướng chọn trước khi lập cấu trúc.

---

## 4. Phân loại yêu cầu Đề tài 2

### 4.1. Phần lõi (Core)
1. **Mô hình dữ liệu nghiệp vụ**:
   - `record SinhVien`: lưu thông tin định danh sinh viên (mã SV, họ tên, mã lớp...).
   - `HocPhan`: thông tin học phần (mã học phần, tên học phần, số tín chỉ).
   - `Diem`: điểm thành phần (ví dụ: chuyên cần, giữa kỳ, cuối kỳ hoặc điểm tổng kết học phần kèm học kỳ, mã học phần) và quy tắc tính điểm học phần.
   - `Lop`: thông tin lớp học và cơ chế quản lý khóa (`Lock` / `ReentrantLock`) theo từng mã lớp.
   - Cấu trúc lưu trữ trung tâm: `Map<String, List<Diem>>` ánh xạ từ mã sinh viên sang danh sách điểm của sinh viên đó.
2. **Nghiệp vụ tính toán & xếp loại**:
   - Tính điểm học phần từ các điểm thành phần (và xác định rõ trọng số nếu `main.pdf` không quy định khác).
   - Tính GPA tích lũy (và GPA theo từng học kỳ để phục vụ kiểm tra 2 kỳ liên tiếp).
   - Xếp loại học lực bằng `enum` nâng cao (chứa ngưỡng và logic phân loại).
3. **An toàn đồng thời (Concurrency)**:
   - Cơ chế khóa theo lớp (`ReentrantLock` cho mỗi lớp): hai giảng viên nhập điểm cho hai lớp khác nhau có thể chạy song song; nhập điểm cho cùng một lớp phải tuần tự hóa để tránh tranh chấp dữ liệu (`race condition`), đồng thời không gây khóa chết (`deadlock`).
   - Dữ liệu dùng chung (`Map` sinh viên, `Map` điểm, `Map` khóa lớp, bộ đệm GPA) đảm bảo an toàn đa luồng.

### 4.2. Chức năng bắt buộc (Mandatory)
1. **Máy chủ TCP đa luồng (`Socket` + `ExecutorService`)**:
   - Lắng nghe kết nối TCP qua `ServerSocket`, phân phối mỗi kết nối client cho `Runnable` xử lý trong bể luồng (`ExecutorService`).
   - Hỗ trợ nhiều giảng viên (nhiều client) kết nối và thao tác đồng thời.
   - Hỗ trợ tối thiểu 3 lệnh bắt buộc theo giao thức dòng văn bản (dùng `switch expression` để điều phối):
     - `NHAP`: Nhập điểm thành phần cho sinh viên thuộc một lớp và học phần cụ thể (phải lấy `Lock` theo lớp của sinh viên đó).
     - `XEM`: Xem điểm / bảng điểm / GPA / xếp loại của sinh viên hoặc lớp.
     - `TOP`: Xem top 3 sinh viên có GPA cao nhất của từng lớp (hoặc của một lớp cụ thể).
2. **Client TCP**:
   - Ứng dụng console cho phép giảng viên kết nối tới máy chủ TCP, gửi các lệnh `NHAP`, `XEM`, `TOP` (và lệnh xuất CSV / thoát) và nhận phản hồi từ máy chủ.
3. **Luồng nền định kỳ (`ScheduledExecutorService`)**:
   - Định kỳ tính lại GPA (và điểm trung bình lớp bằng `Collectors.groupingBy` + `Collectors.averagingDouble`) để cập nhật bảng tổng hợp.
   - Định kỳ lưu trạng thái dữ liệu ra tệp để không mất dữ liệu khi tắt/khởi động lại.
4. **Thống kê bằng Streams API**:
   - Nhóm sinh viên theo lớp và tính điểm trung bình bằng `Collectors.groupingBy(..., Collectors.averagingDouble(...))`.
   - Nhóm theo lớp và in **3 sinh viên đầu (GPA cao nhất)** của mỗi lớp.
5. **Xuất bảng điểm CSV**:
   - Xuất bảng điểm sinh viên (mã SV, họ tên, lớp, GPA, xếp loại, chi tiết điểm nếu cần) ra tệp `.csv` chuẩn UTF-8.

### 4.3. Trường hợp biên (Edge Cases)
1. **Lỗi nhập liệu & định dạng lệnh qua mạng**:
   - Lệnh rỗng, thiếu tham số, thừa tham số, sai tên lệnh, sai kiểu số (điểm/tín chỉ không phải số).
   - Điểm nằm ngoài miền hợp lệ (`< 0.0` hoặc `> 10.0`), `NaN`/`Infinity`.
   - Mã sinh viên, mã lớp, mã học phần rỗng hoặc chứa ký tự phân tách làm hỏng định dạng CSV/lệnh.
2. **Lỗi dữ liệu & trạng thái nghiệp vụ**:
   - Tra cứu sinh viên không tồn tại, lớp chưa có sinh viên, hoặc sinh viên chưa có bản ghi điểm nào (GPA xử lý chia cho 0 -> trả về `0.0` hoặc trạng thái chưa có điểm).
   - Lớp có ít hơn 3 sinh viên khi chạy lệnh `TOP` (trả về đủ số lượng hiện có, không lỗi `IndexOutOfBoundsException`).
   - Nhập đè / cập nhật lại điểm của cùng một sinh viên – học phần – học kỳ.
   - Dữ liệu đồng điểm GPA khi xếp hạng Top 3 (cần tiêu chí phụ ổn định như sắp theo mã sinh viên).
3. **Trường hợp biên đồng thời & I/O**:
   - Nhiều luồng cùng nhập điểm vào **cùng một lớp** (kiểm tra tính tuần tự và toàn vẹn dữ liệu) vs **khác lớp** (không chặn chéo nhau).
   - Client ngắt kết nối đột ngột (`readLine()` trả về `null` hoặc `IOException`) -> phải đóng `Socket` và nhả `Lock` trong `finally` / `try-with-resources`.
   - Luồng nền `ScheduledExecutorService` đang đọc dữ liệu để tính GPA / ghi tệp trong khi luồng client đang cập nhật điểm -> tránh `ConcurrentModificationException`.
   - Thư mục `data/` hoặc tệp lưu chưa tồn tại khi khởi động -> tự khởi tạo an toàn, không văng lỗi sập server; tệp bị hỏng dòng -> bỏ qua/báo lỗi rõ ràng thay vì nuốt lỗi.
   - Tắt server an toàn (graceful shutdown): đóng `ServerSocket`, dừng `ExecutorService` và `ScheduledExecutorService`, lưu dữ liệu lần cuối.

### 4.4. Chấm thêm (Bonus / Điểm cộng theo cấu trúc đề)
> [!NOTE]
> Vì hiện chỉ có ảnh chụp trang 5–6 của `main.pdf`, chưa có phần quy định chấm điểm chung (nếu có ở các trang khác của `main.pdf`). Dựa trên nội dung đề Đ02 và 6 slide, các điểm dễ được chấm thêm gồm:

1. **Cài đặt đầy đủ phần Mở rộng của đề**: Cảnh báo học vụ khi 2 kỳ liên tiếp GPA dưới ngưỡng, trả về `Optional`.
2. **Code sử dụng thuần thục Java 21 và đúng thực hành tốt Chương 6**: `record` kèm compact constructor kiểm tra bất biến, `switch expression`, `enum` có hành vi, `Optional` đúng chuẩn (không gọi `.get()` bừa bãi), custom exception, `try-with-resources`.
3. **Kiểm thử tự động chứng minh an toàn đa luồng** (kiểm tra khóa theo lớp, không mất dữ liệu khi nhiều luồng nhập cùng lúc) và kiểm thử đầy đủ các trường hợp biên.
4. **Dữ liệu bền vững (Persistence)**: Khởi động lại server vẫn nạp lại được dữ liệu đã lưu từ tệp trước đó.

### 4.5. Mở rộng tự chọn (Optional Extensions)
1. **Mở rộng nêu trực tiếp trong đề (`main.pdf` trang 6)**:
   - **Cảnh báo học vụ**: Kiểm tra nếu sinh viên có GPA **hai học kỳ liên tiếp** dưới ngưỡng quy định (ví dụ `< 2.0` hệ 4 hoặc `< 5.0` hệ 10 — sẽ thống nhất thang điểm với người dùng ở Giai đoạn 2), trả về `Optional<CanhBaoHocVu>` (hoặc `Optional<String>` mô tả cảnh báo), tích hợp vào lệnh `XEM` hoặc lệnh `CANHBAO` trên server.
2. **Các mở rộng tùy chọn thêm (chỉ làm nếu người dùng đồng ý sau khi xong phần lõi & bắt buộc)**:
   - Lệnh quản trị thêm sinh viên / thêm học phần trực tiếp từ client (ngoài dữ liệu mẫu nạp sẵn).
   - Thống kê phân bố xếp loại (số lượng Xuất sắc/Giỏi/Khá/Trung bình/Yếu) bằng `Collectors.groupingBy(..., Collectors.counting())`.
   - Tách riêng xuất CSV toàn khoa và xuất CSV theo từng lớp.
