# 4. SƠ ĐỒ TUẦN TỰ CHO CÁC LUỒNG CHÍNH

## 4.1. Nhiều giảng viên nhập điểm đồng thời (`NHAP` cùng lớp vs khác lớp)

```mermaid
sequenceDiagram
    actor GV1 as "Giảng viên 1 (Lớp K21A)"
    actor GV2 as "Giảng viên 2 (Lớp K21A)"
    participant S as "MayChuDiem (ExecutorService)"
    participant H1 as "XuLyKetNoiClient #1"
    participant H2 as "XuLyKetNoiClient #2"
    participant CMD as "BoXuLyLenh"
    participant KHO as "KhoDuLieuDiem"
    participant LOCK as "ReentrantLock (K21A)"

    GV1->>S: "TCP + NHAP SV01 IT101 2025-1 8 8.5 9"
    S->>H1: "Giao Socket + setSoTimeout(300s)"
    GV2->>S: "TCP + NHAP SV02 IT101 2025-1 7 7.5 8"
    S->>H2: "Giao Socket + setSoTimeout(300s)"

    H1->>CMD: "xuLy(lenh #1)"
    CMD->>KHO: "nhapDiem(diem SV01)"
    KHO->>LOCK: "lock.lock() - thành công"

    H2->>CMD: "xuLy(lenh #2)"
    CMD->>KHO: "nhapDiem(diem SV02)"
    KHO->>LOCK: "lock.lock() - chờ luồng #1 nhả khóa"

    Note over KHO,LOCK: "Kiểm tra lại maLop khớp rồi cập nhật Map<String, List<Diem>>"
    KHO->>LOCK: "finally: lock.unlock()"
    KHO-->>CMD: "Hoàn tất lưu SV01"
    CMD-->>H1: "OK|Đã lưu điểm..."
    H1-->>GV1: "Gửi phản hồi + <<END>>"

    Note over LOCK: "Luồng #2 nhận khóa K21A"
    KHO->>LOCK: "Lưu SV02 xong -> finally: lock.unlock()"
    KHO-->>CMD: "Hoàn tất lưu SV02"
    CMD-->>H2: "OK|Đã lưu điểm..."
    H2-->>GV2: "Gửi phản hồi + <<END>>"
```

> **Ghi chú**: Nếu Giảng viên 2 nhập điểm cho lớp `K21B`, luồng #2 nhận `ReentrantLock("K21B")` khác nên chạy **song song thực sự** không cần chờ `K21A`.

---

## 4.2. Luồng xem điểm và kiểm tra cảnh báo học vụ (`XEM`)

```mermaid
sequenceDiagram
    actor GV as "Giảng viên"
    participant CLI as "MayKhachGiangVien"
    participant H as "XuLyKetNoiClient"
    participant CMD as "BoXuLyLenh"
    participant NV as "NghiepVuDiem"

    GV->>CLI: "XEM SV SV03"
    CLI->>H: "Gửi dòng lệnh qua Socket"
    H->>CMD: "xuLy('XEM SV SV03')"
    CMD->>NV: "tinhGpaTichLuy('SV03')"
    NV-->>CMD: "gpa = 4.25"
    CMD->>NV: "xepLoai('SV03')"
    NV-->>CMD: "HocLuc.YEU"
    CMD->>NV: "kiemTraCanhBaoHocVu('SV03', 5.0)"
    NV-->>CMD: "Optional.of(CanhBaoHocVu)"
    CMD-->>H: "KetQuaLenh(các dòng bảng điểm + cảnh báo)"
    H-->>CLI: "Gửi từng dòng + <<END>>"
    CLI-->>GV: "docVaInPhanHoi -> in màn hình"
```

---

## 4.3. Luồng thống kê (`TOP`, `THONGKE`) và xuất CSV (`CSV`, `CSV LOP`)

```mermaid
sequenceDiagram
    actor GV as "Giảng viên"
    participant CMD as "BoXuLyLenh"
    participant NV as "NghiepVuDiem"
    participant FILE as "LuuTruTepService"

    GV->>CMD: "TOP"
    CMD->>NV: "tinhTrungBinhTheoLop() [groupingBy + averagingDouble]"
    NV-->>CMD: "Map<MaLop, DiemTB>"
    CMD->>NV: "layTop3MoiLop() [Streams sorted + limit(3)]"
    NV-->>CMD: "Map<MaLop, List<KetQuaSinhVien>>"
    CMD-->>GV: "TB từng lớp & Top 3 mỗi lớp"

    GV->>CMD: "THONGKE"
    CMD->>NV: "thongKeXepLoai() [groupingBy + counting]"
    NV-->>CMD: "Map<HocLuc, Long>"
    CMD-->>GV: "Số lượng SV từng bậc học lực"

    GV->>CMD: "CSV LOP K21A"
    CMD->>FILE: "xuatBangDiemCsvTheoLop(kho, nv, 'K21A', ...)"
    FILE-->>CMD: "Path tới data/bang-diem-K21A.csv"
    CMD-->>GV: "OK|Đã xuất bảng điểm CSV lớp K21A"
```

---

## 4.4. Luồng nền định kỳ (`ScheduledExecutorService`)

```mermaid
sequenceDiagram
    participant SCH as "ScheduledExecutorService"
    participant BG as "TacVuNenService"
    participant NV as "NghiepVuDiem"
    participant FILE as "LuuTruTepService"
    participant KHO as "KhoDuLieuDiem"

    loop "Mỗi 5 giây (CHU_KY_MAC_DINH_MS)"
        SCH->>BG: "chayMotChuKyAnToan()"
        BG->>NV: "capNhatCacheGpa()"
        NV->>KHO: "layTatCaSinhVien() & layDiemCuaSinhVien()"
        NV-->>NV: "Cập nhật cache GPA SV & TB lớp"
        BG->>FILE: "luuDuLieu(kho)"
        FILE->>KHO: "layBanSaoTatCaDiem() (khóa từng lớp)"
        FILE-->>FILE: "Ghi tệp .tmp rồi Files.move sang sinhvien.csv, hocphan.csv, diem.csv"
    end
```
