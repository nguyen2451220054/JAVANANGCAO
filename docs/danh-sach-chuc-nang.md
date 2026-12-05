# DANH SÁCH CHỨC NĂNG – ĐỀ TÀI 2: QUẢN LÝ ĐIỂM SINH VIÊN MỘT KHOA

> **Quy ước nghiệp vụ thống nhất (theo Chương 6 slide & phản hồi xác nhận)**:
> - **Thang điểm**: Hệ 10 (`0.0` đến `10.0`).
> - **Điểm tổng kết học phần**: `diemTongKet = 0.1 * chuyenCan + 0.3 * giuaKy + 0.6 * cuoiKy`.
> - **GPA tích lũy / học kỳ**: Trung bình cộng có trọng số theo số tín chỉ của các học phần đã có điểm (`sum(diemTongKet * soTinChi) / sum(soTinChi)`). Nếu chưa có điểm nào thì GPA = `0.0`.
> - **Xếp loại học lực (`enum HocLuc`)**: `GIOI >= 8.0`, `KHA >= 6.5`, `TRUNG_BINH >= 5.0`, `YEU < 5.0` (bám sát Slide Chương 6, trang 15).
> - **Ngưỡng cảnh báo học vụ**: GPA của học kỳ `< 5.0` trong **2 học kỳ liên tiếp**.

---

## Thứ tự phụ thuộc tổng quan

```text
CN01 (Model, Enum, Exception)
  └──▶ CN02 (Kho dữ liệu Map<String, List<Diem>> & Lock theo lớp)
         ├──▶ CN03 (Tính GPA, Xếp loại, Streams: groupingBy/averagingDouble, Top 3)
         │      └──▶ CN04 (Mở rộng: Cảnh báo học vụ 2 kỳ liên tiếp - Optional)
         │             └──▶ CN05 (Đọc/ghi tệp & Xuất bảng điểm CSV)
         │                    └──▶ CN06 (Luồng nền ScheduledExecutorService)
         └───────────────────────────┴──▶ CN07 (Bộ xử lý lệnh NHAP, XEM, TOP, CSV)
                                            └──▶ CN08 (Máy chủ TCP đa luồng)
                                                   └──▶ CN09 (Máy khách TCP console)
```

---

## Chi tiết từng chức năng

### CN01 – Mô hình dữ liệu, xếp loại và ngoại lệ nghiệp vụ
- **Mã chức năng**: `CN01`
- **Tên chức năng**: Xây dựng các thực thể miền (`SinhVien`, `HocPhan`, `Diem`), `enum HocLuc` và ngoại lệ riêng.
- **Mô tả**: Định nghĩa các kiểu dữ liệu cốt lõi cho hệ thống quản lý điểm sinh viên một khoa, đảm bảo kiểm tra tính hợp lệ ngay khi khởi tạo và đóng gói quy tắc xếp loại học lực.
- **Đầu vào**:
  - `SinhVien`: `maSV` (chuỗi không rỗng), `hoTen` (chuỗi không rỗng), `maLop` (chuỗi không rỗng).
  - `HocPhan`: `maHP` (chuỗi không rỗng), `tenHP` (chuỗi không rỗng), `soTinChi` (`> 0`).
  - `Diem`: `maSV`, `maHP`, `hocKy` (ví dụ `2025-1`, `2025-2`, không rỗng), `chuyenCan`, `giuaKy`, `cuoiKy` (từ `0.0` đến `10.0`).
- **Đầu ra**:
  - Các đối tượng bất biến hợp lệ (`record SinhVien`, `record HocPhan`, `record Diem`) kèm phương thức `tinhDiemTongKet()`.
  - `enum HocLuc` trả về bậc xếp loại (`GIOI`, `KHA`, `TRUNG_BINH`, `YEU`) và tên hiển thị tiếng Việt.
  - Ngoại lệ tùy chỉnh: `DuLieuKhongHopLeException` (unchecked/checked), `KhongTimThayException`.
- **Quy tắc xử lý**:
  - Dùng compact constructor trong `record` để `strip()` và kiểm tra `null`/rỗng/miền giá trị (`0.0 <= điểm <= 10.0`, `soTinChi > 0`); nếu sai ném `DuLieuKhongHopLeException` (hoặc `IllegalArgumentException`).
  - `Diem.tinhDiemTongKet()` tính `0.1 * chuyenCan + 0.3 * giuaKy + 0.6 * cuoiKy`, làm tròn hợp lý khi hiển thị.
  - `HocLuc.tu(double gpa)` xác định xếp loại theo ngưỡng `8.0`, `6.5`, `5.0`, `0.0`; kèm `switch expression` trả về mô tả hoặc ghi chú xếp loại.
