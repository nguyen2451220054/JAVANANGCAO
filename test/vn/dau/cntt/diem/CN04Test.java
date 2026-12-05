package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.model.CanhBaoHocVu;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;

import java.util.Optional;

/**
 * Kiểm thử CN04 (Mở rộng trong đề): Cảnh báo học vụ 2 kỳ liên tiếp GPA dưới ngưỡng, trả về Optional.
 */
public final class CN04Test {

    public static void chayTatCa() {
        System.out.println("--- Chạy CN04Test ---");

        TestHelper.chayTest("Sinh vien 0 ky hoac 1 ky duoi nguong -> Optional.empty()", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
            kho.themSinhVien(new SinhVien("SV02", "Binh", "K21A"));
            kho.themHocPhan(new HocPhan("HP1", "Java", 3));
            kho.nhapDiem(new Diem("SV02", "HP1", "2024-1", 4.0, 4.0, 4.0));

            NghiepVuDiem nv = new NghiepVuDiem(kho);
            TestHelper.assertTrue(nv.kiemTraCanhBaoHocVu("SV01").isEmpty(), "0 kỳ phải trả về Optional.empty()");
            TestHelper.assertTrue(nv.kiemTraCanhBaoHocVu("SV02").isEmpty(), "Chỉ 1 kỳ dưới ngưỡng chưa cảnh báo");
        });

        TestHelper.chayTest("Hai ky lien tiep GPA duoi nguong -> tra ve Optional chua CanhBaoHocVu", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
            kho.themHocPhan(new HocPhan("HP1", "Java", 3));

            kho.nhapDiem(new Diem("SV01", "HP1", "2024-1", 4.5, 4.5, 4.5));
            kho.nhapDiem(new Diem("SV01", "HP1", "2024-2", 4.8, 4.8, 4.8));

            NghiepVuDiem nv = new NghiepVuDiem(kho);
            Optional<CanhBaoHocVu> ketQua = nv.kiemTraCanhBaoHocVu("SV01");
            TestHelper.assertTrue(ketQua.isPresent(), "2 kỳ liên tiếp < 5.0 phải trả về Optional có giá trị");
            CanhBaoHocVu cb = ketQua.orElseThrow();
            TestHelper.assertEquals("2024-1", cb.kyTruoc(), "Kỳ trước là 2024-1");
            TestHelper.assertEquals("2024-2", cb.kySau(), "Kỳ sau là 2024-2");
            TestHelper.assertEqualsDouble(4.5, cb.gpaKyTruoc(), 1e-9, "GPA kỳ trước = 4.5");
            TestHelper.assertEqualsDouble(4.8, cb.gpaKySau(), 1e-9, "GPA kỳ sau = 4.8");
        });

        TestHelper.chayTest("Ba ky xen ke (duoi - dat - duoi) khong canh bao", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
            kho.themHocPhan(new HocPhan("HP1", "Java", 3));

            kho.nhapDiem(new Diem("SV01", "HP1", "2024-1", 4.0, 4.0, 4.0));
            kho.nhapDiem(new Diem("SV01", "HP1", "2024-2", 5.0, 5.0, 5.0)); // Đúng biên 5.0: đạt
            kho.nhapDiem(new Diem("SV01", "HP1", "2025-1", 4.2, 4.2, 4.2));

            NghiepVuDiem nv = new NghiepVuDiem(kho);
            TestHelper.assertTrue(nv.kiemTraCanhBaoHocVu("SV01").isEmpty(),
                    "Hai kỳ dưới ngưỡng nhưng không liên tiếp và biên 5.0 đạt -> Optional.empty()");
        });

        TestHelper.chayTest("Truyen nguong tuy chinh va kiem tra ngoai le khi SV khong ton tai hoac nguong sai", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
            kho.themHocPhan(new HocPhan("HP1", "Java", 3));
            kho.nhapDiem(new Diem("SV01", "HP1", "2024-1", 5.5, 5.5, 5.5));
            kho.nhapDiem(new Diem("SV01", "HP1", "2024-2", 5.8, 5.8, 5.8));

            NghiepVuDiem nv = new NghiepVuDiem(kho);
            TestHelper.assertTrue(nv.kiemTraCanhBaoHocVu("SV01", 6.0).isPresent(),
                    "Với ngưỡng 6.0 thì 5.5 và 5.8 bị cảnh báo");
            TestHelper.assertThrows(KhongTimThayException.class,
                    () -> nv.kiemTraCanhBaoHocVu("SV99"), "SV không tồn tại phải ném KhongTimThayException");
            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> nv.kiemTraCanhBaoHocVu("SV01", -1.0), "Ngưỡng âm phải ném DuLieuKhongHopLeException");
        });
    }

    public static void main(String[] args) {
        TestHelper.reset();
        chayTatCa();
        TestHelper.ketThucNhom("CN04Test");
    }
}
