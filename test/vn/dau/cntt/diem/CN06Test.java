package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;
import vn.dau.cntt.diem.nghiepvu.TacVuNenService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Kiểm thử CN06: Luồng nền tính lại GPA và lưu tệp định kỳ (ScheduledExecutorService).
 */
public final class CN06Test {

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
        System.out.println("--- Chạy CN06Test ---");

        TestHelper.chayTest("Luong nen tu dong tinh lai cache GPA va luu tep dinh ky", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn06-nen-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", "K21A"));
                kho.themHocPhan(new HocPhan("IT101", "Java", 3));
                kho.nhapDiem(new Diem("SV01", "IT101", "2025-1", 8.0, 8.0, 8.0));

                NghiepVuDiem nv = new NghiepVuDiem(kho);
                LuuTruTepService luuTru = new LuuTruTepService(tam);

                try (TacVuNenService nen = new TacVuNenService(kho, nv, luuTru)) {
                    nen.batDau(50); // chu kỳ 50ms để kiểm thử nhanh
                    Thread.sleep(220);

                    TestHelper.assertTrue(nen.getSoLanChay() >= 2,
                            "Luồng nền phải tự chạy ít nhất 2 chu kỳ, thực tế: " + nen.getSoLanChay());
                    TestHelper.assertEqualsDouble(8.0, nv.layCacheGpaSinhVien().get("SV01"), 1e-9,
                            "Cache GPA của SV01 phải được tính lại là 8.0");
                    TestHelper.assertEqualsDouble(8.0, nv.layCacheTrungBinhLop().get("K21A"), 1e-9,
                            "Cache trung bình lớp K21A phải là 8.0");
                    TestHelper.assertTrue(Files.exists(tam.resolve("diem.csv")),
                            "Tệp diem.csv phải được luồng nền tự động lưu xuống đĩa");

                    // Nhập điểm mới và đợi chu kỳ kế tiếp
                    kho.nhapDiem(new Diem("SV01", "IT101", "2025-1", 9.0, 9.0, 9.0));
                    Thread.sleep(150);
                    TestHelper.assertEqualsDouble(9.0, nv.layCacheGpaSinhVien().get("SV01"), 1e-9,
                            "Cache GPA phải tự cập nhật thành 9.0 sau khi nhập điểm mới");
                }
            } catch (Exception e) {
                throw new AssertionError("Lỗi trong test luồng nền: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Kiem tra tham so chu ky khong hop le va goi batDau/dung nhieu lan an toan", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn06-edge-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                NghiepVuDiem nv = new NghiepVuDiem(kho);
                LuuTruTepService luuTru = new LuuTruTepService(tam);

                TacVuNenService nen = new TacVuNenService(kho, nv, luuTru);
                TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                        () -> nen.batDau(0), "Chu kỳ <= 0 phải ném DuLieuKhongHopLeException");

                nen.batDau(80);
                nen.batDau(80); // Gọi lại không tạo thêm scheduler hay lỗi
                TestHelper.assertTrue(nen.dangChay(), "Dịch vụ phải đang ở trạng thái chạy");
                nen.dung();
                nen.dung(); // Gọi dừng nhiều lần an toàn
                TestHelper.assertFalse(nen.dangChay(), "Sau khi dung() trạng thái phải là false");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test biên CN06: " + e.getMessage(), e);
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
        TestHelper.ketThucNhom("CN06Test");
    }
}
