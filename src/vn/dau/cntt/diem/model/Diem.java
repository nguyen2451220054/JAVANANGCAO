package vn.dau.cntt.diem.model;

/**
 * Bản ghi bất biến biểu diễn điểm thành phần của sinh viên cho một học phần trong một học kỳ.
 */
public record Diem(
        String maSV,
        String maHP,
        String hocKy,
        double chuyenCan,
        double giuaKy,
        double cuoiKy) {

    public static final double TRONG_SO_CHUYEN_CAN = 0.1;
    public static final double TRONG_SO_GIUA_KY = 0.3;
    public static final double TRONG_SO_CUOI_KY = 0.6;

    public Diem {
        maSV = KiemTraDuLieu.chuanHoaChuoi(maSV, "Mã sinh viên");
        maHP = KiemTraDuLieu.chuanHoaChuoi(maHP, "Mã học phần");
        hocKy = KiemTraDuLieu.chuanHoaChuoi(hocKy, "Học kỳ");
        chuyenCan = KiemTraDuLieu.kiemTraDiem(chuyenCan, "Điểm chuyên cần");
        giuaKy = KiemTraDuLieu.kiemTraDiem(giuaKy, "Điểm giữa kỳ");
        cuoiKy = KiemTraDuLieu.kiemTraDiem(cuoiKy, "Điểm cuối kỳ");
    }

    /**
     * Tính điểm tổng kết học phần theo trọng số 10% chuyên cần + 30% giữa kỳ + 60% cuối kỳ.
     */
    public double tinhDiemTongKet() {
        return TRONG_SO_CHUYEN_CAN * chuyenCan
                + TRONG_SO_GIUA_KY * giuaKy
                + TRONG_SO_CUOI_KY * cuoiKy;
    }
}
