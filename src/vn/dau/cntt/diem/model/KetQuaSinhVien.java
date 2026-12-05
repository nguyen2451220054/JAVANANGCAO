package vn.dau.cntt.diem.model;

/**
 * Bản ghi kết quả tổng hợp GPA và học lực của một sinh viên (dùng cho thống kê, xếp hạng Top 3).
 */
public record KetQuaSinhVien(SinhVien sinhVien, double gpa, HocLuc hocLuc) {

    public KetQuaSinhVien {
        if (sinhVien == null) {
            throw new DuLieuKhongHopLeException("Sinh viên không được null");
        }
        if (hocLuc == null) {
            throw new DuLieuKhongHopLeException("Học lực không được null");
        }
        gpa = KiemTraDuLieu.kiemTraDiem(gpa, "GPA");
    }
}