- **Trường hợp biên**:
  - Chuỗi chỉ có khoảng trắng `"   "` -> phải coi là rỗng và từ chối.
  - Điểm là `-0.01`, `10.01`, `Double.NaN`, `Double.POSITIVE_INFINITY` -> từ chối.
  - Giá trị biên chính xác `0.0`, `5.0`, `6.5`, `8.0`, `10.0` -> phân loại đúng bậc.
  - Ký tự `,` hoặc `\n` hoặc `|` trong mã/tên -> xử lý/từ chối để không phá định dạng giao thức và CSV.
- **Kiến thức Java sử dụng & chương tương ứng**:
  - `record` & compact constructor: **Chương 6** (trang 6–8), **Chương 2** (trang 35, 39).
  - `enum` có trường, hàm dựng, phương thức: **Chương 6** (trang 15).
  - `switch expression` (`->`): **Chương 6** (trang 10).
  - Phân cấp ngoại lệ & custom exception: **Chương 6** (trang 17, 19).
  - Tính bất biến (`private final`, `record`): **Chương 6** (trang 22).
- **Chức năng phụ thuộc**: Không có (là nền tảng đầu tiên).
- **Tiêu chí hoàn thành**:
  - Khởi tạo được `SinhVien`, `HocPhan`, `Diem` đúng chuẩn `record`.
  - Xếp loại đúng mọi mốc điểm biên của `HocLuc`.
  - Tất cả dữ liệu sai đều ném đúng ngoại lệ mong đợi.
- **Test cần có**:
  - Test tạo `SinhVien`, `HocPhan`, `Diem` hợp lệ và tính đúng `tinhDiemTongKet()`.
  - Test biên `HocLuc.tu(...)` tại `0.0`, `4.99`, `5.0`, `6.49`, `6.5`, `7.99`, `8.0`, `10.0`.
  - Test dữ liệu lỗi (`null`, rỗng, điểm âm, điểm `> 10`, `NaN`, tín chỉ `<= 0`).

---

### CN02 – Kho lưu trữ dữ liệu và khóa đồng thời theo lớp
- **Mã chức năng**: `CN02`
- **Tên chức năng**: Quản lý `Map<String, List<Diem>>`, danh mục sinh viên/học phần và `Lock` theo từng lớp.
- **Mô tả**: Lưu trữ tập trung dữ liệu khoa trong bộ nhớ và cung cấp các thao tác thêm/cập nhật/truy vấn an toàn luồng, đặc biệt cơ chế khóa `ReentrantLock` riêng biệt cho từng `maLop`.
- **Đầu vào**:
  - Đối tượng `SinhVien`, `HocPhan`, `Diem` cần thêm hoặc cập nhật.
  - `maSV`, `maLop`, `maHP` để tra cứu.
- **Đầu ra**:
  - Dữ liệu lưu trong `Map<String, SinhVien>`, `Map<String, HocPhan>`, `Map<String, List<Diem>>` và `Map<String, ReentrantLock>`.
  - Kết quả thêm/cập nhật điểm hoặc bản sao danh sách điểm an toàn luồng.
- **Quy tắc xử lý**:
  - Dùng `ConcurrentHashMap` cho các bảng tra cứu chính (`sinhVienMap`, `hocPhanMap`, `diemTheoSinhVien`, `khoaTheoLop`).
  - Mỗi `maLop` có một `ReentrantLock` lấy qua `khoaTheoLop.computeIfAbsent(maLop, k -> new ReentrantLock())`.
  - Khi nhập điểm cho sinh viên: tìm `SinhVien` -> lấy `maLop` -> lấy `Lock` của lớp đó -> `lock.lock()` -> trong khối `try`, kiểm tra `HocPhan` tồn tại rồi thêm mới hoặc cập nhật bản ghi điểm trùng `(maSV, maHP, hocKy)` -> nhả khóa trong `finally { lock.unlock(); }`.
  - Khi đọc danh sách điểm của sinh viên hoặc toàn bộ bảng điểm, trả về bản sao bất biến (`List.copyOf(...)`) hoặc đồng bộ theo khóa lớp để tránh `ConcurrentModificationException`.
- **Trường hợp biên**:
  - Nhập điểm cho `maSV` hoặc `maHP` chưa tồn tại -> ném `KhongTimThayException` (và đảm bảo vẫn nhả `Lock` nếu đã khóa).
  - Cập nhật lại điểm của cùng `(maSV, maHP, hocKy)` -> ghi đè bản ghi cũ thay vì nhân đôi.
  - Hai luồng nhập đồng thời vào **cùng 1 lớp**: không bị mất dữ liệu (`lost update`) hay hỏng `List<Diem>`.
  - Hai luồng nhập đồng thời vào **2 lớp khác nhau**: dùng 2 `ReentrantLock` khác nhau nên không chặn lẫn nhau.
