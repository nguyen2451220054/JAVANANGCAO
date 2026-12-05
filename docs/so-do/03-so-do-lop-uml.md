# 3. SƠ ĐỒ LỚP UML

Sơ đồ lớp phản ánh chính xác các lớp, `record`, `enum`, thuộc tính và phương thức trong mã nguồn hiện tại:

```mermaid
classDiagram
    class SinhVien {
        <<record>>
        +String maSV
        +String hoTen
        +String maLop
    }

    class HocPhan {
        <<record>>
        +String maHP
        +String tenHP
        +int soTinChi
    }

    class Diem {
        <<record>>
        +String maSV
        +String maHP
        +String hocKy
        +double chuyenCan
        +double giuaKy
        +double cuoiKy
        +tinhDiemTongKet() double
    }

    class HocLuc {
        <<enumeration>>
        GIOI
        KHA
        TRUNG_BINH
        YEU
        -double nguong
        -String tenHienThi
        +tu(double gpa) HocLuc$
        +moTaChiTiet() String
    }

    class KetQuaSinhVien {
        <<record>>
        +SinhVien sinhVien
        +double gpa
        +HocLuc hocLuc
    }

    class CanhBaoHocVu {
        <<record>>
        +String maSV
        +String kyTruoc
        +double gpaKyTruoc
        +String kySau
        +double gpaKySau
        +double nguong
        +taoThongDiep() String
    }

    class KiemTraDuLieu {
        <<utility>>
        +chuanHoaChuoi(String giaTri, String tenTruong) String$
        +kiemTraDiem(double diem, String tenTruong) double$
    }

    class DuLieuKhongHopLeException {
        <<RuntimeException>>
    }

    class KhongTimThayException {
        <<RuntimeException>>
    }

    class KhoDuLieuDiem {
        -Map~String, SinhVien~ sinhVienMap
        -Map~String, HocPhan~ hocPhanMap
        -Map~String, List~Diem~~ diemTheoSinhVien
        -Map~String, ReentrantLock~ khoaTheoLop
        +layKhoaTheoLop(String maLop) ReentrantLock
        +themSinhVien(SinhVien sv) void
        +themHocPhan(HocPhan hp) void
        +nhapDiem(Diem diem) void
        +layDiemCuaSinhVien(String maSV) List~Diem~
        +layTatCaSinhVien() List~SinhVien~
        +layTatCaHocPhan() List~HocPhan~
        +layBanSaoTatCaDiem() Map~String, List~Diem~~
        +xoaTatCa() void
    }

    class NghiepVuDiem {
        +double NGUONG_CANH_BAO_MAC_DINH$
        -KhoDuLieuDiem kho
        -Map~String, Double~ cacheGpaSinhVien
        -Map~String, Double~ cacheTrungBinhLop
        +tinhGpaTichLuy(String maSV) double
        +tinhGpaTheoKy(String maSV) Map~String, Double~
        +xepLoai(String maSV) HocLuc
        +taoKetQua(SinhVien sv) KetQuaSinhVien
        +tinhTrungBinhTheoLop() Map~String, Double~
        +layTop3MoiLop() Map~String, List~KetQuaSinhVien~~
        +layTop3TheoLop(String maLop) List~KetQuaSinhVien~
        +kiemTraCanhBaoHocVu(String maSV, double nguong) Optional~CanhBaoHocVu~
        +thongKeXepLoai() Map~HocLuc, Long~
        +capNhatCacheGpa() void
    }

    class LuuTruTepService {
        -Path thuMucDuLieu
        -Object khoaGhiTep
        +luuDuLieu(KhoDuLieuDiem kho) void
        +napDuLieu(KhoDuLieuDiem kho) boolean
        +xuatBangDiemCsv(KhoDuLieuDiem kho, NghiepVuDiem nv, Path tepCsvDich) Path
        +xuatBangDiemCsvTheoLop(KhoDuLieuDiem kho, NghiepVuDiem nv, String maLop, Path tepCsvDich) Path
    }

    class TacVuNenService {
        +long CHU_KY_MAC_DINH_MS$
        -KhoDuLieuDiem kho
        -NghiepVuDiem nghiepVu
        -LuuTruTepService luuTru
        -ScheduledExecutorService scheduler
        -AtomicInteger soLanChay
        -volatile boolean dangChay
        +batDau(long chuKyMs) void
        +dung() void
        +chayMotChuKy() void
        +close() void
    }

    class BoXuLyLenh {
        -KhoDuLieuDiem kho
        -NghiepVuDiem nghiepVu
        -LuuTruTepService luuTru
        +xuLy(String dongLenh) KetQuaLenh
    }

    class MayChuDiem {
        +int CONG_MAC_DINH$
        +int SO_LUONG_MAC_DINH$
        +String DAU_KET_THUC$
        -ServerSocket serverSocket
        -ExecutorService pool
        -TacVuNenService tacVuNen
        -BoXuLyLenh boXuLyLenh
        -int thoiGianChoClientMs
        +khoiDong() void
        +khoiDongKhongChan() void
        +dung() void
        +napHoacTaoDuLieuMau(KhoDuLieuDiem kho, LuuTruTepService luuTru) void$
    }

    class XuLyKetNoiClient {
        +int THOI_GIAN_CHO_MAC_DINH_MS$
        -Socket socket
        -BoXuLyLenh boXuLyLenh
        -int thoiGianChoMs
        +run() void
    }

    class MayKhachGiangVien {
        -String host
        -int port
        +chayPhien(BufferedReader banPhim, PrintStream manHinh) void
    }

    SinhVien ..> KiemTraDuLieu : validate
    HocPhan ..> KiemTraDuLieu : validate
    Diem ..> KiemTraDuLieu : validate
    KiemTraDuLieu ..> DuLieuKhongHopLeException : ném
    KhoDuLieuDiem ..> KhongTimThayException : ném
    KhoDuLieuDiem "1" o-- "*" SinhVien : quản lý
    KhoDuLieuDiem "1" o-- "*" HocPhan : quản lý
    KhoDuLieuDiem "1" o-- "*" Diem : Map maSV -> List
    NghiepVuDiem --> KhoDuLieuDiem : đọc dữ liệu
    NghiepVuDiem ..> HocLuc : xếp loại
    NghiepVuDiem ..> KetQuaSinhVien : trả về
    NghiepVuDiem ..> CanhBaoHocVu : Optional
    LuuTruTepService --> KhoDuLieuDiem : đọc/ghi
    LuuTruTepService --> NghiepVuDiem : lấy GPA & xếp loại
    TacVuNenService --> NghiepVuDiem : cập nhật cache
    TacVuNenService --> LuuTruTepService : lưu định kỳ
    BoXuLyLenh --> KhoDuLieuDiem : NHAP / THEM
    BoXuLyLenh --> NghiepVuDiem : XEM / TOP / THONGKE
    BoXuLyLenh --> LuuTruTepService : CSV / CSV LOP
    MayChuDiem *-- XuLyKetNoiClient : tạo cho mỗi Socket
    MayChuDiem --> TacVuNenService : quản lý vòng đời
    XuLyKetNoiClient --> BoXuLyLenh : gọi xuLy
    MayKhachGiangVien ..> MayChuDiem : kết nối TCP
```
