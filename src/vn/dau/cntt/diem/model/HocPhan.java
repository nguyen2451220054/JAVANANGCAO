package vn.dau.cntt.diem.model;

/**
 * Bản ghi bất biến biểu diễn thông tin một học phần.
 */
public record HocPhan(String maHP, String tenHP, int soTinChi) {

    public HocPhan {
        maHP = KiemTraDuLieu.chuanHoaChuoi(maHP, "Mã học phần");
        tenHP = KiemTraDuLieu.chuanHoaChuoi(tenHP, "Tên học phần");
        if (soTinChi <= 0) {
            throw new DuLieuKhongHopLeException("Số tín chỉ phải lớn hơn 0, nhận được: " + soTinChi);
        }
    }
}
