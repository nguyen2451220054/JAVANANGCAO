package models;

import exceptions.DiemKhongHopLeException;

/**
 * Immutable grade record storing component scores (attendance, midterm, final)
 * for a course in a given semester.
 */
public record Diem(
        String maHP,
        double chuyenCan,
        double giuaKy,
        double cuoiKy,
        String hocKy) {

    public Diem {
        if (maHP == null || maHP.isBlank()) {
            throw new IllegalArgumentException("Course ID (maHP) must not be blank.");
        }
        if (hocKy == null || hocKy.isBlank()) {
            throw new IllegalArgumentException("Semester (hocKy) must not be blank.");
        }
        if (!isValidScore(chuyenCan) || !isValidScore(giuaKy) || !isValidScore(cuoiKy)) {
            throw new IllegalArgumentException("Component scores must be in range [0.0, 10.0].");
        }
        maHP = maHP.trim().toUpperCase();
        hocKy = hocKy.trim().toUpperCase();
    }

    /**
     * Validated factory method throwing a checked custom exception on invalid input.
     */
    public static Diem create(
            String maHP,
            double chuyenCan,
            double giuaKy,
            double cuoiKy,
            String hocKy) throws DiemKhongHopLeException {
        if (maHP == null || maHP.isBlank()) {
            throw new DiemKhongHopLeException("Ma hoc phan khong duoc de trong.");
        }
        if (hocKy == null || hocKy.isBlank()) {
            throw new DiemKhongHopLeException("Hoc ky khong duoc de trong.");
        }
        if (!isValidScore(chuyenCan) || !isValidScore(giuaKy) || !isValidScore(cuoiKy)) {
            throw new DiemKhongHopLeException(
                    String.format("Diem thanh phan phai nam trong [0.0, 10.0] (nhan: %.2f, %.2f, %.2f).",
                            chuyenCan, giuaKy, cuoiKy));
        }
        return new Diem(maHP, chuyenCan, giuaKy, cuoiKy, hocKy);
    }

    private static boolean isValidScore(double score) {
        return !Double.isNaN(score) && !Double.isInfinite(score) && score >= 0.0 && score <= 10.0;
    }

    /**
     * Computes weighted course final grade: 10% attendance, 30% midterm, 60% final.
     */
    public double diemTongKet() {
        return 0.1 * chuyenCan + 0.3 * giuaKy + 0.6 * cuoiKy;
    }
}
