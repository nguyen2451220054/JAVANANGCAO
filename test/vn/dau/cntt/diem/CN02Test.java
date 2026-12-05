package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.SinhVien;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Kiểm thử CN02: Kho dữ liệu Map<String, List<Diem>> và khóa đồng thời theo lớp.
 */
public final class CN02Test {

    public static void chayTatCa() {
        System.out.println("--- Chạy CN02Test ---");

        TestHelper.chayTest("Them SV, HocPhan, nhap diem moi va ghi de diem cung ky", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", "K21A"));
            kho.themHocPhan(new HocPhan("IT101", "Java", 3));

            kho.nhapDiem(new Diem("SV01", "IT101", "2025-1", 7.0, 7.0, 7.0));
            List<Diem> ds1 = kho.layDiemCuaSinhVien("SV01");
            TestHelper.assertEquals(1, ds1.size(), "Phải có 1 bản ghi điểm");
            TestHelper.assertEqualsDouble(7.0, ds1.get(0).tinhDiemTongKet(), 1e-9, "Điểm tổng kết ban đầu là 7.0");

            // Ghi đè điểm cùng sinh viên, học phần, học kỳ
            kho.nhapDiem(new Diem("SV01", "IT101", "2025-1", 9.0, 9.0, 9.0));
            List<Diem> ds2 = kho.layDiemCuaSinhVien("SV01");
            TestHelper.assertEquals(1, ds2.size(), "Ghi đè cùng học kỳ không được nhân đôi bản ghi");
            TestHelper.assertEqualsDouble(9.0, ds2.get(0).tinhDiemTongKet(), 1e-9, "Điểm sau ghi đè phải là 9.0");
        });

        TestHelper.chayTest("Bao loi khi nhap diem cho SV hoac HP khong ton tai va du lieu null", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", "K21A"));
            kho.themHocPhan(new HocPhan("IT101", "Java", 3));

            TestHelper.assertThrows(DuLieuKhongHopLeException.class,
                    () -> kho.nhapDiem(null), "nhapDiem(null) phải ném DuLieuKhongHopLeException");
            TestHelper.assertThrows(KhongTimThayException.class,
                    () -> kho.nhapDiem(new Diem("SV99", "IT101", "2025-1", 8, 8, 8)),
                    "SV không tồn tại phải báo KhongTimThayException");
            TestHelper.assertThrows(KhongTimThayException.class,
                    () -> kho.nhapDiem(new Diem("SV01", "IT999", "2025-1", 8, 8, 8)),
                    "HP không tồn tại phải báo KhongTimThayException");

            // Kiểm tra lock vẫn được nhả sau khi ném ngoại lệ ở trên
            ReentrantLock lockK21A = kho.layKhoaTheoLop("K21A");
            TestHelper.assertFalse(lockK21A.isLocked(), "Lock lớp K21A phải được nhả trong finally khi có lỗi");
        });

        TestHelper.chayTest("Moi lop su dung mot ReentrantLock rieng biet", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            ReentrantLock lockA1 = kho.layKhoaTheoLop("K21A");
            ReentrantLock lockA2 = kho.layKhoaTheoLop(" K21A ");
            ReentrantLock lockB = kho.layKhoaTheoLop("K21B");

            TestHelper.assertTrue(lockA1 == lockA2, "Cùng mã lớp phải trả về đúng cùng đối tượng ReentrantLock");
            TestHelper.assertTrue(lockA1 != lockB, "Hai lớp khác nhau phải có hai ReentrantLock riêng");
        });

        TestHelper.chayTest("Da luong nhap diem dong thoi cung lop va khac lop khong mat du lieu", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", "K21A"));
            kho.themSinhVien(new SinhVien("SV02", "Tran Thi Binh", "K21B"));

            int soMon = 200;
            for (int i = 0; i < soMon; i++) {
                kho.themHocPhan(new HocPhan("HP" + i, "Hoc phan " + i, 3));
            }

            ExecutorService pool = Executors.newFixedThreadPool(8);
            try {
                List<Callable<Void>> tasks = new ArrayList<>();
                for (int i = 0; i < soMon; i++) {
                    int idx = i;
                    tasks.add(() -> {
                        kho.nhapDiem(new Diem("SV01", "HP" + idx, "2025-1", 8.0, 8.0, 8.0));
                        return null;
                    });
                    tasks.add(() -> {
                        kho.nhapDiem(new Diem("SV02", "HP" + idx, "2025-1", 7.0, 7.0, 7.0));
                        return null;
                    });
                }
                List<Future<Void>> futures = pool.invokeAll(tasks);
                for (Future<Void> f : futures) {
                    f.get();
                }
            } catch (Exception e) {
                throw new AssertionError("Lỗi khi chạy đa luồng: " + e.getMessage(), e);
            } finally {
                pool.shutdown();
            }

            TestHelper.assertEquals(soMon, kho.layDiemCuaSinhVien("SV01").size(),
                    "SV01 phải có đủ " + soMon + " bản ghi điểm không bị mất khi đa luồng");
            TestHelper.assertEquals(soMon, kho.layDiemCuaSinhVien("SV02").size(),
                    "SV02 phải có đủ " + soMon + " bản ghi điểm không bị mất khi đa luồng");
        });
    }

    public static void main(String[] args) {
        TestHelper.reset();
        chayTatCa();
        TestHelper.ketThucNhom("CN02Test");
    }
}