- **Kiến thức Java sử dụng & chương tương ứng**:
  - `Map<String, List<Diem>>`, `List`, `ArrayList`: **Chương 3** (trang 5, 9–10, 19–20).
  - `ConcurrentHashMap`: **Chương 5** (trang 23, 38).
  - `ReentrantLock` (`lock()`, `try ... finally { unlock(); }`), tránh race condition: **Chương 4** (trang 15–19).
- **Chức năng phụ thuộc**: `CN01`.
- **Tiêu chí hoàn thành**:
  - Thao tác CRUD cơ bản cho `SinhVien`, `HocPhan`, `Diem` chính xác.
  - Chứng minh qua test đa luồng: nhập 1000 lượt điểm đồng thời vào cùng một lớp không mất bản ghi nào, và 2 lớp khác nhau không dùng chung 1 lock.
- **Test cần có**:
  - Test thêm sinh viên, học phần, nhập điểm mới và ghi đè điểm cùng `(maSV, maHP, hocKy)`.
  - Test nhập điểm khi `maSV` hoặc `maHP` không tồn tại.
  - Test đa luồng (nhiều thread cùng `nhapDiem` vào cùng lớp và khác lớp) kiểm tra số lượng bản ghi và tính nhất quán.

---

### CN03 – Tính GPA, xếp loại và thống kê bằng Streams API
- **Mã chức năng**: `CN03`
- **Tên chức năng**: Nghiệp vụ tính GPA, xếp loại học lực, tính trung bình theo lớp (`groupingBy` + `averagingDouble`) và lấy Top 3 mỗi lớp.
- **Mô tả**: Xử lý toàn bộ phần tính toán và thống kê dữ liệu điểm bằng Streams API và `Collectors`.
- **Đầu vào**:
  - Dữ liệu từ `KhoDuLieuDiem` (`maSV`, `maLop`, danh sách `SinhVien`, `Map<String, List<Diem>>`, `Map<String, HocPhan>`).
- **Đầu ra**:
  - GPA tích lũy của sinh viên (`double`).
  - GPA theo từng học kỳ của sinh viên (`Map<String, Double>` theo thứ tự học kỳ).
  - Xếp loại `HocLuc` của sinh viên.
  - `Map<String, Double>` điểm GPA trung bình của từng lớp (dùng `Collectors.groupingBy` và `Collectors.averagingDouble`).
  - `Map<String, List<KetQuaSinhVien>>` chứa **tối đa 3 sinh viên có GPA cao nhất** của mỗi lớp.
- **Quy tắc xử lý**:
  - GPA tích lũy: dùng Stream qua `List<Diem>` của sinh viên, tra cứu `soTinChi` từ `HocPhan`, tính `tong(diem * tinChi) / tong(tinChi)`.
  - Nhóm theo lớp tính trung bình: `sinhViens.stream().collect(Collectors.groupingBy(SinhVien::maLop, Collectors.averagingDouble(sv -> tinhGpa(sv.maSV()))))`.
  - Top 3 mỗi lớp: nhóm sinh viên theo `maLop`, trong mỗi nhóm dùng `.stream().sorted(Comparator.comparingDouble(KetQuaSinhVien::gpa).reversed().thenComparing(KetQuaSinhVien::maSV)).limit(3).toList()`.
- **Trường hợp biên**:
  - Sinh viên chưa có điểm nào -> GPA = `0.0` (không chia cho 0 dẫn đến `NaN`), xếp loại `YEU`.
  - Lớp chỉ có 1 hoặc 2 sinh viên -> `TOP` trả về 1 hoặc 2 sinh viên, không lỗi.
  - Lớp có nhiều sinh viên đồng GPA -> sắp xếp phụ theo `maSV` tăng dần để kết quả xác định.
  - Lớp chưa có sinh viên nào -> trả về danh sách rỗng hoặc không gây `NullPointerException`.
- **Kiến thức Java sử dụng & chương tương ứng**:
  - Streams API (`stream`, `map`, `filter`, `sorted`, `limit`, `collect`): **Chương 2** (trang 27–34).
  - `Collectors.groupingBy`, `Collectors.averagingDouble`: **Chương 2** (trang 35–36, 39).
  - `Comparator` (`comparingDouble`, `reversed`, `thenComparing`): **Chương 3** (trang 27–29).
  - Method reference (`::`) & Lambda: **Chương 2** (trang 10–11, 21–22).
