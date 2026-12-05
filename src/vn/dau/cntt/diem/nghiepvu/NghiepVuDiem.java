package vn.dau.cntt.diem.nghiepvu;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.model.CanhBaoHocVu;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocLuc;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KetQuaSinhVien;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.KiemTraDuLieu;
import vn.dau.cntt.diem.model.SinhVien;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Tầng nghiệp vụ xử lý tính GPA, xếp loại học lực, thống kê bằng Streams API và cảnh báo học vụ.
 */
public class NghiepVuDiem {

    public static final double NGUONG_CANH_BAO_MAC_DINH = 5.0;

    private static final Comparator<KetQuaSinhVien> SAP_XEP_TOP =
            Comparator.comparingDouble(KetQuaSinhVien::gpa).reversed()
                    .thenComparing(kq -> kq.sinhVien().maSV());

    private final KhoDuLieuDiem kho;
    private final Map<String, Double> cacheGpaSinhVien = new ConcurrentHashMap<>();
    private final Map<String, Double> cacheTrungBinhLop = new ConcurrentHashMap<>();

    public NghiepVuDiem(KhoDuLieuDiem kho) {
        if (kho == null) {
            throw new DuLieuKhongHopLeException("Kho dữ liệu không được null");
        }
        this.kho = kho;
    }

    /**
     * Tính GPA trung bình có trọng số theo số tín chỉ từ một danh sách điểm.
     */
    private double tinhGpaTuDanhSach(List<Diem> danhSachDiem) {
        if (danhSachDiem == null || danhSachDiem.isEmpty()) {
            return 0.0;
        }
        double tongDiemCoTrongSo = 0.0;
        int tongTinChi = 0;
        for (Diem d : danhSachDiem) {
            HocPhan hp = kho.layHocPhanBatBuoc(d.maHP());
            tongDiemCoTrongSo += d.tinhDiemTongKet() * hp.soTinChi();
            tongTinChi += hp.soTinChi();
        }
        return tongTinChi == 0 ? 0.0 : tongDiemCoTrongSo / tongTinChi;
    }

    /**
     * Tính GPA tích lũy hệ 10 của sinh viên.
     */
    public double tinhGpaTichLuy(String maSV) {
        List<Diem> ds = kho.layDiemCuaSinhVien(maSV);
        return tinhGpaTuDanhSach(ds);
    }

    /**
     * Tính GPA theo từng học kỳ của sinh viên, trả về TreeMap sắp theo mã học kỳ tăng dần.
     */
    public Map<String, Double> tinhGpaTheoKy(String maSV) {
        List<Diem> ds = kho.layDiemCuaSinhVien(maSV);
        Map<String, List<Diem>> theoKy = ds.stream()
                .collect(Collectors.groupingBy(Diem::hocKy, TreeMap::new, Collectors.toList()));
        Map<String, Double> ketQua = new TreeMap<>();
        for (var entry : theoKy.entrySet()) {
            ketQua.put(entry.getKey(), tinhGpaTuDanhSach(entry.getValue()));
        }
        return ketQua;
    }

    /**
     * Xếp loại học lực của sinh viên dựa trên GPA tích lũy.
     */
    public HocLuc xepLoai(String maSV) {
        return HocLuc.tu(tinhGpaTichLuy(maSV));
    }

    /**
     * Tạo đối tượng KetQuaSinhVien cho một sinh viên.
     */
    public KetQuaSinhVien taoKetQua(SinhVien sv) {
        double gpa = tinhGpaTichLuy(sv.maSV());
        return new KetQuaSinhVien(sv, gpa, HocLuc.tu(gpa));
    }

    /**
     * Nhóm sinh viên theo lớp và tính điểm GPA trung bình của mỗi lớp bằng groupingBy + averagingDouble.
     */
    public Map<String, Double> tinhTrungBinhTheoLop() {
        return kho.layTatCaSinhVien().stream()
                .collect(Collectors.groupingBy(
                        SinhVien::maLop,
                        TreeMap::new,
                        Collectors.averagingDouble(sv -> tinhGpaTichLuy(sv.maSV()))));
    }

