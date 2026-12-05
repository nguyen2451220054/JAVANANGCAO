package vn.dau.cntt.diem.model;

/**
 * Bản ghi bất biến biểu diễn thông tin một sinh viên.
 */
public record SinhVien(String maSV, String hoTen, String maLop) {

    public SinhVien {
        maSV = KiemTraDuLieu.chuanHoaChuoi(maSV, "Mã sinh viên");
        hoTen = KiemTraDuLieu.chuanHoaChuoi(hoTen, "Họ tên");
        maLop = KiemTraDuLieu.chuanHoaChuoi(maLop, "Mã lớp");
    }
}
