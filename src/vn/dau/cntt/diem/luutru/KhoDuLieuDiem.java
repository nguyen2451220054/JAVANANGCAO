package vn.dau.cntt.diem.luutru;

import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.KiemTraDuLieu;
import vn.dau.cntt.diem.model.SinhVien;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;

/**
 * Kho lưu trữ dữ liệu khoa trong bộ nhớ với cơ chế khóa ReentrantLock riêng cho từng lớp.
 */
public class KhoDuLieuDiem {

    private final Map<String, SinhVien> sinhVienMap = new ConcurrentHashMap<>();
    private final Map<String, HocPhan> hocPhanMap = new ConcurrentHashMap<>();
    private final Map<String, List<Diem>> diemTheoSinhVien = new ConcurrentHashMap<>();
    private final Map<String, ReentrantLock> khoaTheoLop = new ConcurrentHashMap<>();

    /**
     * Lấy hoặc tạo mới đối tượng khóa ReentrantLock riêng cho từng mã lớp.
     */
    public ReentrantLock layKhoaTheoLop(String maLop) {
        String maLopSach = KiemTraDuLieu.chuanHoaChuoi(maLop, "Mã lớp");
        return khoaTheoLop.computeIfAbsent(maLopSach, k -> new ReentrantLock());
    }

    public void themSinhVien(SinhVien sv) {
        if (sv == null) {
            throw new DuLieuKhongHopLeException("Sinh viên không được null");
        }
        while (true) {
            SinhVien hienTai = sinhVienMap.get(sv.maSV());
            String lopCu = hienTai == null ? null : hienTai.maLop();
            if (lopCu == null || lopCu.equals(sv.maLop())) {
                ReentrantLock lock = layKhoaTheoLop(sv.maLop());
                lock.lock();
                try {
                    SinhVien kiemTraLai = sinhVienMap.get(sv.maSV());
                    if (kiemTraLai == null || kiemTraLai.maLop().equals(sv.maLop())) {
                        sinhVienMap.put(sv.maSV(), sv);
                        diemTheoSinhVien.computeIfAbsent(sv.maSV(), k -> new ArrayList<>());
                        return;
                    }
                } finally {
                    lock.unlock();
                }
            } else {
                // Giành 2 khóa theo thứ tự từ điển cố định để phòng tránh deadlock khi đổi lớp
                String lopDau = lopCu.compareTo(sv.maLop()) <= 0 ? lopCu : sv.maLop();
                String lopSau = lopCu.compareTo(sv.maLop()) <= 0 ? sv.maLop() : lopCu;
                ReentrantLock khoaDau = layKhoaTheoLop(lopDau);
                ReentrantLock khoaSau = layKhoaTheoLop(lopSau);
                khoaDau.lock();
                try {
                    khoaSau.lock();
                    try {
                        SinhVien kiemTraLai = sinhVienMap.get(sv.maSV());
                        if (kiemTraLai != null && kiemTraLai.maLop().equals(lopCu)) {
                            sinhVienMap.put(sv.maSV(), sv);
                            diemTheoSinhVien.computeIfAbsent(sv.maSV(), k -> new ArrayList<>());
                            return;
                        }
                    } finally {
                        khoaSau.unlock();
                    }
                } finally {
                    khoaDau.unlock();
                }
            }
        }
    }

    public void themHocPhan(HocPhan hp) {
        if (hp == null) {
            throw new DuLieuKhongHopLeException("Học phần không được null");
        }
        hocPhanMap.put(hp.maHP(), hp);
    }

    public Optional<SinhVien> timSinhVien(String maSV) {
        if (maSV == null || maSV.strip().isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(sinhVienMap.get(maSV.strip()));
    }

    public Optional<HocPhan> timHocPhan(String maHP) {
        if (maHP == null || maHP.strip().isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(hocPhanMap.get(maHP.strip()));
    }

    public SinhVien laySinhVienBatBuoc(String maSV) {
        String maSach = KiemTraDuLieu.chuanHoaChuoi(maSV, "Mã sinh viên");
        SinhVien sv = sinhVienMap.get(maSach);
        if (sv == null) {
            throw new KhongTimThayException("Không tìm thấy sinh viên: " + maSach);
        }
        return sv;
    }

    public HocPhan layHocPhanBatBuoc(String maHP) {
        String maSach = KiemTraDuLieu.chuanHoaChuoi(maHP, "Mã học phần");
        HocPhan hp = hocPhanMap.get(maSach);
        if (hp == null) {
            throw new KhongTimThayException("Không tìm thấy học phần: " + maSach);
        }
        return hp;
    }

    /**
     * Nhập hoặc cập nhật điểm cho sinh viên; khóa đồng thời theo lớp hiện tại của sinh viên đó.
     */
    public void nhapDiem(Diem diem) {
        if (diem == null) {
            throw new DuLieuKhongHopLeException("Bản ghi điểm không được null");
        }
        thucThiVoiKhoaSinhVien(diem.maSV(), sv -> {
            layHocPhanBatBuoc(diem.maHP());
            List<Diem> ds = diemTheoSinhVien.computeIfAbsent(sv.maSV(), k -> new ArrayList<>());
            for (int i = 0; i < ds.size(); i++) {
                Diem hienTai = ds.get(i);
                if (hienTai.maHP().equals(diem.maHP()) && hienTai.hocKy().equals(diem.hocKy())) {
                    ds.set(i, diem);
                    return null;
                }
            }
            ds.add(diem);
            return null;
        });
    }

    /**
     * Trả về bản sao bất biến danh sách điểm của một sinh viên (an toàn luồng).
     */
    public List<Diem> layDiemCuaSinhVien(String maSV) {
        return thucThiVoiKhoaSinhVien(maSV, sv -> {
            List<Diem> ds = diemTheoSinhVien.get(sv.maSV());
            return ds == null ? List.of() : List.copyOf(ds);
        });
    }

    private <T> T thucThiVoiKhoaSinhVien(String maSV, Function<SinhVien, T> hanhDong) {
        while (true) {
            SinhVien sv = laySinhVienBatBuoc(maSV);
            ReentrantLock lock = layKhoaTheoLop(sv.maLop());
            lock.lock();
            try {
                SinhVien svHienTai = sinhVienMap.get(sv.maSV());
                if (svHienTai == null) {
                    throw new KhongTimThayException("Không tìm thấy sinh viên: " + sv.maSV());
                }
                if (svHienTai.maLop().equals(sv.maLop())) {
                    return hanhDong.apply(svHienTai);
                }
            } finally {
                lock.unlock();
            }
        }
    }

    public List<SinhVien> layTatCaSinhVien() {
        return List.copyOf(sinhVienMap.values());
    }

    public List<HocPhan> layTatCaHocPhan() {
        return List.copyOf(hocPhanMap.values());
    }

    /**
     * Tạo bản sao toàn bộ Map<String, List<Diem>> an toàn cho luồng đọc/lưu tệp.
     */
    public Map<String, List<Diem>> layBanSaoTatCaDiem() {
        Map<String, List<Diem>> banSao = new LinkedHashMap<>();
        for (SinhVien sv : layTatCaSinhVien()) {
            banSao.put(sv.maSV(), layDiemCuaSinhVien(sv.maSV()));
        }
        return Map.copyOf(banSao);
    }

    public void xoaTatCa() {
        sinhVienMap.clear();
        hocPhanMap.clear();
        diemTheoSinhVien.clear();
        khoaTheoLop.clear();
    }
}