    /**
     * Nhóm theo lớp và trả về tối đa 3 sinh viên có GPA cao nhất mỗi lớp.
     */
    public Map<String, List<KetQuaSinhVien>> layTop3MoiLop() {
        Map<String, List<SinhVien>> nhomTheoLop = kho.layTatCaSinhVien().stream()
                .collect(Collectors.groupingBy(SinhVien::maLop, TreeMap::new, Collectors.toList()));

        Map<String, List<KetQuaSinhVien>> ketQua = new TreeMap<>();
        for (var entry : nhomTheoLop.entrySet()) {
            List<KetQuaSinhVien> top3 = entry.getValue().stream()
                    .map(this::taoKetQua)
                    .sorted(SAP_XEP_TOP)
                    .limit(3)
                    .toList();
            ketQua.put(entry.getKey(), top3);
        }
        return ketQua;
    }

    /**
     * Lấy tối đa 3 sinh viên có GPA cao nhất của một lớp cụ thể.
     */
    public List<KetQuaSinhVien> layTop3TheoLop(String maLop) {
        String lopSach = KiemTraDuLieu.chuanHoaChuoi(maLop, "Mã lớp");
        List<KetQuaSinhVien> ketQua = kho.layTatCaSinhVien().stream()
                .filter(sv -> sv.maLop().equals(lopSach))
                .map(this::taoKetQua)
                .sorted(SAP_XEP_TOP)
                .limit(3)
                .toList();
        if (ketQua.isEmpty()) {
            throw new KhongTimThayException("Không tìm thấy sinh viên nào thuộc lớp: " + lopSach);
        }
        return ketQua;
    }

    /**
     * Cập nhật bộ đệm GPA toàn khoa và trung bình lớp (phục vụ luồng nền định kỳ).
     */
    public void capNhatCacheGpa() {
        for (SinhVien sv : kho.layTatCaSinhVien()) {
            cacheGpaSinhVien.put(sv.maSV(), tinhGpaTichLuy(sv.maSV()));
        }
        Map<String, Double> tbMoi = tinhTrungBinhTheoLop();
        cacheTrungBinhLop.keySet().retainAll(tbMoi.keySet());
        cacheTrungBinhLop.putAll(tbMoi);
    }

    public Map<String, Double> layCacheGpaSinhVien() {
        return Map.copyOf(cacheGpaSinhVien);
    }

    public Map<String, Double> layCacheTrungBinhLop() {
        return Map.copyOf(cacheTrungBinhLop);
    }

    /**
     * Kiểm tra cảnh báo học vụ với ngưỡng mặc định (5.0).
     */
    public Optional<CanhBaoHocVu> kiemTraCanhBaoHocVu(String maSV) {
        return kiemTraCanhBaoHocVu(maSV, NGUONG_CANH_BAO_MAC_DINH);
    }

    /**
     * Kiểm tra nếu sinh viên có 2 học kỳ liên tiếp GPA dưới ngưỡng, trả về Optional.
     */
    public Optional<CanhBaoHocVu> kiemTraCanhBaoHocVu(String maSV, double nguong) {
        KiemTraDuLieu.kiemTraDiem(nguong, "Ngưỡng cảnh báo");
        Map<String, Double> gpaTheoKy = tinhGpaTheoKy(maSV);
        if (gpaTheoKy.size() < 2) {
            return Optional.empty();
        }
        List<Map.Entry<String, Double>> danhSachKy = List.copyOf(gpaTheoKy.entrySet());
        for (int i = 0; i < danhSachKy.size() - 1; i++) {
            var kyTruoc = danhSachKy.get(i);
            var kySau = danhSachKy.get(i + 1);
            if (kyTruoc.getValue() < nguong && kySau.getValue() < nguong) {
                return Optional.of(new CanhBaoHocVu(
                        maSV.strip(),
                        kyTruoc.getKey(),
                        kyTruoc.getValue(),
                        kySau.getKey(),
                        kySau.getValue(),
                        nguong));
            }
        }
        return Optional.empty();
    }

    /**
     * Thống kê số lượng sinh viên theo từng bậc xếp loại HocLuc bằng groupingBy + counting.
     */
    public Map<HocLuc, Long> thongKeXepLoai() {
        Map<HocLuc, Long> dem = kho.layTatCaSinhVien().stream()
                .map(this::taoKetQua)
                .collect(Collectors.groupingBy(KetQuaSinhVien::hocLuc, Collectors.counting()));
        Map<HocLuc, Long> ketQua = new EnumMap<>(HocLuc.class);
        for (HocLuc hl : HocLuc.values()) {
            ketQua.put(hl, dem.getOrDefault(hl, 0L));
        }
        return ketQua;
    }
}
