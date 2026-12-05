package models;

/**
 * Academic standing classification derived from GPA via Java switch expression.
 */
public enum XepLoai {
    XUAT_SAC("Xuat sac"),
    GIOI("Gioi"),
    KHA("Kha"),
    TRUNG_BINH("Trung binh"),
    YEU("Yeu");

    private final String label;

    XepLoai(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Classifies a GPA on the 10-point scale using floor bucketing and a switch expression.
     */
    public static XepLoai fromGPA(double gpa) {
        double clamped = Math.max(0.0, Math.min(10.0, gpa));
        int bucket = (int) Math.floor(clamped);
        return switch (bucket) {
            case 9, 10 -> XUAT_SAC;
            case 8 -> GIOI;
            case 7 -> KHA;
            case 5, 6 -> TRUNG_BINH;
            default -> YEU;
        };
    }
}