- **Chức năng phụ thuộc**: `CN01`, `CN02`.
- **Tiêu chí hoàn thành**:
  - Tính GPA chính xác theo trọng số tín chỉ.
  - Dùng đúng `groupingBy` + `averagingDouble` để tính GPA trung bình mỗi lớp.
  - Lấy đúng Top 3 sinh viên đầu mỗi lớp theo thứ tự GPA giảm dần.
- **Test cần có**:
  - Test tính GPA với nhiều môn khác số tín chỉ.
  - Test sinh viên chưa có điểm (GPA = `0.0`).
  - Test `groupingBy` + `averagingDouble` cho nhiều lớp.
  - Test Top 3 với lớp có 5 sinh viên, lớp có 2 sinh viên, và trường hợp đồng điểm.

---

### CN04 – Mở rộng: Cảnh báo học vụ hai kỳ liên tiếp GPA dưới ngưỡng (`Optional`)
- **Mã chức năng**: `CN04`
- **Tên chức năng**: Phát hiện cảnh báo học vụ khi sinh viên có GPA 2 học kỳ liên tiếp dưới ngưỡng, trả về `Optional`.
- **Mô tả**: Cài đặt phần mở rộng nêu trong `main.pdf` (trang 6): kiểm tra chuỗi học kỳ của sinh viên, nếu có bất kỳ cặp 2 học kỳ liên tiếp nào đều có GPA `< nguong` (mặc định `5.0`) thì trả về `Optional` chứa thông tin cảnh báo.
- **Đầu vào**: `maSV` (và ngưỡng điểm `nguongCanhBao`, mặc định `5.0`).
- **Đầu ra**: `Optional<CanhBaoHocVu>` (hoặc `Optional<String>`), rỗng (`Optional.empty()`) nếu sinh viên không vi phạm hoặc chưa đủ 2 học kỳ.
- **Quy tắc xử lý**:
  - Tính GPA riêng cho từng học kỳ mà sinh viên có điểm, lưu trong `TreeMap<String, Double>` (hoặc danh sách sắp xếp tăng dần theo mã học kỳ, ví dụ `2024-1`, `2024-2`, `2025-1`).
  - Duyệt các học kỳ liên tiếp `(ky[i], ky[i+1])`: nếu `gpa[i] < nguong && gpa[i+1] < nguong` thì trả về `Optional.of(canhBao)`.
  - Nếu không có cặp nào vi phạm (hoặc không tìm thấy điểm / chỉ có 0–1 học kỳ), trả về `Optional.empty()`.
- **Trường hợp biên**:
  - Sinh viên mới học 1 kỳ và bị dưới ngưỡng -> chưa đủ 2 kỳ liên tiếp -> `Optional.empty()`.
  - Sinh viên học 3 kỳ: Kỳ 1 dưới ngưỡng, Kỳ 2 đạt ngưỡng (`>= 5.0`), Kỳ 3 dưới ngưỡng -> không phải 2 kỳ **liên tiếp** -> `Optional.empty()`.
  - Sinh viên có GPA đúng bằng ngưỡng (`5.0`) -> không bị cảnh báo (vì điều kiện là *dưới* ngưỡng `< 5.0`).
  - `maSV` không tồn tại -> ném `KhongTimThayException` hoặc trả về `Optional.empty()` theo hợp đồng hàm rõ ràng (sẽ thống nhất rõ: kiểm tra SV tồn tại trước, nếu không tồn tại ném `KhongTimThayException`).
- **Kiến thức Java sử dụng & chương tương ứng**:
  - `Optional<T>` (`Optional.of`, `Optional.empty`, `map`, `orElse`): **Chương 6** (trang 13–14).
  - `TreeMap` sắp xếp khóa học kỳ tự nhiên: **Chương 3** (trang 19, 33).
  - Streams / vòng lặp & `record` kết quả: **Chương 2**, **Chương 6**.
- **Chức năng phụ thuộc**: `CN01`, `CN02`, `CN03`.
- **Tiêu chí hoàn thành**:
  - Trả về `Optional` đúng chuẩn (không trả `null`, không gọi `.get()` không kiểm tra).
  - Phân biệt chính xác 2 kỳ liên tiếp vs 2 kỳ ngắt quãng.
- **Test cần có**:
  - Test 0 kỳ, 1 kỳ dưới ngưỡng (`Optional.empty()`).
  - Test 2 kỳ liên tiếp dưới ngưỡng (`isPresent() == true`).
  - Test 3 kỳ xen kẽ (dưới - đạt - dưới -> `Optional.empty()`).
  - Test biên đúng bằng `5.0` (`Optional.empty()`).

