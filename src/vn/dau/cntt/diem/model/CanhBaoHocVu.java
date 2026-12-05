package vn.dau.cntt.diem.model;

import java.util.Locale;

/**
 * Thông tin cảnh báo học vụ khi sinh viên có 2 học kỳ liên tiếp GPA dưới ngưỡng.
 */
public record CanhBaoHocVu(
        String maSV,
        String kyTruoc,
        double gpaKyTruoc,
        String kySau,
        double gpaKySau,
        double nguong) {

    public CanhBaoHocVu {
        maSV = KiemTraDuLieu.chuanHoaChuoi(maSV, "Mã sinh viên");
        kyTruoc = KiemTraDuLieu.chuanHoaChuoi(kyTruoc, "Kỳ trước");
        kySau = KiemTraDuLieu.chuanHoaChuoi(kySau, "Kỳ sau");
        gpaKyTruoc = KiemTraDuLieu.kiemTraDiem(gpaKyTruoc, "GPA kỳ trước");
        gpaKySau = KiemTraDuLieu.kiemTraDiem(gpaKySau, "GPA kỳ sau");
        nguong = KiemTraDuLieu.kiemTraDiem(nguong, "Ngưỡng cảnh báo");
    }

    public String taoThongDiep() {
        return String.format(
                Locale.US,
                "CẢNH BÁO HỌC VỤ [%s]: 2 kỳ liên tiếp dưới %.2f (%s: %.2f, %s: %.2f)",
                maSV, nguong, kyTruoc, gpaKyTruoc, kySau, gpaKySau);
    }
}
