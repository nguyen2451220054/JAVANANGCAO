# 2. SƠ ĐỒ KIẾN TRÚC CÁC TẦNG

Hệ thống tổ chức theo 5 tầng độc lập, đóng gói thành 2 tệp thực thi `.jar` trong `dist/`:

```mermaid
flowchart TD
    subgraph UI["Tầng Giao diện Console (giaodien)"]
        C1["MayKhachGiangVien 1 (may-khach-giang-vien.jar)"]
        C2["MayKhachGiangVien 2"]
        CN["MayKhachGiangVien N"]
    end

    subgraph NET["Tầng Mạng TCP & Điều phối Lệnh (mang)"]
        SRV["MayChuDiem (may-chu-diem.jar | ServerSocket + FixedThreadPool)"]
        HD["XuLyKetNoiClient (Runnable | setSoTimeout | <<END>>)"]
        CMD["BoXuLyLenh (switch expression + tachToken hỗ trợ ngoặc kép)"]
    end

    subgraph BIZ["Tầng Nghiệp vụ & Luồng nền (nghiepvu)"]
        NV["NghiepVuDiem (GPA, HocLuc, averagingDouble, Top 3, Thống kê, Optional Cảnh báo)"]
        BG["TacVuNenService (ScheduledExecutorService)"]
    end

    subgraph REPO["Tầng Lưu trữ & Đồng thời (luutru)"]
        KHO["KhoDuLieuDiem (Map<String, List<Diem>> + ReentrantLock theo lớp)"]
        FILE["LuuTruTepService (CSV UTF-8, ghi .tmp, đọc có/không header)"]
    end

    subgraph MODEL["Tầng Mô hình & Ngoại lệ (model)"]
        MOD["SinhVien, HocPhan, Diem, KetQuaSinhVien, CanhBaoHocVu, HocLuc, KiemTraDuLieu"]
        EXC["DuLieuKhongHopLeException, KhongTimThayException"]
    end

    C1 -->|"TCP Socket UTF-8"| SRV
    C2 -->|"TCP Socket UTF-8"| SRV
    CN -->|"TCP Socket UTF-8"| SRV
    SRV --> HD
    HD --> CMD
    CMD --> NV
    CMD --> KHO
    CMD --> FILE
    BG --> NV
    BG --> FILE
    NV --> KHO
    FILE --> KHO
    KHO --> MOD
    NV --> MOD
    CMD --> EXC
    KHO --> EXC
```
