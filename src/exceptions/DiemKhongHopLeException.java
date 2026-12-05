package exceptions;

/**
 * Custom checked exception thrown when grade input or academic operations
 * violate business rules (e.g., score out of range [0, 10], unknown student,
 * or class mismatch).
 */
public class DiemKhongHopLeException extends Exception {
    private static final long serialVersionUID = 1L;

    public DiemKhongHopLeException(String message) {
        super(message);
    }
}
