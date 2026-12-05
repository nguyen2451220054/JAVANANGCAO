package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Kiểm thử CN05: Lưu trữ bền vững (đọc/ghi tệp) và xuất bảng điểm CSV.
 */
public final class CN05Test {

    private static Path taoThuMucTam(String ten) throws IOException {
        return Files.createTempDirectory(ten);
    }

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
        System.out.println("--- Chạy CN05Test ---");

        TestHelper.chayTest("Luu du lieu ra tep roi nap lai vao kho moi khop 100% (bao gom tieng Viet UTF-8)", () -> {
            Path tam = null;
            try {
                tam = taoThuMucTam("cn05-roundtrip-");
                KhoDuLieuDiem khoGoc = new KhoDuLieuDiem();
                khoGoc.themSinhVien(new SinhVien("SV01", "Nguyễn Văn An", "K21A"));
                khoGoc.themSinhVien(new SinhVien("SV02", "Trần Thị Bình", "K21B"));
                khoGoc.themHocPhan(new HocPhan("IT101", "Lập trình Java", 3));
                khoGoc.nhapDiem(new Diem("SV01", "IT101", "2025-1", 8.0, 8.5, 9.0));

                LuuTruTepService luuTru = new LuuTruTepService(tam);
                luuTru.luuDuLieu(khoGoc);

                KhoDuLieuDiem khoMoi = new KhoDuLieuDiem();
                boolean daNap = luuTru.napDuLieu(khoMoi);

                TestHelper.assertTrue(daNap, "napDuLieu phải trả về true khi có tệp dữ liệu");
                TestHelper.assertEquals(2, khoMoi.layTatCaSinhVien().size(), "Phải nạp đủ 2 sinh viên");
                TestHelper.assertEquals(1, khoMoi.layTatCaHocPhan().size(), "Phải nạp đủ 1 học phần");
                TestHelper.assertEquals("Nguyễn Văn An", khoMoi.laySinhVienBatBuoc("SV01").hoTen(),
                        "Tên tiếng Việt UTF-8 phải giữ nguyên");
                TestHelper.assertEquals(1, khoMoi.layDiemCuaSinhVien("SV01").size(), "SV01 phải có 1 bản ghi điểm");
                TestHelper.assertEqualsDouble(8.75, khoMoi.layDiemCuaSinhVien("SV01").get(0).tinhDiemTongKet(), 1e-9,
                        "Điểm tổng kết đọc lại phải khớp");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Xuat bang diem CSV dung dinh dang, du cot GPA, XepLoai, CanhBao", () -> {
            Path tam = null;
            try {
                tam = taoThuMucTam("cn05-csv-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "Nguyễn Văn An", "K21A"));
                kho.themSinhVien(new SinhVien("SV02", "Lê Văn Cường", "K21A"));
                kho.themHocPhan(new HocPhan("IT101", "Java", 3));

                kho.nhapDiem(new Diem("SV01", "IT101", "2024-1", 9.0, 9.0, 9.0));
                kho.nhapDiem(new Diem("SV02", "IT101", "2024-1", 4.0, 4.0, 4.0));
                kho.nhapDiem(new Diem("SV02", "IT101", "2024-2", 4.5, 4.5, 4.5));

                NghiepVuDiem nv = new NghiepVuDiem(kho);
                LuuTruTepService luuTru = new LuuTruTepService(tam);
                Path tepCsv = tam.resolve("xuat/bang-diem.csv");
                luuTru.xuatBangDiemCsv(kho, nv, tepCsv);

                TestHelper.assertTrue(Files.exists(tepCsv), "Tệp CSV phải được tạo");
                List<String> lines = Files.readAllLines(tepCsv, StandardCharsets.UTF_8);
                TestHelper.assertEquals(3, lines.size(), "CSV phải có 1 dòng tiêu đề + 2 dòng SV");
                TestHelper.assertEquals("MaSV,HoTen,MaLop,GPA,XepLoai,CanhBaoHocVu", lines.get(0),
                        "Tiêu đề CSV phải đúng");
                TestHelper.assertTrue(lines.get(1).contains("SV01") && lines.get(1).contains("9.00")
                        && lines.get(1).contains("Giỏi"), "Dòng SV01 phải có GPA 9.00 và xếp loại Giỏi");
                TestHelper.assertTrue(lines.get(2).contains("SV02") && lines.get(2).contains("CẢNH BÁO HỌC VỤ"),
                        "Dòng SV02 phải có thông tin cảnh báo học vụ");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test CSV: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Nap du lieu khi tep chua ton tai va khi tep bi hong dinh dang", () -> {
            Path tam = null;
            try {
                tam = taoThuMucTam("cn05-edge-");
                LuuTruTepService luuTru = new LuuTruTepService(tam);
                KhoDuLieuDiem kho = new KhoDuLieuDiem();

                TestHelper.assertFalse(luuTru.napDuLieu(kho), "Thư mục trống chưa có tệp phải trả về false");

                // Tạo tệp sinhvien.csv bị sai số cột
                Files.writeString(tam.resolve("sinhvien.csv"),
                        "maSV,hoTen,maLop\nSV01,ThieuCot\n",
                        StandardCharsets.UTF_8);
                TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                        () -> {
                            try {
                                luuTru.napDuLieu(kho);
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        },
                        "Dòng CSV thiếu cột phải ném DuLieuKhongHopLeException");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test biên: " + e.getMessage(), e);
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
        TestHelper.ketThucNhom("CN05Test");
    }
}
