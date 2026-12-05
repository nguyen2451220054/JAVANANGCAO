package vn.dau.cntt.diem.mang;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.model.CanhBaoHocVu;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocLuc;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KetQuaSinhVien;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.KiemTraDuLieu;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Bộ phân tích và điều phối các lệnh TCP (NHAP, XEM, TOP, CSV, HELP, THOAT) bằng switch expression.
 */
public class BoXuLyLenh {

    /**
     * Kết quả trả về sau khi xử lý một dòng lệnh từ client.
     */
    public record KetQuaLenh(List<String> cacDong, boolean dongKetNoi) {
        public KetQuaLenh {
            cacDong = cacDong == null ? List.of() : List.copyOf(cacDong);
        }
    }

    private final KhoDuLieuDiem kho;
    private final NghiepVuDiem nghiepVu;
    private final LuuTruTepService luuTru;

    public BoXuLyLenh(KhoDuLieuDiem kho, NghiepVuDiem nghiepVu, LuuTruTepService luuTru) {
        if (kho == null || nghiepVu == null || luuTru == null) {
            throw new DuLieuKhongHopLeException("Tham số khởi tạo BoXuLyLenh không được null");
        }
        this.kho = kho;
        this.nghiepVu = nghiepVu;
        this.luuTru = luuTru;
    }

    /**
     * Xử lý một dòng lệnh từ giảng viên và trả về danh sách dòng phản hồi.
     */
    public KetQuaLenh xuLy(String dongLenh) {
        if (dongLenh == null || dongLenh.isBlank()) {
            return loi("Lệnh rỗng. Gõ HELP để xem hướng dẫn.");
        }
        try {
            String[] tokens = tachToken(dongLenh);
            if (tokens.length == 0) {
                return loi("Lệnh rỗng. Gõ HELP để xem hướng dẫn.");
            }
            String tuKhoa = tokens[0].toUpperCase(Locale.ROOT);
            return switch (tuKhoa) {
                case "NHAP" -> xuLyNhap(tokens);
                case "THEM" -> xuLyThem(tokens);
                case "XEM" -> xuLyXem(tokens);
                case "TOP" -> xuLyTop(tokens);
                case "THONGKE", "STATS" -> xuLyThongKe(tokens);
                case "CSV" -> xuLyCsv(tokens);
                case "HELP" -> new KetQuaLenh(taoHuongDan(), false);
                case "THOAT", "QUIT", "EXIT" -> new KetQuaLenh(List.of("OK|Đã đóng phiên làm việc. Tạm biệt!"), true);
                default -> loi("Lệnh không hợp lệ: " + tuKhoa + ". Gõ HELP để xem hướng dẫn.");
            };
        } catch (DuLieuKhongHopLeException | KhongTimThayException e) {
            return loi(e.getMessage());
        } catch (IOException e) {
            return loi("Lỗi đọc/ghi tệp: " + e.getMessage());
        }
    }

    private KetQuaLenh xuLyThem(String[] tokens) {
        if (tokens.length < 2) {
            return loi("Cú pháp: THEM SV <maSV> \"<hoTen>\" <maLop> | THEM HP <maHP> \"<tenHP>\" <soTinChi>");
        }
        String loai = tokens[1].toUpperCase(Locale.ROOT);
        return switch (loai) {
            case "SV" -> {
                if (tokens.length != 5) {
                    yield loi("Cú pháp: THEM SV <maSV> \"<hoTen>\" <maLop>");
                }
                SinhVien sv = new SinhVien(tokens[2], tokens[3], tokens[4]);
                kho.themSinhVien(sv);
                yield new KetQuaLenh(List.of(
                        "OK|Đã thêm/cập nhật sinh viên: " + sv.maSV() + " - " + sv.hoTen() + " (Lớp " + sv.maLop() + ")"),
                        false);
            }
            case "HP" -> {
                if (tokens.length != 5) {
                    yield loi("Cú pháp: THEM HP <maHP> \"<tenHP>\" <soTinChi>");
                }
                int soTinChi = parseInt(tokens[4], "số tín chỉ");
                HocPhan hp = new HocPhan(tokens[2], tokens[3], soTinChi);
                kho.themHocPhan(hp);
                yield new KetQuaLenh(List.of(
                        "OK|Đã thêm/cập nhật học phần: " + hp.maHP() + " - " + hp.tenHP() + " (" + hp.soTinChi() + " TC)"),
                        false);
            }
            default -> loi("Loại đối tượng THEM không hợp lệ (chỉ hỗ trợ SV hoặc HP).");
        };
    }

