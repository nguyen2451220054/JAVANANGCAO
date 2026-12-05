package vn.dau.cntt.diem;

import java.util.Objects;

/**
 * Tiện ích hỗ trợ chạy kiểm thử thuần Java 21 (không cần thư viện ngoài).
 */
public final class TestHelper {
    private static int tongSo = 0;
    private static int soDat = 0;
    private static int soLoi = 0;

    private TestHelper() {
    }

    public static void reset() {
        tongSo = 0;
        soDat = 0;
        soLoi = 0;
    }

    public static void chayTest(String tenTest, Runnable noiDung) {
        tongSo++;
        try {
            noiDung.run();
            soDat++;
            System.out.println("  [PASS] " + tenTest);
        } catch (Throwable t) {
            soLoi++;
            System.out.println("  [FAIL] " + tenTest + " -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " (mong đợi: " + expected + ", thực tế: " + actual + ")");
        }
    }

    public static void assertEqualsDouble(double expected, double actual, double delta, String message) {
        if (Double.isNaN(actual) || Math.abs(expected - actual) > delta) {
            throw new AssertionError(message + " (mong đợi: " + expected + ", thực tế: " + actual + ")");
        }
    }

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new AssertionError(message);
        }
    }

    public static <T extends Throwable> T assertThrows(Class<T> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expectedType.isInstance(actual)) {
                return expectedType.cast(actual);
            }
            throw new AssertionError(message + " (mong đợi ngoại lệ " + expectedType.getSimpleName()
                    + ", nhưng nhận được " + actual.getClass().getSimpleName() + ": " + actual.getMessage() + ")");
        }
        throw new AssertionError(message + " (mong đợi ném ngoại lệ " + expectedType.getSimpleName()
                + " nhưng không có ngoại lệ nào được ném)");
    }

    public static int getTongSo() {
        return tongSo;
    }

    public static int getSoDat() {
        return soDat;
    }

    public static int getSoLoi() {
        return soLoi;
    }

    public static void ketThucNhom(String tenNhom) {
        System.out.println("==> " + tenNhom + ": " + soDat + "/" + tongSo + " test đạt, " + soLoi + " lỗi.");
        if (soLoi > 0) {
            throw new AssertionError("Có " + soLoi + " test thất bại trong " + tenNhom);
        }
    }
}
