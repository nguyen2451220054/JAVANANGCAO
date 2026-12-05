package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.HocLuc;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KetQuaSinhVien;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;

import java.util.List;
import java.util.Map;

/**
 * Kiểm thử CN03: Tính GPA có trọng số, xếp loại enum, groupingBy + averagingDouble và Top 3 mỗi lớp.
 */
public final class CN03Test {

    private static KhoDuLieuDiem taoKhoMau() {
        KhoDuLieuDiem kho = new KhoDuLieuDiem();
        kho.themHocPhan(new HocPhan("HP1", "Java", 3));
        kho.themHocPhan(new HocPhan("HP2", "CSDL", 2));

        // Lớp K21A có 4 sinh viên
        kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
        kho.themSinhVien(new SinhVien("SV02", "Binh", "K21A"));
        kho.themSinhVien(new SinhVien("SV03", "Cuong", "K21A"));
        kho.themSinhVien(new SinhVien("SV04", "Dung", "K21A"));

        // Lớp K21B có 2 sinh viên (< 3 sinh viên)
        kho.themSinhVien(new SinhVien("SV05", "Em", "K21B"));
        kho.themSinhVien(new SinhVien("SV06", "Giang", "K21B"));

        // SV01: HP1(3TC)=9.0, HP2(2TC)=7.5 -> GPA = (27 + 15) / 5 = 8.4 (GIOI)
        kho.nhapDiem(new Diem("SV01", "HP1", "2025-1", 9, 9, 9));
        kho.nhapDiem(new Diem("SV01", "HP2", "2025-1", 7.5, 7.5, 7.5));

        // SV02 & SV04 đồng GPA = 7.0 (KHA) -> SV02 xếp trước SV04 theo mã SV
        kho.nhapDiem(new Diem("SV02", "HP1", "2025-1", 7, 7, 7));
        kho.nhapDiem(new Diem("SV04", "HP1", "2025-1", 7, 7, 7));

        // SV03: 5.5 (TRUNG_BINH)
        kho.nhapDiem(new Diem("SV03", "HP1", "2025-1", 5.5, 5.5, 5.5));

        // SV05: 9.5 (GIOI), SV06: chưa có điểm nào -> GPA = 0.0 (YEU)
        kho.nhapDiem(new Diem("SV05", "HP1", "2025-1", 9.5, 9.5, 9.5));

        return kho;
    }

    public static void chayTatCa() {
        System.out.println("--- Chạy CN03Test ---");

        TestHelper.chayTest("Tinh GPA co trong so tin chi va xep loai HocLuc", () -> {
            KhoDuLieuDiem kho = taoKhoMau();
            NghiepVuDiem nv = new NghiepVuDiem(kho);

            TestHelper.assertEqualsDouble(8.4, nv.tinhGpaTichLuy("SV01"), 1e-9, "GPA SV01 phải là 8.4");
            TestHelper.assertEquals(HocLuc.GIOI, nv.xepLoai("SV01"), "SV01 xếp loại GIOI");

            TestHelper.assertEqualsDouble(0.0, nv.tinhGpaTichLuy("SV06"), 1e-9, "SV chưa có điểm có GPA = 0.0");
            TestHelper.assertEquals(HocLuc.YEU, nv.xepLoai("SV06"), "SV chưa có điểm xếp loại YEU");

            TestHelper.assertThrows(KhongTimThayException.class,
                    () -> nv.tinhGpaTichLuy("SV99"), "SV không tồn tại phải báo lỗi");
        });

        TestHelper.chayTest("Nhom theo lop va tinh GPA trung binh bang groupingBy + averagingDouble", () -> {
            KhoDuLieuDiem kho = taoKhoMau();
            NghiepVuDiem nv = new NghiepVuDiem(kho);

            Map<String, Double> tbLop = nv.tinhTrungBinhTheoLop();
            // K21A: (8.4 + 7.0 + 5.5 + 7.0) / 4 = 27.9 / 4 = 6.975
            TestHelper.assertEqualsDouble(6.975, tbLop.get("K21A"), 1e-9, "TB lớp K21A phải là 6.975");
            // K21B: (9.5 + 0.0) / 2 = 4.75
            TestHelper.assertEqualsDouble(4.75, tbLop.get("K21B"), 1e-9, "TB lớp K21B phải là 4.75");
        });

        TestHelper.chayTest("Lay Top 3 moi lop xu ly lop du, lop thieu va dong diem", () -> {
            KhoDuLieuDiem kho = taoKhoMau();
            NghiepVuDiem nv = new NghiepVuDiem(kho);

            Map<String, List<KetQuaSinhVien>> topMoiLop = nv.layTop3MoiLop();
            List<KetQuaSinhVien> topA = topMoiLop.get("K21A");
            TestHelper.assertEquals(3, topA.size(), "K21A có 4 SV nên Top 3 lấy đúng 3 SV");
            TestHelper.assertEquals("SV01", topA.get(0).sinhVien().maSV(), "Hạng 1 K21A là SV01 (8.4)");
            TestHelper.assertEquals("SV02", topA.get(1).sinhVien().maSV(), "Hạng 2 K21A là SV02 (7.0, mã nhỏ hơn)");
            TestHelper.assertEquals("SV04", topA.get(2).sinhVien().maSV(), "Hạng 3 K21A là SV04 (7.0)");

            List<KetQuaSinhVien> topB = topMoiLop.get("K21B");
            TestHelper.assertEquals(2, topB.size(), "K21B chỉ có 2 SV nên trả về đủ 2 SV");
            TestHelper.assertEquals("SV05", topB.get(0).sinhVien().maSV(), "Hạng 1 K21B là SV05");

            TestHelper.assertThrows(KhongTimThayException.class,
                    () -> nv.layTop3TheoLop("K99Z"), "Lớp không tồn tại phải báo KhongTimThayException");
        });

        TestHelper.chayTest("Tinh GPA theo tung hoc ky sap xep tang dan", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
            kho.themHocPhan(new HocPhan("HP1", "Java", 3));
            kho.nhapDiem(new Diem("SV01", "HP1", "2025-2", 8.0, 8.0, 8.0));
            kho.nhapDiem(new Diem("SV01", "HP1", "2025-1", 6.0, 6.0, 6.0));

            NghiepVuDiem nv = new NghiepVuDiem(kho);
            Map<String, Double> theoKy = nv.tinhGpaTheoKy("SV01");
            List<String> dsKy = List.copyOf(theoKy.keySet());
            TestHelper.assertEquals(List.of("2025-1", "2025-2"), dsKy, "Học kỳ phải sắp theo thứ tự tăng dần");
            TestHelper.assertEqualsDouble(6.0, theoKy.get("2025-1"), 1e-9, "GPA 2025-1 là 6.0");
            TestHelper.assertEqualsDouble(8.0, theoKy.get("2025-2"), 1e-9, "GPA 2025-2 là 8.0");
        });
    }

    public static void main(String[] args) {
        TestHelper.reset();
        chayTatCa();
        TestHelper.ketThucNhom("CN03Test");
    }
}