---

### CN05 – Lưu trữ bền vững và xuất bảng điểm CSV
- **Mã chức năng**: `CN05`
- **Tên chức năng**: Đọc/ghi tệp dữ liệu khoa và xuất bảng điểm tổng hợp ra tệp CSV.
- **Mô tả**: Đảm bảo dữ liệu sinh viên, học phần và điểm có thể lưu xuống tệp và nạp lại khi khởi động, đồng thời xuất được bảng điểm CSV phục vụ báo cáo.
- **Đầu vào**:
  - Trạng thái hiện tại trong `KhoDuLieuDiem` và kết quả từ `NghiepVuDiem`.
  - Đường dẫn thư mục dữ liệu (`data/`) và đường dẫn tệp CSV đích (ví dụ `data/bang-diem.csv`).
- **Đầu ra**:
  - Các tệp lưu trữ trong `data/` (`sinhvien.csv`, `hocphan.csv`, `diem.csv`).
  - Tệp bảng điểm `data/bang-diem.csv` gồm tiêu đề và từng dòng sinh viên: `MaSV,HoTen,MaLop,GPA,XepLoai,CanhBaoHocVu`.
- **Quy tắc xử lý**:
  - Sử dụng `try-with-resources` với `BufferedReader` / `BufferedWriter` / `PrintWriter` mã hóa `UTF-8`.
  - Khi lưu dữ liệu định kỳ, có thể ghi vào tệp tạm rồi thay thế hoặc đồng bộ hóa ghi tệp để tránh tệp bị cắt dở giữa chừng.
  - Khi nạp dữ liệu từ tệp lúc khởi động: nếu tệp chưa tồn tại thì bỏ qua/tạo dữ liệu mặc định an toàn; nếu có dòng lỗi định dạng thì báo lỗi rõ ràng qua ngoại lệ/log thay vì nuốt lỗi im lặng.
  - Khi xuất CSV: xử lý bao ngoặc kép nếu chuỗi chứa dấu `,` hoặc `"`.
- **Trường hợp biên**:
  - Thư mục cha `data/` chưa tồn tại -> tự động tạo bằng `Files.createDirectories(...)` / `File.mkdirs()`.
  - Tệp rỗng hoặc chỉ có dòng tiêu đề -> đọc trả về rỗng an toàn.
  - Tệp có dòng trắng hoặc thiếu cột -> phát hiện và xử lý an toàn.
  - Dữ liệu chứa tiếng Việt có dấu -> đảm bảo đọc/ghi đúng `UTF-8`.
- **Kiến thức Java sử dụng & chương tương ứng**:
  - `try-with-resources`, `BufferedReader`/`FileReader`: **Chương 6** (trang 18).
  - `PrintWriter`: **Chương 5** (trang 15–16).
  - *(Ngoài slide - đã xác nhận)*: Ghi tệp văn bản với `BufferedWriter`/`FileWriter`/`StandardCharsets.UTF_8`, `Files`.
- **Chức năng phụ thuộc**: `CN01`, `CN02`, `CN03`, `CN04`.
- **Tiêu chí hoàn thành**:
  - Ghi rồi đọc lại dữ liệu khớp 100% với dữ liệu gốc trong bộ nhớ.
  - Mở được tệp CSV với đủ cột, đúng GPA, xếp loại và trạng thái cảnh báo học vụ.
- **Test cần có**:
  - Test ghi dữ liệu ra thư mục tạm rồi nạp lại vào một `KhoDuLieuDiem` mới, kiểm tra trùng khớp.
  - Test xuất CSV và đọc kiểm tra nội dung từng dòng.
  - Test đọc khi tệp chưa tồn tại và khi có dòng sai định dạng.

---

### CN06 – Luồng nền tính lại GPA và lưu tệp định kỳ (`ScheduledExecutorService`)
- **Mã chức năng**: `CN06`
- **Tên chức năng**: Lập lịch luồng nền chạy định kỳ tính lại GPA toàn khoa và lưu dữ liệu ra tệp.
- **Mô tả**: Tự động hóa tác vụ nền định kỳ theo yêu cầu đồng thời của đề bài mà không làm nghẽn luồng phục vụ các giảng viên qua TCP.
- **Đầu vào**:
  - Chu kỳ lặp (ví dụ mỗi `5` giây hoặc tham số cấu hình cho test là `100ms`).
  - Tham chiếu tới `NghiepVuDiem`, `LuuTruTepService` và bộ đệm kết quả GPA (`ConcurrentHashMap`).
