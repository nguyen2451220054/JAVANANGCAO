package vn.dau.cntt.diem.luutru;

import vn.dau.cntt.diem.model.CanhBaoHocVu;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocLuc;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.KiemTraDuLieu;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Dịch vụ lưu trữ bền vững dữ liệu khoa xuống tệp và xuất bảng điểm CSV chuẩn UTF-8.
 */
public class LuuTruTepService {

    private static final String TEP_SINH_VIEN = "sinhvien.csv";
    private static final String TEP_HOC_PHAN = "hocphan.csv";
    private static final String TEP_DIEM = "diem.csv";

    private final Path thuMucDuLieu;
    private final Object khoaGhiTep = new Object();

    public LuuTruTepService(Path thuMucDuLieu) {
        if (thuMucDuLieu == null) {
            throw new DuLieuKhongHopLeException("Thư mục dữ liệu không được null");
        }
        this.thuMucDuLieu = thuMucDuLieu.toAbsolutePath().normalize();
    }

    public Path getThuMucDuLieu() {
        return thuMucDuLieu;
    }

    /**
     * Lưu toàn bộ sinh viên, học phần và điểm xuống 3 tệp CSV trong thư mục dữ liệu.
     */
    public void luuDuLieu(KhoDuLieuDiem kho) throws IOException {
        if (kho == null) {
            throw new DuLieuKhongHopLeException("Kho dữ liệu không được null");
        }
        synchronized (khoaGhiTep) {
            Files.createDirectories(thuMucDuLieu);

            List<String> dongSV = new ArrayList<>();
            dongSV.add("maSV,hoTen,maLop");
            kho.layTatCaSinhVien().stream()
                    .sorted(Comparator.comparing(SinhVien::maSV))
                    .forEach(sv -> dongSV.add(sv.maSV() + "," + sv.hoTen() + "," + sv.maLop()));
            ghiTepAnToan(thuMucDuLieu.resolve(TEP_SINH_VIEN), dongSV);

            List<String> dongHP = new ArrayList<>();
            dongHP.add("maHP,tenHP,soTinChi");
            kho.layTatCaHocPhan().stream()
                    .sorted(Comparator.comparing(HocPhan::maHP))
                    .forEach(hp -> dongHP.add(hp.maHP() + "," + hp.tenHP() + "," + hp.soTinChi()));
            ghiTepAnToan(thuMucDuLieu.resolve(TEP_HOC_PHAN), dongHP);

            List<String> dongDiem = new ArrayList<>();
            dongDiem.add("maSV,maHP,hocKy,chuyenCan,giuaKy,cuoiKy");
            Map<String, List<Diem>> banSaoDiem = kho.layBanSaoTatCaDiem();
            banSaoDiem.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .flatMap(e -> e.getValue().stream())
                    .forEach(d -> dongDiem.add(String.format(
                            Locale.US,
                            "%s,%s,%s,%.4f,%.4f,%.4f",
                            d.maSV(), d.maHP(), d.hocKy(),
                            d.chuyenCan(), d.giuaKy(), d.cuoiKy())));
            ghiTepAnToan(thuMucDuLieu.resolve(TEP_DIEM), dongDiem);
        }
    }

