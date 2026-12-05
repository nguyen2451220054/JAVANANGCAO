package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.mang.BoXuLyLenh;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Kiểm thử CN07: Bộ xử lý giao thức lệnh TCP (NHAP, XEM, TOP, CSV, HELP, THOAT).
 */
public final class CN07Test {

    private static void xoaThuMuc(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            List<Path> paths = stream.sorted((a, b) -> b.compareTo(a)).toList();
            for (Path p : paths) {
                Files.deleteIfExists(p);
            }
        }
    }

    private static BoXuLyLenh taoBoXuLyMau(Path thuMuc) {
        KhoDuLieuDiem kho = new KhoDuLieuDiem();
        kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", "K21A"));
        kho.themSinhVien(new SinhVien("SV02", "Tran Thi Binh", "K21A"));
        kho.themSinhVien(new SinhVien("SV03", "Le Van Cuong", "K21B"));
        kho.themHocPhan(new HocPhan("IT101", "Java Nang Cao", 3));

        NghiepVuDiem nv = new NghiepVuDiem(kho);
        LuuTruTepService luuTru = new LuuTruTepService(thuMuc);
        return new BoXuLyLenh(kho, nv, luuTru);
    }

    public static void chayTatCa() {
        System.out.println("--- Chạy CN07Test ---");

        TestHelper.chayTest("Lenh NHAP va XEM SV hoat dong dung, hien thi canh bao khi 2 ky duoi nguong", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn07-nhap-xem-");
                BoXuLyLenh boXuLy = taoBoXuLyMau(tam);

                BoXuLyLenh.KetQuaLenh kq1 = boXuLy.xuLy("nhap SV01 IT101 2024-1 4.0 4.0 4.0");
                TestHelper.assertFalse(kq1.dongKetNoi(), "NHAP không được đóng kết nối");
                TestHelper.assertTrue(kq1.cacDong().get(0).startsWith("OK|"), "NHAP kỳ 1 phải trả OK|");

                BoXuLyLenh.KetQuaLenh kq2 = boXuLy.xuLy("NHAP SV01 IT101 2024-2 4.5 4.5 4.5");
                TestHelper.assertTrue(kq2.cacDong().get(0).startsWith("OK|"), "NHAP kỳ 2 phải trả OK|");

                BoXuLyLenh.KetQuaLenh kqXem = boXuLy.xuLy("XEM SV SV01");
                String noiDung = String.join("\n", kqXem.cacDong());
                TestHelper.assertTrue(noiDung.contains("SV01"), "XEM phải chứa mã SV01");
                TestHelper.assertTrue(noiDung.contains("IT101"), "XEM phải chứa học phần IT101");
                TestHelper.assertTrue(noiDung.contains("CẢNH BÁO HỌC VỤ"),
                        "XEM phải hiển thị cảnh báo học vụ khi 2 kỳ liên tiếp < 5.0");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test CN07: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Lenh TOP, XEM LOP, CSV, HELP va THOAT hoat dong chinh xac", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn07-top-csv-");
                BoXuLyLenh boXuLy = taoBoXuLyMau(tam);
                boXuLy.xuLy("NHAP SV01 IT101 2025-1 9.0 9.0 9.0");
                boXuLy.xuLy("NHAP SV02 IT101 2025-1 7.0 7.0 7.0");
                boXuLy.xuLy("NHAP SV03 IT101 2025-1 8.0 8.0 8.0");

                String topAll = String.join("\n", boXuLy.xuLy("TOP").cacDong());
                TestHelper.assertTrue(topAll.contains("K21A") && topAll.contains("K21B"),
                        "TOP phải hiển thị cả K21A và K21B");
                TestHelper.assertTrue(topAll.contains("8.00"), "TOP phải có điểm TB của lớp");

                String topA = String.join("\n", boXuLy.xuLy("TOP K21A").cacDong());
                TestHelper.assertTrue(topA.contains("SV01") && topA.contains("SV02"),
                        "TOP K21A phải có SV01 và SV02");

                String xemLop = String.join("\n", boXuLy.xuLy("XEM LOP K21A").cacDong());
                TestHelper.assertTrue(xemLop.contains("K21A") && xemLop.contains("SV01"),
                        "XEM LOP K21A phải liệt kê sinh viên lớp K21A");

                BoXuLyLenh.KetQuaLenh kqCsv = boXuLy.xuLy("CSV bang-diem-test.csv");
                TestHelper.assertTrue(kqCsv.cacDong().get(0).startsWith("OK|"), "CSV phải trả OK|");
                TestHelper.assertTrue(Files.exists(tam.resolve("bang-diem-test.csv")),
                        "Tệp CSV xuất ra phải tồn tại");

                BoXuLyLenh.KetQuaLenh kqHelp = boXuLy.xuLy("HELP");
                TestHelper.assertTrue(String.join("\n", kqHelp.cacDong()).contains("NHAP"), "HELP liệt kê lệnh NHAP");

                BoXuLyLenh.KetQuaLenh kqThoat = boXuLy.xuLy("THOAT");
                TestHelper.assertTrue(kqThoat.dongKetNoi(), "THOAT phải đánh dấu đóng kết nối");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test TOP/CSV: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Xu ly bien: lenh rong, sai cu phap, diem chu, SV khong ton tai, CSV path traversal", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn07-edge-");
                BoXuLyLenh boXuLy = taoBoXuLyMau(tam);

                TestHelper.assertTrue(boXuLy.xuLy(null).cacDong().get(0).startsWith("ERR|"), "null -> ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("   ").cacDong().get(0).startsWith("ERR|"), "rỗng -> ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("XOA SV01").cacDong().get(0).startsWith("ERR|"), "lệnh lạ -> ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("NHAP SV01 IT101").cacDong().get(0).startsWith("ERR|"),
                        "NHAP thiếu tham số -> ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("NHAP SV01 IT101 2025-1 abc 8 8").cacDong().get(0).startsWith("ERR|"),
                        "NHAP điểm không phải số -> ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("NHAP SV01 IT101 2025-1 11 8 8").cacDong().get(0).startsWith("ERR|"),
                        "NHAP điểm > 10 -> ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("XEM SV SV99").cacDong().get(0).startsWith("ERR|"),
                        "XEM SV không tồn tại -> ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("CSV ../ngoai.csv").cacDong().get(0).startsWith("ERR|"),
                        "Chặn path traversal khi xuất CSV");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test biên CN07: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });
    }

    public static void main(String[] args) {
        TestHelper.reset();
        chayTatCa();
        TestHelper.ketThucNhom("CN07Test");
    }
}
