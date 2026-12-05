package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.mang.MayChuDiem;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.SinhVien;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Kiểm thử CN08: Máy chủ TCP đa luồng phục vụ nhiều giảng viên kết nối đồng thời.
 */
public final class CN08Test {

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

    private static List<String> docMotPhanHoi(BufferedReader in) throws IOException {
        List<String> ketQua = new ArrayList<>();
        String line;
        while ((line = in.readLine()) != null) {
            if (MayChuDiem.DAU_KET_THUC.equals(line)) {
                break;
            }
            ketQua.add(line);
        }
        return ketQua;
    }

    public static void chayTatCa() {
        System.out.println("--- Chạy CN08Test ---");

        TestHelper.chayTest("Nhieu client TCP ket noi song song, gui NHAP/XEM/TOP/THOAT thanh cong", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn08-server-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", "K21A"));
                kho.themSinhVien(new SinhVien("SV02", "Tran Thi Binh", "K21A"));
                kho.themSinhVien(new SinhVien("SV03", "Le Van Cuong", "K21B"));
                kho.themSinhVien(new SinhVien("SV04", "Pham Thi Dung", "K21B"));
                kho.themHocPhan(new HocPhan("IT101", "Java", 3));
                kho.themHocPhan(new HocPhan("IT102", "Mang may tinh", 3));

                LuuTruTepService luuTru = new LuuTruTepService(tam);
                try (MayChuDiem server = new MayChuDiem(0, 8, kho, luuTru, 100)) {
                    server.khoiDongKhongChan();
                    int port = server.getCongThucTe();
                    TestHelper.assertTrue(port > 0, "Server phải lắng nghe trên một cổng hợp lệ");

                    ExecutorService clientPool = Executors.newFixedThreadPool(4);
                    try {
                        List<Callable<String>> jobs = List.of(
                                () -> guiLenh(port, "NHAP SV01 IT101 2025-1 9 9 9"),
                                () -> guiLenh(port, "NHAP SV02 IT101 2025-1 8 8 8"),
                                () -> guiLenh(port, "NHAP SV03 IT102 2025-1 7 7 7"),
                                () -> guiLenh(port, "NHAP SV04 IT102 2025-1 6 6 6"));
                        List<Future<String>> ketQuas = clientPool.invokeAll(jobs);
                        for (Future<String> f : ketQuas) {
                            String phanHoi = f.get();
                            TestHelper.assertTrue(phanHoi.startsWith("OK|"),
                                    "Mỗi client nhập điểm phải nhận phản hồi OK|, nhận được: " + phanHoi);
                        }
                    } finally {
                        clientPool.shutdown();
                    }

                    // Kiểm tra bằng 1 client truy vấn TOP và XEM
                    try (Socket s = new Socket("localhost", port);
                         BufferedReader in = new BufferedReader(
                                 new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                         PrintWriter out = new PrintWriter(
                                 new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {
                        docMotPhanHoi(in); // bỏ qua lời chào ban đầu

                        out.println("TOP");
                        String top = String.join("\n", docMotPhanHoi(in));
                        TestHelper.assertTrue(top.contains("K21A") && top.contains("SV01")
                                && top.contains("K21B") && top.contains("SV03"),
                                "TOP qua TCP phải có đủ kết quả các lớp");

                        out.println("THOAT");
                        String thoat = String.join("\n", docMotPhanHoi(in));
                        TestHelper.assertTrue(thoat.startsWith("OK|"), "THOAT qua TCP trả OK|");
                    }
                }

                // Sau khi đóng server, dữ liệu phải được lưu xuống tệp
                TestHelper.assertTrue(Files.exists(tam.resolve("diem.csv")),
                        "Khi đóng server phải tự động lưu diem.csv");
            } catch (Exception e) {
                throw new AssertionError("Lỗi trong test MayChuDiem: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Client ngat ket noi dot ngot khong lam anh huong server va client khac", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn08-disconnect-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
                kho.themHocPhan(new HocPhan("IT101", "Java", 3));
                LuuTruTepService luuTru = new LuuTruTepService(tam);

                try (MayChuDiem server = new MayChuDiem(0, 4, kho, luuTru, 200)) {
                    server.khoiDongKhongChan();
                    int port = server.getCongThucTe();

                    // Client 1 kết nối rồi đóng ngay mà không gửi THOAT
                    try (Socket s1 = new Socket("localhost", port)) {
                        s1.getOutputStream().flush();
                    }

                    // Client 2 vẫn kết nối và làm việc bình thường
                    String phanHoi = guiLenh(port, "XEM SV SV01");
                    TestHelper.assertTrue(phanHoi.startsWith("OK|"),
                            "Client khác vẫn nhận được phản hồi sau khi client 1 ngắt đột ngột");
                }
            } catch (Exception e) {
                throw new AssertionError("Lỗi test ngắt kết nối: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });
    }

    private static String guiLenh(int port, String lenh) throws IOException {
        try (Socket socket = new Socket("localhost", port);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
            docMotPhanHoi(in); // đọc lời chào
            out.println(lenh);
            List<String> phanHoi = docMotPhanHoi(in);
            out.println("THOAT");
            docMotPhanHoi(in);
            return String.join("\n", phanHoi);
        }
    }

    public static void main(String[] args) {
        TestHelper.reset();
        chayTatCa();
        TestHelper.ketThucNhom("CN08Test");
    }
}