    /**
     * Nạp dữ liệu từ tệp vào kho nếu tệp đã tồn tại. Trả về true nếu có ít nhất 1 tệp được nạp.
     */
    public boolean napDuLieu(KhoDuLieuDiem kho) throws IOException {
        if (kho == null) {
            throw new DuLieuKhongHopLeException("Kho dữ liệu không được null");
        }
        synchronized (khoaGhiTep) {
            Path tepSV = thuMucDuLieu.resolve(TEP_SINH_VIEN);
            Path tepHP = thuMucDuLieu.resolve(TEP_HOC_PHAN);
            Path tepDiem = thuMucDuLieu.resolve(TEP_DIEM);

            if (!Files.exists(tepSV) && !Files.exists(tepHP) && !Files.exists(tepDiem)) {
                return false;
            }

            kho.xoaTatCa();

            for (String[] cot : docCacDong(tepSV, 3, "maSV")) {
                kho.themSinhVien(new SinhVien(cot[0], cot[1], cot[2]));
            }
            for (String[] cot : docCacDong(tepHP, 3, "maHP")) {
                int tinChi = parseIntAnToan(cot[2], tepHP.getFileName().toString());
                kho.themHocPhan(new HocPhan(cot[0], cot[1], tinChi));
            }
            for (String[] cot : docCacDong(tepDiem, 6, "maSV")) {
                String tenTep = tepDiem.getFileName().toString();
                double cc = parseDoubleAnToan(cot[3], tenTep);
                double gk = parseDoubleAnToan(cot[4], tenTep);
                double ck = parseDoubleAnToan(cot[5], tenTep);
                kho.nhapDiem(new Diem(cot[0], cot[1], cot[2], cc, gk, ck));
            }
            return true;
        }
    }

    /**
     * Xuất bảng điểm tổng hợp toàn khoa ra tệp CSV chuẩn UTF-8.
     */
    public Path xuatBangDiemCsv(KhoDuLieuDiem kho, NghiepVuDiem nghiepVu, Path tepCsvDich) throws IOException {
        if (kho == null || nghiepVu == null || tepCsvDich == null) {
            throw new DuLieuKhongHopLeException("Tham số xuất CSV không được null");
        }
        List<SinhVien> danhSach = kho.layTatCaSinhVien().stream()
                .sorted(Comparator.comparing(SinhVien::maLop).thenComparing(SinhVien::maSV))
                .toList();
        return xuatBangDiemCsvChoDanhSach(danhSach, nghiepVu, tepCsvDich);
    }

    /**
     * Xuất bảng điểm CSV cho riêng một lớp học.
     */
    public Path xuatBangDiemCsvTheoLop(
            KhoDuLieuDiem kho, NghiepVuDiem nghiepVu, String maLop, Path tepCsvDich) throws IOException {
        if (kho == null || nghiepVu == null || tepCsvDich == null) {
            throw new DuLieuKhongHopLeException("Tham số xuất CSV không được null");
        }
        String lopSach = KiemTraDuLieu.chuanHoaChuoi(maLop, "Mã lớp");
        List<SinhVien> danhSach = kho.layTatCaSinhVien().stream()
                .filter(sv -> sv.maLop().equals(lopSach))
                .sorted(Comparator.comparing(SinhVien::maSV))
                .toList();
        if (danhSach.isEmpty()) {
            throw new KhongTimThayException("Không tìm thấy sinh viên nào thuộc lớp: " + lopSach);
        }
        return xuatBangDiemCsvChoDanhSach(danhSach, nghiepVu, tepCsvDich);
    }

    private Path xuatBangDiemCsvChoDanhSach(
            List<SinhVien> danhSach, NghiepVuDiem nghiepVu, Path tepCsvDich) throws IOException {
        Path tepDich = tepCsvDich.toAbsolutePath().normalize();
        synchronized (khoaGhiTep) {
            List<String> dongCsv = new ArrayList<>();
            dongCsv.add("MaSV,HoTen,MaLop,GPA,XepLoai,CanhBaoHocVu");

            for (SinhVien sv : danhSach) {
                double gpa = nghiepVu.tinhGpaTichLuy(sv.maSV());
                HocLuc hocLuc = HocLuc.tu(gpa);
                String canhBao = nghiepVu.kiemTraCanhBaoHocVu(sv.maSV())
                        .map(CanhBaoHocVu::taoThongDiep)
                        .orElse("Khong");
                String dong = String.format(
                        Locale.US,
                        "%s,%s,%s,%.2f,%s,%s",
                        escapeCsv(sv.maSV()),
                        escapeCsv(sv.hoTen()),
                        escapeCsv(sv.maLop()),
                        gpa,
                        escapeCsv(hocLuc.getTenHienThi()),
                        escapeCsv(canhBao));
                dongCsv.add(dong);
            }

            ghiTepAnToan(tepDich, dongCsv);
            return tepDich;
        }
    }