- **Đầu ra**:
  - Bảng đệm GPA tích lũy và GPA trung bình theo lớp luôn được cập nhật mới nhất bởi luồng nền.
  - Các tệp dữ liệu trong `data/` được tự động lưu định kỳ.
- **Quy tắc xử lý**:
  - Tạo `ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor()`.
  - Dùng `scheduler.scheduleAtFixedRate(task, initialDelay, period, TimeUnit...)`.
  - Bên trong `task` phải bọc `try-catch` để nếu 1 chu kỳ gặp lỗi I/O tạm thời thì log lỗi và **không làm chết lịch chạy** của các chu kỳ sau (đây là bẫy kinh điển của `ScheduledExecutorService`).
  - Khi dừng dịch vụ: gọi `scheduler.shutdown()`, chờ `awaitTermination`, sau đó thực hiện lưu dữ liệu lần cuối.
- **Trường hợp biên**:
  - Gọi `start()` nhiều lần -> bảo vệ để không tạo trùng nhiều scheduler.
  - Đóng dịch vụ khi đang chạy -> dừng sạch, không treo tiến trình JVM.
  - Luồng nền chạy đồng thời với các luồng `NHAP` -> không ném `ConcurrentModificationException`.
- **Kiến thức Java sử dụng & chương tương ứng**:
  - Nền tảng `ExecutorService` & `java.util.concurrent`: **Chương 4** (trang 22–23, 27).
  - `ConcurrentHashMap`: **Chương 5** (trang 23).
  - *(Ngoài slide nhưng bắt buộc theo đề - đã xác nhận)*: `ScheduledExecutorService`, `scheduleAtFixedRate`.
- **Chức năng phụ thuộc**: `CN02`, `CN03`, `CN05`.
- **Tiêu chí hoàn thành**:
  - Luồng nền tự chạy theo chu kỳ, cập nhật cache GPA và ghi tệp thành công.
  - Dừng scheduler sạch sẽ trong test và khi tắt server.
- **Test cần có**:
  - Test khởi chạy `TacVuNenService` với chu kỳ ngắn (ví dụ 50–100ms), nhập điểm mới, xác nhận cache GPA được cập nhật và tệp được ghi ra đĩa tự động.
  - Test dừng scheduler không làm treo chương trình.

---

### CN07 – Bộ xử lý giao thức lệnh TCP (`NHAP`, `XEM`, `TOP`, `CSV`, `THOAT`)
- **Mã chức năng**: `CN07`
- **Tên chức năng**: Phân tích và thực thi các lệnh văn bản từ giảng viên qua giao thức TCP.
- **Mô tả**: Đóng vai trò lớp điều phối giữa tầng mạng (`MayChuDiem`) và tầng nghiệp vụ (`KhoDuLieuDiem`, `NghiepVuDiem`, `LuuTruTepService`).
- **Đầu vào**: Một dòng lệnh văn bản từ client, ví dụ:
  - `NHAP <maSV> <maHP> <hocKy> <diemCC> <diemGK> <diemCK>`
  - `XEM SV <maSV>` hoặc `XEM LOP <maLop>` hoặc `XEM ALL`
  - `TOP` hoặc `TOP <maLop>`
  - `CSV` hoặc `CSV <tenTep>`
  - `HELP` / `THOAT`
- **Đầu ra**: Chuỗi phản hồi chuẩn hóa gửi lại cho client (một hoặc nhiều dòng kết thúc bằng dấu hiệu kết thúc bản tin hoặc một dòng phản hồi rõ ràng theo giao thức đã thiết kế).
- **Quy tắc xử lý**:
  - Tách từ khóa lệnh (không phân biệt hoa/thường khi nhập, chuẩn hóa `toUpperCase()`), dùng `switch expression` (`->`) để định tuyến tới từng hàm xử lý.
  - `NHAP`: kiểm tra đủ 7 token, parse 3 điểm thành `double`, gọi `KhoDuLieuDiem.nhapDiem(...)` (có `Lock` theo lớp), trả về thông tin điểm tổng kết vừa lưu + GPA mới + xếp loại + cảnh báo học vụ nếu có.
  - `XEM`: tra cứu chi tiết điểm thành phần, GPA, xếp loại và gọi `CN04` kiểm tra cảnh báo học vụ (`Optional`).
  - `TOP`: gọi `CN03` lấy Top 3 mỗi lớp và điểm trung bình lớp (`averagingDouble`), định dạng bảng gọn đẹp.
  - `CSV`: gọi `CN05` xuất tệp CSV và trả về đường dẫn tệp đã xuất.
  - Mọi ngoại lệ nghiệp vụ (`DuLieuKhongHopLeException`, `KhongTimThayException`, `NumberFormatException`) đều được bắt và chuyển thành thông báo lỗi thân thiện `ERR|...`, tuyệt đối không làm ngắt kết nối hoặc sập server.
