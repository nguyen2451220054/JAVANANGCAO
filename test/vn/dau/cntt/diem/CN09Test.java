package vn.dau.cntt.diem;

import vn.dau.cntt.diem.giaodien.MayKhachGiangVien;
import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.mang.MayChuDiem;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.SinhVien;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Kiểm thử CN09: Máy khách TCP console cho giảng viên (MayKhachGiangVien).
 */
public final class CN09Test {

    private static void xoaThuMuc(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            List<Path> paths = stream.sorted((a, b) -> b.compareTo(a)).toList();
            for (Path p : paths) {
                Files.deleteIfExists(p);
            }
        }
    }

    public static void chayTatCa() {
        System.out.println("--- Chạy CN09Test ---");

        TestHelper.chayTest("MayKhachGiangVien gui lenh NHAP, bo qua dong trong, xem TOP va THOAT", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn09-client-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", "K21A"));
                kho.themHocPhan(new HocPhan("IT101", "Java", 3));
                LuuTruTepService luuTru = new LuuTruTepService(tam);

                try (MayChuDiem server = new MayChuDiem(0, 4, kho, luuTru, 500)) {
                    server.khoiDongKhongChan();
                    int port = server.getCongThucTe();

                    String nhapNguoiDung = String.join("\n",
                            "",
                            "   ",
                            "NHAP SV01 IT101 2025-1 9 9 9",
                            "TOP",
                            "THOAT") + "\n";

                    BufferedReader reader = new BufferedReader(new StringReader(nhapNguoiDung));
                    ByteArrayOutputStream bufferOut = new ByteArrayOutputStream();
                    PrintStream out = new PrintStream(bufferOut, true, StandardCharsets.UTF_8);

                    MayKhachGiangVien client = new MayKhachGiangVien("localhost", port);
                    client.chayPhien(reader, out);

                    String ketQua = bufferOut.toString(StandardCharsets.UTF_8);
                    TestHelper.assertTrue(ketQua.contains("Kết nối thành công"), "Phải hiển thị lời chào từ server");
                    TestHelper.assertTrue(ketQua.contains("Đã lưu điểm SV01"), "Phải hiển thị phản hồi lệnh NHAP");
                    TestHelper.assertTrue(ketQua.contains("K21A") && ketQua.contains("9.00"),
                            "Phải hiển thị bảng TOP có K21A và GPA 9.00");
                    TestHelper.assertTrue(ketQua.contains("Tạm biệt"), "Phải hiển thị lời chào khi THOAT");
                }
            } catch (Exception e) {
                throw new AssertionError("Lỗi trong test MayKhachGiangVien: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("MayKhachGiangVien thong bao than thien khi khong ket noi duoc server", () -> {
            int congTrong;
            try (ServerSocket ss = new ServerSocket(0)) {
                congTrong = ss.getLocalPort();
            } catch (IOException e) {
                throw new AssertionError("Không lấy được cổng trống: " + e.getMessage(), e);
            }

            BufferedReader reader = new BufferedReader(new StringReader("THOAT\n"));
            ByteArrayOutputStream bufferOut = new ByteArrayOutputStream();
            PrintStream out = new PrintStream(bufferOut, true, StandardCharsets.UTF_8);

            MayKhachGiangVien client = new MayKhachGiangVien("localhost", congTrong);
            client.chayPhien(reader, out);

            String ketQua = bufferOut.toString(StandardCharsets.UTF_8);
            TestHelper.assertTrue(ketQua.contains("Không thể kết nối"),
                    "Phải thông báo lỗi thân thiện khi server chưa bật, thực tế: " + ketQua);
        });
    }

    public static void main(String[] args) {
        TestHelper.reset();
        chayTatCa();
        TestHelper.ketThucNhom("CN09Test");
    }
}