    private void ghiTepAnToan(Path tepDich, List<String> cacDong) throws IOException {
        Path thuMucCha = tepDich.getParent();
        if (thuMucCha != null) {
            Files.createDirectories(thuMucCha);
        }
        Path tepTam = tepDich.resolveSibling(tepDich.getFileName() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tepTam, StandardCharsets.UTF_8)) {
            for (String dong : cacDong) {
                writer.write(dong);
                writer.newLine();
            }
        }
        Files.move(tepTam, tepDich, StandardCopyOption.REPLACE_EXISTING);
    }

    private List<String[]> docCacDong(Path tep, int soCotMongDoi, String cotDauTieuDe) throws IOException {
        List<String[]> ketQua = new ArrayList<>();
        if (!Files.exists(tep)) {
            return ketQua;
        }
        try (BufferedReader reader = Files.newBufferedReader(tep, StandardCharsets.UTF_8)) {
            String dong;
            int soDong = 0;
            while ((dong = reader.readLine()) != null) {
                soDong++;
                String sach = dong.strip();
                if (sach.isEmpty()) {
                    continue;
                }
                String[] cot = tachDongCsv(sach);
                if (soDong == 1 && cot.length > 0 && cot[0].strip().equalsIgnoreCase(cotDauTieuDe)) {
                    // Chỉ bỏ qua dòng đầu tiên nếu đúng là dòng tiêu đề
                    continue;
                }
                if (cot.length != soCotMongDoi) {
                    throw new DuLieuKhongHopLeException(
                            "Sai số cột tại " + tep.getFileName() + " dòng " + soDong
                                    + " (cần " + soCotMongDoi + ", có " + cot.length + ")");
                }
                ketQua.add(cot);
            }
        }
        return ketQua;
    }

    private String[] tachDongCsv(String dong) {
        List<String> cot = new ArrayList<>();
        StringBuilder boDem = new StringBuilder();
        boolean trongNgoacKep = false;
        for (int i = 0; i < dong.length(); i++) {
            char c = dong.charAt(i);
            if (c == '"') {
                if (trongNgoacKep && i + 1 < dong.length() && dong.charAt(i + 1) == '"') {
                    boDem.append('"');
                    i++;
                } else {
                    trongNgoacKep = !trongNgoacKep;
                }
            } else if (c == ',' && !trongNgoacKep) {
                cot.add(boDem.toString());
                boDem.setLength(0);
            } else {
                boDem.append(c);
            }
        }
        if (trongNgoacKep) {
            throw new DuLieuKhongHopLeException("Dòng CSV thiếu dấu ngoặc kép đóng (\"): " + dong);
        }
        cot.add(boDem.toString());
        return cot.toArray(String[]::new);
    }

    private int parseIntAnToan(String chuoi, String tenTep) {
        try {
            return Integer.parseInt(chuoi.strip());
        } catch (NumberFormatException e) {
            throw new DuLieuKhongHopLeException("Số nguyên không hợp lệ trong " + tenTep + ": " + chuoi, e);
        }
    }

    private double parseDoubleAnToan(String chuoi, String tenTep) {
        try {
            return Double.parseDouble(chuoi.strip());
        } catch (NumberFormatException e) {
            throw new DuLieuKhongHopLeException("Số thực không hợp lệ trong " + tenTep + ": " + chuoi, e);
        }
    }

    private String escapeCsv(String giaTri) {
        if (giaTri == null) {
            return "";
        }
        if (giaTri.indexOf(',') >= 0 || giaTri.indexOf('"') >= 0
                || giaTri.indexOf('\n') >= 0 || giaTri.indexOf('\r') >= 0) {
            return "\"" + giaTri.replace("\"", "\"\"") + "\"";
        }
        return giaTri;
    }
}