    private KetQuaLenh xuLyThongKe(String[] tokens) {
        if (tokens.length != 1) {
            return loi("Cú pháp đúng: THONGKE");
        }
        Map<HocLuc, Long> thongKe = nghiepVu.thongKeXepLoai();
        int tong = kho.layTatCaSinhVien().size();
        List<String> dong = new ArrayList<>();
        dong.add("OK|Thống kê xếp loại toàn khoa (Tổng số SV: " + tong + "):");
        for (var entry : thongKe.entrySet()) {
            dong.add("  - " + entry.getKey().moTaChiTiet() + ": " + entry.getValue() + " sinh viên");
        }
        return new KetQuaLenh(dong, false);
    }

    private KetQuaLenh xuLyNhap(String[] tokens) {
        if (tokens.length != 7) {
            return loi("Cú pháp đúng: NHAP <maSV> <maHP> <hocKy> <diemCC> <diemGK> <diemCK>");
        }
        String maSV = tokens[1];
        String maHP = tokens[2];
        String hocKy = tokens[3];
        double cc = parseDiem(tokens[4], "điểm chuyên cần");
        double gk = parseDiem(tokens[5], "điểm giữa kỳ");
        double ck = parseDiem(tokens[6], "điểm cuối kỳ");

        Diem diem = new Diem(maSV, maHP, hocKy, cc, gk, ck);
        kho.nhapDiem(diem);

        double gpa = nghiepVu.tinhGpaTichLuy(diem.maSV());
        HocLuc hocLuc = HocLuc.tu(gpa);
        List<String> phanHoi = new ArrayList<>();
        phanHoi.add(String.format(
                Locale.US,
                "OK|Đã lưu điểm %s (%s - %s): ĐTK=%.2f | GPA tích lũy=%.2f (%s)",
                diem.maSV(), diem.maHP(), diem.hocKy(),
                diem.tinhDiemTongKet(), gpa, hocLuc.getTenHienThi()));

        Optional<CanhBaoHocVu> canhBao = nghiepVu.kiemTraCanhBaoHocVu(diem.maSV());
        canhBao.ifPresent(cb -> phanHoi.add(cb.taoThongDiep()));
        return new KetQuaLenh(phanHoi, false);
    }

    private KetQuaLenh xuLyXem(String[] tokens) {
        if (tokens.length < 2) {
            return loi("Cú pháp: XEM SV <maSV> | XEM LOP <maLop> | XEM ALL");
        }
        String phamVi = tokens[1].toUpperCase(Locale.ROOT);
        if (tokens.length == 2) {
            if ("ALL".equals(phamVi)) {
                return xemTatCaSinhVien();
            }
            // Hỗ trợ gõ nhanh: XEM SV01
            return xemMotSinhVien(tokens[1]);
        }
        if (tokens.length == 3) {
            return switch (phamVi) {
                case "SV" -> xemMotSinhVien(tokens[2]);
                case "LOP" -> xemTheoLop(tokens[2]);
                default -> loi("Phạm vi XEM không hợp lệ. Dùng: XEM SV <maSV> | XEM LOP <maLop> | XEM ALL");
            };
        }
        return loi("Thừa tham số cho lệnh XEM.");
    }

    private KetQuaLenh xemMotSinhVien(String maSV) {
        SinhVien sv = kho.laySinhVienBatBuoc(maSV);
        List<Diem> dsDiem = kho.layDiemCuaSinhVien(sv.maSV());
        double gpa = nghiepVu.tinhGpaTichLuy(sv.maSV());
        HocLuc hocLuc = HocLuc.tu(gpa);
        String canhBao = nghiepVu.kiemTraCanhBaoHocVu(sv.maSV())
                .map(CanhBaoHocVu::taoThongDiep)
                .orElse("Không có");

        List<String> dong = new ArrayList<>();
        dong.add(String.format(
                Locale.US,
                "OK|Sinh viên %s - %s (Lớp %s) | GPA: %.2f | Xếp loại: %s",
                sv.maSV(), sv.hoTen(), sv.maLop(), gpa, hocLuc.moTaChiTiet()));
        dong.add("Cảnh báo học vụ: " + canhBao);
        if (dsDiem.isEmpty()) {
            dong.add("  (Chưa có điểm học phần nào)");
        } else {
            for (Diem d : dsDiem) {
                dong.add(String.format(
                        Locale.US,
                        "  - %s [%s]: CC=%.2f, GK=%.2f, CK=%.2f -> Tổng kết=%.2f",
                        d.maHP(), d.hocKy(), d.chuyenCan(), d.giuaKy(), d.cuoiKy(), d.tinhDiemTongKet()));
            }
        }
        return new KetQuaLenh(dong, false);
    }