- **Trường hợp biên**:
  - Lệnh `null`, rỗng, nhiều khoảng trắng thừa giữa các từ.
  - Sai số lượng tham số (thiếu điểm cuối kỳ, thừa tham số...).
  - Điểm là chữ `"abc"` thay vì số.
  - Tên lệnh không hợp lệ (`XOA`, `ABC`...).
  - Lệnh `CSV` chứa đường dẫn không hợp lệ (`..` thoát ra ngoài thư mục `data/` -> chặn path traversal để an toàn).
- **Kiến thức Java sử dụng & chương tương ứng**:
  - `switch expression`: **Chương 6** (trang 10).
  - Xử lý ngoại lệ & `Optional`: **Chương 6** (trang 13–14, 17–19).
  - `String`, tách chuỗi, kiểm tra đầu vào: **Chương 1** (trang 5), **Chương 2** (trang 9).
- **Chức năng phụ thuộc**: `CN01`, `CN02`, `CN03`, `CN04`, `CN05`.
- **Tiêu chí hoàn thành**:
  - Xử lý đúng cả 3 lệnh bắt buộc `NHAP`, `XEM`, `TOP` và lệnh `CSV`, `HELP`, `THOAT`.
  - Mọi đầu vào sai đều trả về `ERR|...` rõ ràng, không văng exception ra ngoài.
- **Test cần có**:
  - Test từng lệnh hợp lệ: `NHAP`, `XEM SV`, `XEM LOP`, `TOP`, `TOP <maLop>`, `CSV`, `HELP`, `THOAT`.
  - Test các lệnh sai cú pháp, thiếu tham số, điểm không phải số, điểm ngoài `[0, 10]`, sinh viên không tồn tại.

---

### CN08 – Máy chủ TCP đa luồng (`MayChuDiem`)
- **Mã chức năng**: `CN08`
- **Tên chức năng**: Máy chủ TCP phục vụ nhiều giảng viên đồng thời bằng bể luồng `ExecutorService`.
- **Mô tả**: Lắng nghe kết nối TCP trên cổng cấu hình, mỗi kết nối của giảng viên được giao cho một `XuLyKetNoiClient` (`Runnable`) chạy trên bể luồng, kết hợp chạy nền `TacVuNenService`.
- **Đầu vào**:
  - Cổng lắng nghe (mặc định `5000`), số luồng trong pool (ví dụ `10` hoặc `20`), thư mục dữ liệu `data/`.
  - Luồng văn bản gửi tới từ các `Socket` client.
- **Đầu ra**:
  - Phản hồi tương ứng cho từng client qua `PrintWriter`.
  - Log hoạt động kết nối/ngắt kết nối trên console server.
- **Quy tắc xử lý**:
  - Dùng `ServerSocket` trong `try-with-resources` (hoặc quản lý đóng khi `stop()`).
  - Dùng `Executors.newFixedThreadPool(...)` để nộp `new XuLyKetNoiClient(clientSocket, boXuLyLenh)`.
  - Trong `XuLyKetNoiClient`: dùng `try (Socket s = socket)` + `BufferedReader` (`UTF-8`) + `PrintWriter(..., true, UTF-8)`, đọc từng dòng tới khi `null` hoặc nhận lệnh `THOAT`.
  - Hỗ trợ phương thức `start()` / `stop()` để dễ kiểm thử tích hợp tự động trên cổng `0` (ephemeral port) hoặc cổng chỉ định.
- **Trường hợp biên**:
  - Client ngắt kết nối đột ngột giữa chừng -> `readLine()` trả `null` hoặc `IOException` -> đóng `Socket` sạch sẽ, không ảnh hưởng các client khác và luồng `accept()`.
  - Nhiều client kết nối đồng thời gửi `NHAP` cho các lớp khác nhau và cùng lớp -> tất cả nhận phản hồi đúng, không deadlock.
  - Cổng đã bị chiếm -> báo lỗi `IOException` rõ ràng.
- **Kiến thức Java sử dụng & chương tương ứng**:
  - `ServerSocket`, `Socket`, `BufferedReader`, `PrintWriter(..., true)`: **Chương 5** (trang 12–16).
  - Mô hình `thread-per-connection` với `ExecutorService` và `Runnable` (`ClientHandler`): **Chương 5** (trang 20–23), **Chương 4** (trang 9, 23).
  - `try-with-resources`: **Chương 6** (trang 18).
