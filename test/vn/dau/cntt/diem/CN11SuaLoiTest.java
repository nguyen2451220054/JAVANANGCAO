package vn.dau.cntt.diem;

import vn.dau.cntt.diem.giaodien.MayKhachGiangVien;
import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.mang.MayChuDiem;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.SinhVien;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.net.ServerSocket;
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
 * Kiểm thử tái hiện và xác nhận sửa dứt điểm 4 lỗi/rủi ro đã phát hiện khi rà soát Đề 02.
 */
public final class CN11SuaLoiTest {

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
        System.out.println("--- Chạy CN11SuaLoiTest ---");

        TestHelper.chayTest("Loi #1: Doi lop SV song song voi nhapDiem khong mat du lieu va khong deadlock", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", "K21A"));
            int soMon = 150;
            for (int i = 0; i < soMon; i++) {
                kho.themHocPhan(new HocPhan("HP" + i, "Hoc phan " + i, 3));
            }

            ExecutorService pool = Executors.newFixedThreadPool(6);
            try {
                List<Callable<Void>> tasks = new ArrayList<>();
                // Luồng đổi lớp liên tục giữa K21A và K21B
                tasks.add(() -> {
                    for (int i = 0; i < 200; i++) {
                        String lop = (i % 2 == 0) ? "K21A" : "K21B";
                        kho.themSinhVien(new SinhVien("SV01", "Nguyen Van An", lop));
                    }
                    return null;
                });
                // Các luồng nhập điểm và đọc điểm song song
                for (int i = 0; i < soMon; i++) {
                    int idx = i;
                    tasks.add(() -> {
                        kho.nhapDiem(new Diem("SV01", "HP" + idx, "2025-1", 8, 8, 8));
                        kho.layDiemCuaSinhVien("SV01");
                        return null;
                    });
                }
                List<Future<Void>> futures = pool.invokeAll(tasks);
                for (Future<Void> f : futures) {
                    f.get();
                }
            } catch (Exception e) {
                throw new AssertionError("Lỗi đồng thời khi đổi lớp + nhập điểm: " + e.getMessage(), e);
            } finally {
                pool.shutdown();
            }
            TestHelper.assertEquals(soMon, kho.layDiemCuaSinhVien("SV01").size(),
                    "SV01 phải lưu đủ toàn bộ " + soMon + " điểm dù đổi lớp song song");
        });

        TestHelper.chayTest("Loi #2: Client phat hien dung khi server ngat ket noi giua chung chua gui <<END>>", () -> {
            try (ServerSocket fakeServer = new ServerSocket(0)) {
                int port = fakeServer.getLocalPort();
                Thread t = new Thread(() -> {
                    try (Socket s = fakeServer.accept();
                         PrintWriter out = new PrintWriter(
                                 new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {
                        // Gửi 1 dòng rồi đóng kết nối ngay, KHÔNG gửi <<END>>
                        out.println("OK|Tin nhan chua hoan tat");
                    } catch (IOException ignored) {
                    }
                });
                t.start();

                BufferedReader reader = new BufferedReader(new StringReader("TOP\n"));
                ByteArrayOutputStream bufferOut = new ByteArrayOutputStream();
                PrintStream out = new PrintStream(bufferOut, true, StandardCharsets.UTF_8);

                new MayKhachGiangVien("localhost", port).chayPhien(reader, out);
                t.join(2000);

                String manHinh = bufferOut.toString(StandardCharsets.UTF_8);
                TestHelper.assertFalse(manHinh.contains("Lệnh > "),
                        "Server ngắt giữa chừng trước <<END>> thì client không được in dấu nhắc nhập lệnh tiếp: " + manHinh);
                TestHelper.assertTrue(manHinh.contains("đóng kết nối") || manHinh.contains("ngắt kết nối"),
                        "Client phải thông báo server đã đóng kết nối");
            } catch (Exception e) {
                throw new AssertionError("Lỗi trong test ngắt kết nối giữa chừng: " + e.getMessage(), e);
            }
        });

        TestHelper.chayTest("Loi #3: XuLyKetNoiClient tu dong dong khi client treo qua thoi gian cho (setSoTimeout)", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn11-timeout-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
                LuuTruTepService luuTru = new LuuTruTepService(tam);

                try (MayChuDiem server = new MayChuDiem(0, 2, kho, luuTru, 500, 150)) {
                    server.khoiDongKhongChan();
                    int port = server.getCongThucTe();

                    // Mở 1 kết nối treo không gửi gì quá 150ms
                    try (Socket clientTreo = new Socket("localhost", port);
                         BufferedReader in = new BufferedReader(
                                 new InputStreamReader(clientTreo.getInputStream(), StandardCharsets.UTF_8))) {
                        // Đọc lời chào
                        while (true) {
                            String line = in.readLine();
                            if (line == null || MayChuDiem.DAU_KET_THUC.equals(line)) {
                                break;
                            }
                        }
                        Thread.sleep(280);
                        // Sau timeout, server phải gửi thông báo timeout hoặc đóng luồng (readLine -> null)
                        String sauTimeout = in.readLine();
                        while (sauTimeout != null && !MayChuDiem.DAU_KET_THUC.equals(sauTimeout)) {
                            sauTimeout = in.readLine();
                        }
                        if (sauTimeout != null) {
                            sauTimeout = in.readLine();
                        }
                        TestHelper.assertEquals(null, sauTimeout,
                                "Sau khi quá thời gian chờ, server phải đóng socket client treo");
                    }
                }
            } catch (Exception e) {
                throw new AssertionError("Lỗi trong test timeout socket: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Loi #4: Doc CSV khong bo sot dong 1 neu thieu header va ho tro gia tri ngoac kep", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn11-csv-parse-");
                // Tạo tệp sinhvien.csv không có header và có ngoặc kép bao tên
                Files.writeString(tam.resolve("sinhvien.csv"),
                        "\"SV01\",\"Nguyễn Văn An\",\"K21A\"\n\"SV02\",\"Trần Thị Bình\",\"K21B\"\n",
                        StandardCharsets.UTF_8);
                Files.writeString(tam.resolve("hocphan.csv"),
                        "IT101,\"Java Nâng Cao\",3\n",
                        StandardCharsets.UTF_8);

                LuuTruTepService luuTru = new LuuTruTepService(tam);
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                TestHelper.assertTrue(luuTru.napDuLieu(kho), "Phải nạp được dữ liệu từ tệp");
                TestHelper.assertEquals(2, kho.layTatCaSinhVien().size(),
                        "Không có header thì dòng 1 vẫn phải được đọc đủ (2 SV)");
                TestHelper.assertEquals("Nguyễn Văn An", kho.laySinhVienBatBuoc("SV01").hoTen(),
                        "Phải bóc đúng dấu ngoặc kép bao giá trị CSV");
                TestHelper.assertEquals(1, kho.layTatCaHocPhan().size(),
                        "Không có header ở hocphan.csv thì dòng 1 vẫn phải được đọc đủ");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test đọc CSV: " + e.getMessage(), e);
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

    public static void main(String[] args) {
        TestHelper.reset();
        chayTatCa();
        TestHelper.ketThucNhom("CN11SuaLoiTest");
    }
}
