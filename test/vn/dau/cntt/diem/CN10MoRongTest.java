package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.mang.BoXuLyLenh;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.HocLuc;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Kiểm thử các chức năng mở rộng tùy chọn: THEM SV/HP, THONGKE xếp loại và CSV theo lớp.
 */
public final class CN10MoRongTest {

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

    public static void chayTatCa() {
        System.out.println("--- Chạy CN10MoRongTest ---");

        TestHelper.chayTest("Thong ke so luong sinh vien theo tung bac HocLuc", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themHocPhan(new HocPhan("IT101", "Java", 3));
            kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
            kho.themSinhVien(new SinhVien("SV02", "Binh", "K21A"));
            kho.themSinhVien(new SinhVien("SV03", "Cuong", "K21B"));
            kho.themSinhVien(new SinhVien("SV04", "Dung", "K21B"));

            kho.nhapDiem(new Diem("SV01", "IT101", "2025-1", 9, 9, 9)); // GIOI
            kho.nhapDiem(new Diem("SV02", "IT101", "2025-1", 7, 7, 7)); // KHA
            kho.nhapDiem(new Diem("SV03", "IT101", "2025-1", 5.5, 5.5, 5.5)); // TRUNG_BINH
            // SV04 chưa có điểm -> 0.0 -> YEU

            NghiepVuDiem nv = new NghiepVuDiem(kho);
            Map<HocLuc, Long> tk = nv.thongKeXepLoai();
            TestHelper.assertEquals(1L, tk.get(HocLuc.GIOI), "Có 1 SV Giỏi");
            TestHelper.assertEquals(1L, tk.get(HocLuc.KHA), "Có 1 SV Khá");
            TestHelper.assertEquals(1L, tk.get(HocLuc.TRUNG_BINH), "Có 1 SV Trung bình");
            TestHelper.assertEquals(1L, tk.get(HocLuc.YEU), "Có 1 SV Yếu");
        });

        TestHelper.chayTest("Lenh THEM SV, THEM HP (ho tro ten trong ngoac kep) va THONGKE qua BoXuLyLenh", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn10-them-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                NghiepVuDiem nv = new NghiepVuDiem(kho);
                LuuTruTepService luuTru = new LuuTruTepService(tam);
                BoXuLyLenh boXuLy = new BoXuLyLenh(kho, nv, luuTru);

                BoXuLyLenh.KetQuaLenh kqSV = boXuLy.xuLy("THEM SV SV08 \"Nguyễn Thị Lan\" K21C");
                TestHelper.assertTrue(kqSV.cacDong().get(0).startsWith("OK|"), "THEM SV phải trả OK|");
                TestHelper.assertEquals("Nguyễn Thị Lan", kho.laySinhVienBatBuoc("SV08").hoTen(),
                        "Họ tên có dấu cách trong ngoặc kép phải lưu đúng");

                BoXuLyLenh.KetQuaLenh kqHP = boXuLy.xuLy("THEM HP IT104 \"Mạng máy tính\" 3");
                TestHelper.assertTrue(kqHP.cacDong().get(0).startsWith("OK|"), "THEM HP phải trả OK|");
                TestHelper.assertEquals(3, kho.layHocPhanBatBuoc("IT104").soTinChi(), "Số tín chỉ IT104 = 3");

                BoXuLyLenh.KetQuaLenh kqNhap = boXuLy.xuLy("NHAP SV08 IT104 2025-1 8.5 8.5 8.5");
                TestHelper.assertTrue(kqNhap.cacDong().get(0).startsWith("OK|"), "Nhập điểm cho SV & HP mới thêm phải OK|");

                String tk = String.join("\n", boXuLy.xuLy("THONGKE").cacDong());
                TestHelper.assertTrue(tk.contains("Giỏi") && tk.contains("1"), "THONGKE phải hiển thị 1 Giỏi");

                // Kiểm tra lỗi đóng ngoặc kép và sai số tín chỉ
                TestHelper.assertTrue(boXuLy.xuLy("THEM SV SV09 \"Thieu ngoac K21C").cacDong().get(0).startsWith("ERR|"),
                        "Thiếu ngoặc kép đóng phải trả ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("THEM HP IT105 \"Mon loi\" abc").cacDong().get(0).startsWith("ERR|"),
                        "Số tín chỉ không phải số phải trả ERR|");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test CN10: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Xuat CSV rieng theo tung lop va lenh CSV LOP <maLop>", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn10-csvlop-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
                kho.themSinhVien(new SinhVien("SV02", "Binh", "K21B"));
                kho.themHocPhan(new HocPhan("IT101", "Java", 3));
                kho.nhapDiem(new Diem("SV01", "IT101", "2025-1", 8, 8, 8));
                kho.nhapDiem(new Diem("SV02", "IT101", "2025-1", 7, 7, 7));

                NghiepVuDiem nv = new NghiepVuDiem(kho);
                LuuTruTepService luuTru = new LuuTruTepService(tam);

                final Path thuMucTam = tam;
                TestHelper.assertThrows(KhongTimThayException.class,
                        () -> {
                            try {
                                luuTru.xuatBangDiemCsvTheoLop(kho, nv, "K99Z", thuMucTam.resolve("k99z.csv"));
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        },
                        "Xuất CSV lớp không tồn tại phải báo KhongTimThayException");

                BoXuLyLenh boXuLy = new BoXuLyLenh(kho, nv, luuTru);
                BoXuLyLenh.KetQuaLenh kq = boXuLy.xuLy("CSV LOP K21A");
                TestHelper.assertTrue(kq.cacDong().get(0).startsWith("OK|"), "CSV LOP K21A phải trả OK|");

                Path csvLop = tam.resolve("bang-diem-K21A.csv");
                TestHelper.assertTrue(Files.exists(csvLop), "Phải tạo tệp bang-diem-K21A.csv");
                List<String> lines = Files.readAllLines(csvLop, StandardCharsets.UTF_8);
                TestHelper.assertEquals(2, lines.size(), "CSV lớp K21A chỉ có tiêu đề + 1 SV K21A");
                TestHelper.assertTrue(lines.get(1).contains("SV01") && !lines.get(1).contains("SV02"),
                        "CSV lớp K21A chỉ chứa SV01");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test CSV lớp: " + e.getMessage(), e);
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
        TestHelper.ketThucNhom("CN10MoRongTest");
    }
}