    private KetQuaLenh xemTheoLop(String maLop) {
        String lopSach = KiemTraDuLieu.chuanHoaChuoi(maLop, "Mã lớp");
        List<SinhVien> ds = kho.layTatCaSinhVien().stream()
                .filter(sv -> sv.maLop().equals(lopSach))
                .sorted(Comparator.comparing(SinhVien::maSV))
                .toList();
        if (ds.isEmpty()) {
            throw new KhongTimThayException("Không tìm thấy sinh viên nào thuộc lớp: " + lopSach);
        }
        double tbLop = nghiepVu.tinhTrungBinhTheoLop().getOrDefault(lopSach, 0.0);
        List<String> dong = new ArrayList<>();
        dong.add(String.format(Locale.US, "OK|Danh sách lớp %s (GPA TB lớp: %.2f)", lopSach, tbLop));
        for (SinhVien sv : ds) {
            KetQuaSinhVien kq = nghiepVu.taoKetQua(sv);
            dong.add(String.format(
                    Locale.US,
                    "  - %s | %s | GPA: %.2f | %s",
                    sv.maSV(), sv.hoTen(), kq.gpa(), kq.hocLuc().getTenHienThi()));
        }
        return new KetQuaLenh(dong, false);
    }

    private KetQuaLenh xemTatCaSinhVien() {
        List<SinhVien> ds = kho.layTatCaSinhVien().stream()
                .sorted(Comparator.comparing(SinhVien::maLop).thenComparing(SinhVien::maSV))
                .toList();
        List<String> dong = new ArrayList<>();
        dong.add("OK|Tổng số sinh viên trong khoa: " + ds.size());
        for (SinhVien sv : ds) {
            KetQuaSinhVien kq = nghiepVu.taoKetQua(sv);
            dong.add(String.format(
                    Locale.US,
                    "  - [%s] %s | %s | GPA: %.2f | %s",
                    sv.maLop(), sv.maSV(), sv.hoTen(), kq.gpa(), kq.hocLuc().getTenHienThi()));
        }
        return new KetQuaLenh(dong, false);
    }

    private KetQuaLenh xuLyTop(String[] tokens) {
        if (tokens.length > 2) {
            return loi("Cú pháp đúng: TOP | TOP ALL | TOP <maLop>");
        }
        Map<String, Double> tbTheoLop = nghiepVu.tinhTrungBinhTheoLop();
        List<String> dong = new ArrayList<>();

        if (tokens.length == 2 && !"ALL".equalsIgnoreCase(tokens[1])) {
            String maLop = KiemTraDuLieu.chuanHoaChuoi(tokens[1], "Mã lớp");
            List<KetQuaSinhVien> topLop = nghiepVu.layTop3TheoLop(maLop);
            double tb = tbTheoLop.getOrDefault(maLop, 0.0);
            dong.add(String.format(Locale.US, "OK|Top 3 lớp %s (GPA TB lớp: %.2f)", maLop, tb));
            themDongTop(dong, topLop);
            return new KetQuaLenh(dong, false);
        }

        Map<String, List<KetQuaSinhVien>> topMoiLop = nghiepVu.layTop3MoiLop();
        if (topMoiLop.isEmpty()) {
            return new KetQuaLenh(List.of("OK|Chưa có dữ liệu sinh viên trong khoa."), false);
        }
        dong.add("OK|Top 3 sinh viên có GPA cao nhất mỗi lớp:");
        for (var entry : topMoiLop.entrySet()) {
            String maLop = entry.getKey();
            double tb = tbTheoLop.getOrDefault(maLop, 0.0);
            dong.add(String.format(Locale.US, "Lớp %s (GPA TB lớp: %.2f):", maLop, tb));
            themDongTop(dong, entry.getValue());
        }
        return new KetQuaLenh(dong, false);
    }

    private void themDongTop(List<String> dong, List<KetQuaSinhVien> danhSach) {
        for (int i = 0; i < danhSach.size(); i++) {
            KetQuaSinhVien kq = danhSach.get(i);
            dong.add(String.format(
                    Locale.US,
                    "  #%d %s - %s | GPA: %.2f | %s",
                    i + 1, kq.sinhVien().maSV(), kq.sinhVien().hoTen(),
                    kq.gpa(), kq.hocLuc().getTenHienThi()));
        }
    }

