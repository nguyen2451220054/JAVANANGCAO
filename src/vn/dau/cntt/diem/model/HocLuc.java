package vn.dau.cntt.diem.model;

/**
 * Kiểu liệt kê xếp loại học lực kèm ngưỡng điểm và hành vi phân loại.
 */
public enum HocLuc {
    GIOI(8.0, "Giỏi"),
    KHA(6.5, "Khá"),
    TRUNG_BINH(5.0, "Trung bình"),
    YEU(0.0, "Yếu");

    private final double nguong;
    private final String tenHienThi;

    HocLuc(double nguong, String tenHienThi) {
        this.nguong = nguong;
        this.tenHienThi = tenHienThi;
    }

    public double getNguong() {
        return nguong;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    /**
     * Xác định xếp loại học lực từ điểm GPA hệ 10.
     */
    public static HocLuc tu(double gpa) {
        KiemTraDuLieu.kiemTraDiem(gpa, "GPA");
        if (gpa >= GIOI.nguong) {
            return GIOI;
        }
        if (gpa >= KHA.nguong) {
            return KHA;
        }
        if (gpa >= TRUNG_BINH.nguong) {
            return TRUNG_BINH;
        }
        return YEU;
    }

    /**
     * Trả về mô tả chi tiết xếp loại bằng switch expression.
     */
    public String moTaChiTiet() {
        return switch (this) {
            case GIOI -> "Giỏi (>= 8.0)";
            case KHA -> "Khá (6.5 - < 8.0)";
            case TRUNG_BINH -> "Trung bình (5.0 - < 6.5)";
            case YEU -> "Yếu (< 5.0)";
        };
    }
}
