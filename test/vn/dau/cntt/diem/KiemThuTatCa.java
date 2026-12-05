package vn.dau.cntt.diem;

/**
 * Trình chạy toàn bộ bộ kiểm thử tự động từ CN01 đến CN09.
 */
public final class KiemThuTatCa {

    private KiemThuTatCa() {
    }

    public static void main(String[] args) {
        TestHelper.reset();
        System.out.println("=== BẮT ĐẦU KIỂM THỬ TOÀN BỘ ĐỀ TÀI 2 (CN01 - CN09) ===");

        CN01Test.chayTatCa();
        CN02Test.chayTatCa();
        CN03Test.chayTatCa();
        CN04Test.chayTatCa();
        CN05Test.chayTatCa();
        CN06Test.chayTatCa();
        CN07Test.chayTatCa();
        CN08Test.chayTatCa();
        CN09Test.chayTatCa();
        CN10MoRongTest.chayTatCa();
        CN11SuaLoiTest.chayTatCa();

        System.out.println("============================================================");
        TestHelper.ketThucNhom("TOÀN BỘ DỰ ÁN (CN01 - CN11)");
    }
}