    private KetQuaLenh xuLyCsv(String[] tokens) throws IOException {
        Path thuMucGoc = luuTru.getThuMucDuLieu();
        if (tokens.length >= 2 && "LOP".equalsIgnoreCase(tokens[1])) {
            if (tokens.length < 3 || tokens.length > 4) {
                return loi("Cú pháp đúng: CSV LOP <maLop> [tenTep.csv]");
            }
            String maLop = KiemTraDuLieu.chuanHoaChuoi(tokens[2], "Mã lớp");
            String tenTep = tokens.length == 4 ? tokens[3] : ("bang-diem-" + maLop + ".csv");
            Path tepDich = kiemTraDuongDanCsv(thuMucGoc, tenTep);
            Path daXuat = luuTru.xuatBangDiemCsvTheoLop(kho, nghiepVu, maLop, tepDich);
            return new KetQuaLenh(List.of("OK|Đã xuất bảng điểm CSV lớp " + maLop + " tới: " + daXuat), false);
        }

        if (tokens.length > 2) {
            return loi("Cú pháp đúng: CSV [tenTep.csv] | CSV LOP <maLop> [tenTep.csv]");
        }
        String tenTep = tokens.length == 1 ? "bang-diem.csv" : tokens[1];
        Path tepDich = kiemTraDuongDanCsv(thuMucGoc, tenTep);
        Path daXuat = luuTru.xuatBangDiemCsv(kho, nghiepVu, tepDich);
        return new KetQuaLenh(List.of("OK|Đã xuất bảng điểm CSV tới: " + daXuat), false);
    }

    private Path kiemTraDuongDanCsv(Path thuMucGoc, String tenTep) {
        Path tepDich = thuMucGoc.resolve(tenTep).normalize();
        if (!tepDich.startsWith(thuMucGoc)) {
            throw new DuLieuKhongHopLeException(
                    "Đường dẫn tệp CSV không hợp lệ (không được thoát ra ngoài thư mục data).");
        }
        return tepDich;
    }

    private int parseInt(String giaTri, String tenTruong) {
        try {
            return Integer.parseInt(giaTri);
        } catch (NumberFormatException e) {
            throw new DuLieuKhongHopLeException("Giá trị " + tenTruong + " phải là số nguyên, nhận được: " + giaTri, e);
        }
    }

    private String[] tachToken(String dongLenh) {
        List<String> ketQua = new ArrayList<>();
        StringBuilder boDem = new StringBuilder();
        boolean trongNgoacKep = false;
        String sach = dongLenh.strip();
        for (int i = 0; i < sach.length(); i++) {
            char c = sach.charAt(i);
            if (c == '"') {
                trongNgoacKep = !trongNgoacKep;
            } else if (Character.isWhitespace(c) && !trongNgoacKep) {
                if (!boDem.isEmpty()) {
                    ketQua.add(boDem.toString());
                    boDem.setLength(0);
                }
            } else {
                boDem.append(c);
            }
        }
        if (trongNgoacKep) {
            throw new DuLieuKhongHopLeException("Thiếu dấu ngoặc kép đóng (\").");
        }
        if (!boDem.isEmpty()) {
            ketQua.add(boDem.toString());
        }
        return ketQua.toArray(String[]::new);
    }

    private double parseDiem(String giaTri, String tenTruong) {
        try {
            return Double.parseDouble(giaTri);
        } catch (NumberFormatException e) {
            throw new DuLieuKhongHopLeException("Giá trị " + tenTruong + " phải là số thực, nhận được: " + giaTri, e);
        }
    }

    private List<String> taoHuongDan() {
        return List.of(
                "OK|Danh sách lệnh hỗ trợ:",
                "  1. NHAP <maSV> <maHP> <hocKy> <diemCC> <diemGK> <diemCK>",
                "  2. THEM SV <maSV> \"<hoTen>\" <maLop>  |  THEM HP <maHP> \"<tenHP>\" <soTinChi>",
                "  3. XEM SV <maSV>  |  XEM LOP <maLop>  |  XEM ALL",
                "  4. TOP [ALL|<maLop>]  |  THONGKE (STATS)",
                "  5. CSV [tenTep.csv]  |  CSV LOP <maLop> [tenTep.csv]",
                "  6. HELP  |  THOAT");
    }

    private KetQuaLenh loi(String thongDiep) {
        return new KetQuaLenh(List.of("ERR|" + thongDiep), false);
    }
}
