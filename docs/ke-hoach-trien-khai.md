# KẾ HOẠCH TRIỂN KHAI DỰ ÁN – ĐỀ TÀI 2 (AJP201)

## 1. Mục tiêu và nguyên tắc thực hiện
- **Ngôn ngữ & phiên bản**: Java 21 (JDK 21), không thêm thư viện/framework ngoài.
- **Bám sát bài giảng**: Ưu tiên kiến thức trong 6 slide môn AJP201; các thành phần bổ sung (`ScheduledExecutorService`, ghi tệp CSV, test thuần Java 21) đã được thống nhất.
- **Quy trình TDD cho từng chức năng (Giai đoạn 5)**:
  1. Đọc yêu cầu chức năng.
  2. Xác định class, method, file cần tạo/sửa.
  3. Viết test trước (trường hợp bình thường + trường hợp biên).
  4. Chạy test để xác nhận thất bại đúng lý do chưa triển khai.
  5. Viết code Java 21 đáp ứng yêu cầu.
  6. Biên dịch toàn bộ project.
  7. Chạy lại test chức năng vừa làm.
  8. Chạy toàn bộ test hồi quy.
  9. Sửa lỗi nếu có và lặp lại cho đến khi đạt.
  10. Giải thích chi tiết code bằng tiếng Việt (theo Giai đoạn 8) và cập nhật tài liệu `docs/giai-thich-code.md`.

---

## 2. Lộ trình theo từng giai đoạn

| Giai đoạn | Nội dung chính | Sản phẩm đầu ra | Trạng thái |
|---|---|---|---|
| **Giai đoạn 1** | Đọc 6 slide + ảnh `main.pdf`, phân tích yêu cầu Đề tài 2 | `docs/phan-tich-de-tai.md` | Hoàn thành |
| **Giai đoạn 2** | Chia nhỏ chức năng, xác định phụ thuộc và kế hoạch triển khai | `docs/danh-sach-chuc-nang.md`, `docs/ke-hoach-trien-khai.md` | Hoàn thành (chờ xác nhận) |
| **Giai đoạn 3** | Thiết kế hệ thống (phân rã chức năng, kiến trúc tầng, UML, tuần tự, lưu đồ lõi, dữ liệu) | Tài liệu & sơ đồ trong `docs/so-do/` | Chưa thực hiện |
| **Giai đoạn 4** | Trình bày cây thư mục, tạo cấu trúc project Java 21 và `README.md` | Cấu trúc `src/`, `test/`, `data/`, `README.md` | Chưa thực hiện |
| **Giai đoạn 5** | Triển khai lần lượt từ `CN01` đến `CN09` theo đúng quy trình 10 bước + giải thích code | Mã nguồn Java, unit/integration test, `docs/giai-thich-code.md` | Chưa thực hiện |
| **Giai đoạn 6** | Kiểm tra toàn diện đề bài, trường hợp biên, ngoại lệ, đóng tài nguyên, tối ưu | Báo cáo rà soát & test hồi quy đạt 100% | Chưa thực hiện |
| **Giai đoạn 7** | Hoàn thiện tài liệu bàn giao, `kiemthu.bat`, `docs/ket-qua-kiem-thu.txt`, `docs/cau-hoi-bao-ve.md` | Bộ bàn giao hoàn chỉnh, chạy được ngay bằng `kiemthu.bat` | Chưa thực hiện |

---

## 3. Thứ tự triển khai chi tiết trong Giai đoạn 5

Ưu tiên **Phần lõi -> Chức năng bắt buộc -> Mở rộng trong đề -> Giao tiếp mạng**:

