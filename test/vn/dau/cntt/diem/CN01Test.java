package vn.dau.cntt.diem;

import vn.dau.cntt.diem.model.CanhBaoHocVu;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocLuc;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KetQuaSinhVien;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.SinhVien;

/**
 * Kiểm thử CN01: Mô hình dữ liệu, xếp loại và ngoại lệ nghiệp vụ.
 */
public final class CN01Test {

    public static void chayTatCa() {
        System.out.println("--- Chạy CN01Test ---");

        TestHelper.chayTest("Tao SinhVien hop le va chuan hoa khoang trang", () -> {
            SinhVien sv = new SinhVien(" SV01 ", " Nguyen Van An ", " K21A ");
            TestHelper.assertEquals("SV01", sv.maSV(), "maSV phải được strip");
            TestHelper.assertEquals("Nguyen Van An", sv.hoTen(), "hoTen phải được strip");
            TestHelper.assertEquals("K21A", sv.maLop(), "maLop phải được strip");
        });

        TestHelper.chayTest("SinhVien loi khi null, rong hoac chua ky tu cam", () -> {
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new SinhVien("", "An", "K21A"), "maSV rỗng phải báo lỗi");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new SinhVien("SV01", "   ", "K21A"), "hoTen toàn khoảng trắng phải báo lỗi");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new SinhVien("SV01", "An, Binh", "K21A"), "hoTen chứa dấu phẩy phải báo lỗi");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new SinhVien("SV01", "An", null), "maLop null phải báo lỗi");
        });

        TestHelper.chayTest("HocPhan hop le va kiem tra so tin chi bien", () -> {
            HocPhan hp = new HocPhan(" IT101 ", " Java Nang Cao ", 3);
            TestHelper.assertEquals("IT101", hp.maHP(), "maHP phải được strip");
            TestHelper.assertEquals("Java Nang Cao", hp.tenHP(), "tenHP phải được strip");
            TestHelper.assertEquals(3, hp.soTinChi(), "soTinChi phải bằng 3");

            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new HocPhan("IT101", "Java", 0), "soTinChi = 0 phải báo lỗi");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new HocPhan("IT101", "Java", -2), "soTinChi âm phải báo lỗi");
        });

        TestHelper.chayTest("Diem hop le va tinh diem tong ket theo trong so 10-30-60", () -> {
            Diem d = new Diem("SV01", "IT101", "2025-1", 8.0, 7.0, 9.0);
            // 0.1*8 + 0.3*7 + 0.6*9 = 0.8 + 2.1 + 5.4 = 8.3
            TestHelper.assertEqualsDouble(8.3, d.tinhDiemTongKet(), 1e-9, "Điểm tổng kết phải là 8.3");
        });

        TestHelper.chayTest("Diem kiem tra bien am, lon hon 10, NaN va Infinity", () -> {
            Diem bienDuoi = new Diem("SV01", "IT101", "2025-1", 0.0, 0.0, 0.0);
            TestHelper.assertEqualsDouble(0.0, bienDuoi.tinhDiemTongKet(), 1e-9, "Biên dưới 0.0 hợp lệ");

            Diem bienTren = new Diem("SV01", "IT101", "2025-1", 10.0, 10.0, 10.0);
            TestHelper.assertEqualsDouble(10.0, bienTren.tinhDiemTongKet(), 1e-9, "Biên trên 10.0 hợp lệ");

            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new Diem("SV01", "IT101", "2025-1", -0.01, 7.0, 8.0), "Điểm chuyên cần < 0 phải lỗi");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new Diem("SV01", "IT101", "2025-1", 8.0, 10.01, 8.0), "Điểm giữa kỳ > 10 phải lỗi");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new Diem("SV01", "IT101", "2025-1", 8.0, 7.0, Double.NaN), "Điểm NaN phải lỗi");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> new Diem("SV01", "IT101", "2025-1", Double.POSITIVE_INFINITY, 7.0, 8.0), "Điểm Infinity phải lỗi");
        });

        TestHelper.chayTest("HocLuc xep loai chinh xac tai cac moc bien va switch expression", () -> {
            TestHelper.assertEquals(HocLuc.YEU, HocLuc.tu(0.0), "0.0 -> YEU");
            TestHelper.assertEquals(HocLuc.YEU, HocLuc.tu(4.99), "4.99 -> YEU");
            TestHelper.assertEquals(HocLuc.TRUNG_BINH, HocLuc.tu(5.0), "5.0 -> TRUNG_BINH");
            TestHelper.assertEquals(HocLuc.TRUNG_BINH, HocLuc.tu(6.49), "6.49 -> TRUNG_BINH");
            TestHelper.assertEquals(HocLuc.KHA, HocLuc.tu(6.5), "6.5 -> KHA");
            TestHelper.assertEquals(HocLuc.KHA, HocLuc.tu(7.99), "7.99 -> KHA");
            TestHelper.assertEquals(HocLuc.GIOI, HocLuc.tu(8.0), "8.0 -> GIOI");
            TestHelper.assertEquals(HocLuc.GIOI, HocLuc.tu(10.0), "10.0 -> GIOI");

            TestHelper.assertTrue(HocLuc.GIOI.moTaChiTiet().contains("Giỏi"), "Mô tả GIOI chứa Giỏi");
            TestHelper.assertTrue(HocLuc.YEU.moTaChiTiet().contains("Yếu"), "Mô tả YEU chứa Yếu");

            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> HocLuc.tu(-1.0), "GPA < 0 phải báo lỗi");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> HocLuc.tu(10.5), "GPA > 10 phải báo lỗi");
        });

        TestHelper.chayTest("KetQuaSinhVien, CanhBaoHocVu va ngoai le KhongTimThayException", () -> {
            SinhVien sv = new SinhVien("SV01", "Nguyen Van An", "K21A");
            KetQuaSinhVien kq = new KetQuaSinhVien(sv, 8.5, HocLuc.GIOI);
            TestHelper.assertEquals("SV01", kq.sinhVien().maSV(), "Lấy đúng mã SV từ KetQuaSinhVien");

            CanhBaoHocVu cb = new CanhBaoHocVu("SV02", "2024-1", 4.2, "2024-2", 4.5, 5.0);
            TestHelper.assertTrue(cb.taoThongDiep().contains("SV02"), "Thông điệp cảnh báo chứa mã SV");
            TestHelper.assertTrue(cb.taoThongDiep().contains("2024-1"), "Thông điệp cảnh báo chứa kỳ trước");

            KhongTimThayException ex = new KhongTimThayException("Khong thay SV99");
            TestHelper.assertEquals("Khong thay SV99", ex.getMessage(), "Thông điệp ngoại lệ khớp");
        });
    }

    public static void main(String[] args) {
        TestHelper.reset();
        chayTatCa();
        TestHelper.ketThucNhom("CN01Test");
    }
}
