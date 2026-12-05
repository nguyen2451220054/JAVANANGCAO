package vn.dau.cntt.diem.model;

/**
 * Tiện ích dùng chung để kiểm tra và chuẩn hóa dữ liệu miền ở các record/enum.
 */
public final class KiemTraDuLieu {

    private KiemTraDuLieu() {
    }

    /**
     * Chuẩn hóa chuỗi bằng strip() và bảo đảm không null, không rỗng, không chứa ký tự phân tách.
     */
    public static String chuanHoaChuoi(String giaTri, String tenTruong) {
        if (giaTri == null) {
            throw new DuLieuKhongHopLeException(tenTruong + " không được null");
        }
        String ketQua = giaTri.strip();
        if (ketQua.isEmpty()) {
            throw new DuLieuKhongHopLeException(tenTruong + " không được rỗng");
        }
        if (ketQua.indexOf(',') >= 0 || ketQua.indexOf('|') >= 0
                || ketQua.indexOf('\n') >= 0 || ketQua.indexOf('\r') >= 0) {
            throw new DuLieuKhongHopLeException(tenTruong + " không được chứa ký tự phân tách (',' '|' xuống dòng)");
        }
        return ketQua;
    }

    /**
     * Kiểm tra điểm số hữu hạn và nằm trong đoạn [0.0, 10.0].
     */
    public static double kiemTraDiem(double diem, String tenTruong) {
        if (!Double.isFinite(diem) || diem < 0.0 || diem > 10.0) {
            throw new DuLieuKhongHopLeException(tenTruong + " phải nằm trong [0.0, 10.0], nhận được: " + diem);
        }
        return diem;
    }
}
