package vn.dau.cntt.diem.model;

/**
 * Ngoại lệ ném ra khi không tìm thấy thực thể theo mã (sinh viên, học phần, lớp).
 */
public class KhongTimThayException extends RuntimeException {

    public KhongTimThayException(String thongDiep) {
        super(thongDiep);
    }

    public KhongTimThayException(String thongDiep, Throwable nguyenNhan) {
        super(thongDiep, nguyenNhan);
    }
}