- **Chức năng phụ thuộc**: `CN02`, `CN05`, `CN06`, `CN07`.
- **Tiêu chí hoàn thành**:
  - Nhiều client TCP kết nối song song, nhập điểm và truy vấn đồng thời thành công.
  - Đóng server sạch sẽ, giải phóng port và lưu dữ liệu trước khi thoát.
- **Test cần có**:
  - Test tích hợp mở `MayChuDiem` thật trên `localhost` (cổng `0` tự cấp), kết nối đồng thời 4 client bằng `Socket` thực tế gửi `NHAP`, `XEM`, `TOP`, `THOAT`, kiểm tra phản hồi và dữ liệu cuối cùng.

---

### CN09 – Máy khách TCP console cho giảng viên (`MayKhachGiangVien`)
- **Mã chức năng**: `CN09`
- **Tên chức năng**: Giao diện dòng lệnh cho giảng viên kết nối máy chủ TCP và thao tác nhập/xem/thống kê điểm.
- **Mô tả**: Chương trình client chạy trên terminal, kết nối `Socket(host, port)`, hiển thị hướng dẫn/menu lệnh thân thiện và gửi nhận thông điệp với máy chủ TCP.
- **Đầu vào**:
  - Địa chỉ máy chủ (`localhost` mặc định), cổng (`5000` mặc định).
  - Dữ liệu nhập từ bàn phím giảng viên (`NHAP`, `XEM`, `TOP`, `CSV`, `THOAT` hoặc chọn theo số thứ tự menu).
- **Đầu ra**: Hiển thị kết quả phản hồi của server trên màn hình console của giảng viên.
- **Quy tắc xử lý**:
  - Kết nối `Socket` trong `try-with-resources`, đọc dòng chào mừng và giao tiếp với server theo giao thức thống nhất (hỗ trợ phản hồi nhiều dòng kết thúc bằng dòng đánh dấu `END` để hiển thị trọn vẹn bảng `XEM` / `TOP`).
  - Hỗ trợ cả nhập lệnh trực tiếp (`NHAP SV01 ...`) lẫn hướng dẫn cú pháp nhanh để giảng viên dễ dùng khi demo/bảo vệ.
- **Trường hợp biên**:
  - Server chưa bật hoặc từ chối kết nối (`ConnectException`) -> thông báo lỗi dễ hiểu cho người dùng thay vì in stack trace thô.
  - Server tắt đột ngột khi client đang mở -> phát hiện `readLine() == null` và thoát gọn gàng.
  - Giảng viên nhấn Enter dòng trống -> bỏ qua, nhắc nhập lại mà không gửi lệnh rỗng gây lỗi.
- **Kiến thức Java sử dụng & chương tương ứng**:
  - `Socket`, `BufferedReader`, `PrintWriter`, đọc `System.in`: **Chương 5** (trang 17–18).
  - `try-with-resources`, xử lý ngoại lệ: **Chương 6** (trang 17–18).
- **Chức năng phụ thuộc**: `CN07`, `CN08`.
- **Tiêu chí hoàn thành**:
  - Giảng viên có thể chạy 2+ cửa sổ client cùng lúc, nhập điểm cho các lớp khác nhau, xem điểm, xem Top 3, xuất CSV và thoát bình thường.
- **Test cần có**:
  - Test hàm định dạng lệnh/giao tiếp client với luồng `InputStream`/`OutputStream` giả lập hoặc kết nối thật tới `MayChuDiem` trong kịch bản kiểm thử tích hợp.

---

## Mở rộng tự chọn đã bổ sung (`CN10`)

- **Mã chức năng**: `CN10`
- **Tên chức năng**: Thêm sinh viên/học phần từ Client (`THEM SV/HP`), thống kê phân bố học lực (`THONGKE`) và xuất CSV riêng theo lớp (`CSV LOP`).
- **Đầu vào**:
  - `THEM SV <maSV> "<hoTen>" <maLop>`
  - `THEM HP <maHP> "<tenHP>" <soTinChi>`
  - `THONGKE`
  - `CSV LOP <maLop> [tenTep.csv]`
- **Đầu ra**: Phản hồi `OK|...` / `ERR|...` và tệp CSV theo lớp trong `data/`.
- **Kiến thức Java**: `Collectors.groupingBy(..., Collectors.counting())` (**Chương 2, trang 35**), `EnumMap`, `switch expression` (**Chương 6, trang 10**).
- **Test cần có**: `CN10MoRongTest` (thống kê 4 bậc học lực, `THEM SV/HP` có ngoặc kép, thiếu ngoặc kép đóng, xuất `CSV LOP`, lớp không tồn tại).
