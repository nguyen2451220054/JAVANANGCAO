package vn.dau.cntt.diem.model;

/**
 * Ngoại lệ ném ra khi dữ liệu đầu vào không hợp lệ (rỗng, sai miền giá trị, sai định dạng).
 */
public class DuLieuKhongHopLeException extends RuntimeException {

    public DuLieuKhongHopLeException(String thongDiep) {
        super(thongDiep);
    }

    public DuLieuKhongHopLeException(String thongDiep, Throwable nguyenNhan) {
        super(thongDiep, nguyenNhan);
    }
}
