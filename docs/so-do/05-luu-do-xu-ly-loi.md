# 5. LƯU ĐỒ XỬ LÝ PHẦN LÕI

## 5.1. Lưu đồ nhập điểm có kiểm tra đổi lớp (`KhoDuLieuDiem.thucThiVoiKhoaSinhVien`)

```mermaid
flowchart TD
    Start(["Bắt đầu nhapDiem(Diem diem)"]) --> CheckNull{"diem == null?"}
    CheckNull -- "Có" --> ErrNull["Ném DuLieuKhongHopLeException"]
    CheckNull -- "Không" --> FindSV["Tìm SinhVien sv theo maSV"]
    FindSV --> ExistSV{"Tìm thấy sv?"}
    ExistSV -- "Không" --> ErrSV["Ném KhongTimThayException"]
    ExistSV -- "Có" --> GetLock["Lấy ReentrantLock theo sv.maLop()"]
    GetLock --> Acquire["lock.lock()"]
    Acquire --> ReCheck{"svHienTai.maLop() == sv.maLop()?"}
    ReCheck -- "Không (vừa đổi lớp)" --> UnlockRetry["finally: lock.unlock() -> quay lại lấy lớp mới"]
    UnlockRetry --> FindSV
    ReCheck -- "Có" --> ExistHP{"HocPhan tồn tại?"}
    ExistHP -- "Không" --> ErrHP["Ném KhongTimThayException -> finally unlock"]
    ExistHP -- "Có" --> FindOld{"Đã có điểm cùng (maHP, hocKy)?"}
    FindOld -- "Có" --> Replace["Ghi đè điểm cũ trong List<Diem>"]
    FindOld -- "Không" --> Append["Thêm diem mới vào List<Diem>"]
    Replace --> Unlock["finally: lock.unlock()"]
    Append --> Unlock
    Unlock --> End(["Kết thúc"])
```

---

## 5.2. Lưu đồ đổi lớp an toàn chống Deadlock (`KhoDuLieuDiem.themSinhVien`)

```mermaid
flowchart TD
    Start(["themSinhVien(SinhVien sv)"]) --> CheckNull{"sv == null?"}
    CheckNull -- "Có" --> Err["Ném DuLieuKhongHopLeException"]
    CheckNull -- "Không" --> CheckOld{"SV đã tồn tại với lopCu != sv.maLop()?"}
    CheckOld -- "Không đổi lớp" --> LockOne["Khóa ReentrantLock(sv.maLop())"]
    LockOne --> SaveOne["Kiểm tra lại -> put vào sinhVienMap -> finally unlock"]
    CheckOld -- "Có đổi lớp" --> Order["Sắp xếp (lopCu, sv.maLop()) theo compareTo tăng dần"]
    Order --> LockTwo["Khóa lopDau -> lồng khóa lopSau"]
    LockTwo --> Verify{"sinhVienMap.get(maSV).maLop() vẫn là lopCu?"}
    Verify -- "Có" --> SaveTwo["Cập nhật sinhVienMap + khởi tạo List<Diem> nếu thiếu"]
    Verify -- "Không" --> UnlockTwo["Nhả 2 khóa (trong finally) -> lặp lại"]
    UnlockTwo --> CheckOld
    SaveTwo --> Done(["Nhả 2 khóa -> Kết thúc"])
    SaveOne --> Done
```

---

## 5.3. Lưu đồ tính GPA, xếp loại `HocLuc` và cảnh báo học vụ (`Optional`)

```mermaid
flowchart TD
    Start(["kiemTraCanhBaoHocVu(maSV, nguong)"]) --> GpaKy["Tính GPA từng kỳ vào TreeMap<String, Double>"]
    GpaKy --> SizeCheck{"Số kỳ có điểm < 2?"}
    SizeCheck -- "Có" --> RetEmpty["Trả về Optional.empty()"]
    SizeCheck -- "Không" --> Iter["Duyệt cặp 2 kỳ liên tiếp (ky[i], ky[i+1])"]
    Iter --> Cond{"gpa[i] < nguong VÀ gpa[i+1] < nguong?"}
    Cond -- "Đúng" --> RetOpt["Trả về Optional.of(CanhBaoHocVu)"]
    Cond -- "Sai" --> Next{"Còn cặp kỳ kế tiếp?"}
    Next -- "Có" --> Iter
    Next -- "Không" --> RetEmpty
```