| Thứ tự | Mã CN | Tên chức năng | Nhóm yêu cầu | Phụ thuộc | Trọng tâm kiểm thử |
|---|---|---|---|---|---|
| 1 | `CN01` | Mô hình dữ liệu (`SinhVien`, `HocPhan`, `Diem`), `enum HocLuc`, ngoại lệ riêng | Phần lõi | - | Validate compact constructor, biên xếp loại `HocLuc`, tính điểm thành phần |
| 2 | `CN02` | Kho dữ liệu `Map<String, List<Diem>>` & `ReentrantLock` theo lớp | Phần lõi | `CN01` | CRUD, ghi đè điểm, test đa luồng cùng lớp vs khác lớp |
| 3 | `CN03` | Tính GPA, xếp loại, `groupingBy` + `averagingDouble`, Top 3 mỗi lớp | Bắt buộc | `CN01`, `CN02` | GPA có trọng số tín chỉ, lớp `< 3` SV, đồng điểm, SV chưa có điểm |
| 4 | `CN04` | Cảnh báo học vụ 2 kỳ liên tiếp GPA `< 5.0` trả về `Optional` | Mở rộng (đề) | `CN01`–`CN03` | 0/1 kỳ, 2 kỳ liên tiếp, 3 kỳ ngắt quãng, giá trị biên `5.0` |
| 5 | `CN05` | Đọc/ghi tệp bền vững & xuất bảng điểm CSV | Bắt buộc | `CN01`–`CN04` | Round-trip ghi/đọc tệp, UTF-8 tiếng Việt, escape CSV, tệp thiếu/lỗi |
| 6 | `CN06` | Luồng nền tính lại GPA & lưu tệp định kỳ (`ScheduledExecutorService`) | Bắt buộc | `CN02`, `CN03`, `CN05` | Chạy định kỳ cập nhật cache + ghi tệp, dừng sạch sẽ |
| 7 | `CN07` | Bộ xử lý lệnh TCP (`NHAP`, `XEM`, `TOP`, `CSV`, `HELP`, `THOAT`) | Bắt buộc | `CN01`–`CN05` | `switch expression`, lệnh đúng, mọi trường hợp sai cú pháp/dữ liệu |
| 8 | `CN08` | Máy chủ TCP đa luồng (`ServerSocket` + `ExecutorService`) | Bắt buộc | `CN02`, `CN05`–`CN07` | Nhiều `Socket` client kết nối song song, đóng kết nối đột ngột |
| 9 | `CN09` | Máy khách TCP console cho giảng viên | Bắt buộc | `CN07`, `CN08` | Gửi lệnh & đọc phản hồi nhiều dòng, xử lý mất kết nối |

---

## 4. Rủi ro kỹ thuật & phương án phòng ngừa

1. **Tranh chấp dữ liệu giữa luồng TCP (`NHAP`) và luồng nền (`ScheduledExecutorService`)**:
   - *Giải pháp*: Dùng `ConcurrentHashMap` kết hợp `ReentrantLock` theo lớp; khi luồng nền đọc để tính GPA/lưu tệp sẽ lấy bản sao an toàn, tránh `ConcurrentModificationException`.
2. **Quên nhả `Lock` khi có lỗi nghiệp vụ**:
   - *Giải pháp*: Mọi thao tác khóa theo lớp luôn tuân thủ mẫu `lock.lock(); try { ... } finally { lock.unlock(); }` (Slide Chương 4, trang 19).
3. **Luồng `ScheduledExecutorService` bị dừng âm thầm nếu ném ngoại lệ chưa bắt**:
   - *Giải pháp*: Bắt `Exception` bên trong tác vụ định kỳ, ghi thông báo lỗi rõ ràng để các chu kỳ tiếp theo vẫn chạy bình thường.
4. **Dữ liệu bị kẹt bộ đệm qua TCP Socket hoặc thiếu đóng tài nguyên**:
   - *Giải pháp*: Luôn dùng `PrintWriter(out, true, UTF_8)` (`autoFlush = true`) và `try-with-resources` cho `Socket`, `ServerSocket`, luồng đọc/ghi tệp.
5. **Giao thức phản hồi nhiều dòng qua TCP**:
   - *Giải pháp*: Quy ước rõ khung phản hồi (ví dụ: kết thúc mỗi phản hồi bằng dòng `<<END>>`) để `MayKhachGiangVien` biết chính xác khi nào đọc xong phản hồi của các lệnh nhiều dòng như `XEM` hay `TOP` mà không bị treo chờ `readLine()`.

---

## 5. Tài liệu học tập & bảo vệ song song
- Sau mỗi chức năng từ `CN01` đến `CN09`, cập nhật ngay vào `docs/giai-thich-code.md` gồm: vai trò file, giải thích class/method, kiến thức Java theo slide, luồng xử lý, lỗi gặp phải (nếu có).
- Ở Giai đoạn 7, hoàn thiện `docs/cau-hoi-bao-ve.md` tổng hợp câu hỏi và trả lời mẫu phục vụ bảo vệ đồ án AJP201.
