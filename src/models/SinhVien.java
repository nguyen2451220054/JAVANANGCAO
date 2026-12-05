package models;

/**
 * Immutable student record containing student ID, full name, and class ID.
 */
public record SinhVien(String maSV, String hoTen, String maLop) {
    public SinhVien {
        if (maSV == null || maSV.isBlank()) {
            throw new IllegalArgumentException("Student ID (maSV) must not be blank.");
        }
        if (hoTen == null || hoTen.isBlank()) {
            throw new IllegalArgumentException("Full name (hoTen) must not be blank.");
        }
        if (maLop == null || maLop.isBlank()) {
            throw new IllegalArgumentException("Class ID (maLop) must not be blank.");
        }
        maSV = maSV.trim().toUpperCase();
        hoTen = hoTen.trim();
        maLop = maLop.trim().toUpperCase();
    }
}
