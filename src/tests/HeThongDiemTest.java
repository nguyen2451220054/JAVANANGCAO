package tests;

import exceptions.DiemKhongHopLeException;
import models.Diem;
import models.XepLoai;
import server.QuanLyDiemServer;
import server.QuanLyDiemService;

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
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Automated verification suite and multi-client TCP concurrency benchmark
 * for the DE02 Grade Management System.
 */
public class HeThongDiemTest {

    public static void main(String[] args) throws Exception {
        System.out.println("=== RUNNING DE02 AUTOMATED TESTS & CONCURRENCY BENCHMARK ===");
        testValidationAndModels();
        testAcademicWarningAndGrouping();
        testTcpProtocolEndToEnd();
        runConcurrencyBenchmark();
        System.out.println("=== ALL TESTS PASSED SUCCESSFULLY ===");
    }

    private static void testValidationAndModels() throws Exception {
        Diem d = Diem.create("AJP201", 9.0, 8.0, 9.0, "2025-1");
        assertApprox(d.diemTongKet(), 8.7, 1e-6, "Weighted final score 0.1*9 + 0.3*8 + 0.6*9 = 8.7");

        // Verify switch expression boundaries without rounding bugs
        assertEquals(XepLoai.YEU, XepLoai.fromGPA(4.99), "4.99 must be YEU");
        assertEquals(XepLoai.TRUNG_BINH, XepLoai.fromGPA(5.00), "5.00 must be TRUNG_BINH");
        assertEquals(XepLoai.TRUNG_BINH, XepLoai.fromGPA(6.99), "6.99 must be TRUNG_BINH");
        assertEquals(XepLoai.KHA, XepLoai.fromGPA(7.99), "7.99 must be KHA");
        assertEquals(XepLoai.GIOI, XepLoai.fromGPA(8.00), "8.00 must be GIOI");
        assertEquals(XepLoai.XUAT_SAC, XepLoai.fromGPA(9.00), "9.00 must be XUAT_SAC");

        // Verify custom exception on invalid score
        boolean threw = false;
        try {
            Diem.create("AJP201", 11.0, 8.0, 8.0, "2025-1");
        } catch (DiemKhongHopLeException e) {
            threw = true;
        }
        assertTrue(threw, "Diem.create must throw DiemKhongHopLeException for score > 10");
        System.out.println("[PASS] testValidationAndModels");
    }

    private static void testAcademicWarningAndGrouping() throws Exception {
        Path tempDir = Files.createTempDirectory("de02_unit_");
        QuanLyDiemService service = new QuanLyDiemService(
                tempDir.resolve("bangdiem.csv"),
                tempDir.resolve("diem_thanhphan.csv"));

        // SV04 starts with 2025-1 (3.25) and 2025-2 (3.35) -> should trigger Optional warning
        Optional<String> warnSv04 = service.canhBaoHocVu("SV04");
        assertTrue(warnSv04.isPresent(), "SV04 must have academic warning");

        // SV01 starts with >= 8.0 -> no academic warning
        Optional<String> warnSv01 = service.canhBaoHocVu("SV01");
        assertTrue(warnSv01.isEmpty(), "SV01 must NOT have academic warning");

        // Class mismatch must throw DiemKhongHopLeException
        boolean mismatchThrew = false;
        try {
            service.nhapDiem("L02", "SV01", "NET101", 8.0, 8.0, 8.0, "2025-2");
        } catch (DiemKhongHopLeException e) {
            mismatchThrew = true;
        }
        assertTrue(mismatchThrew, "Class mismatch must throw DiemKhongHopLeException");

        // Verify groupingBy TOP 3 per class includes all 3 classes
        String topAll = service.top3MoiLop();
        assertTrue(topAll.contains("TOP 3 Lop L01"), "TOP ALL contains L01");
        assertTrue(topAll.contains("TOP 3 Lop L02"), "TOP ALL contains L02");
        assertTrue(topAll.contains("TOP 3 Lop L03"), "TOP ALL contains L03");

        // Verify CSV export
        service.tinhLaiGpaVaLuuCSV();
        assertTrue(Files.exists(tempDir.resolve("bangdiem.csv")), "Summary CSV must be generated");
        System.out.println("[PASS] testAcademicWarningAndGrouping");
    }

    private static void testTcpProtocolEndToEnd() throws Exception {
        Path tempDir = Files.createTempDirectory("de02_tcp_");
        QuanLyDiemService service = new QuanLyDiemService(
                tempDir.resolve("bangdiem.csv"),
                tempDir.resolve("diem_thanhphan.csv"));
        int port = 18888;
        QuanLyDiemServer server = new QuanLyDiemServer(port, 5, service);
        server.startAsync();

        try (Socket socket = new Socket("localhost", port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            String greeting = in.readLine();
            assertTrue(greeting != null && greeting.contains("NHAP"), "Server sends greeting");

            String resp1 = sendCommand(in, out, "NHAP L01 SV02 NET201 9.0 9.0 9.5 2025-2");
            assertTrue(resp1.startsWith("OK:"), "Valid NHAP succeeds: " + resp1);

            String resp2 = sendCommand(in, out, "NHAP L01 SV02 NET201 -1 8 8 2025-2");
            assertTrue(resp2.startsWith("LOI_NGHIEP_VU:"), "Invalid score triggers custom exception message: " + resp2);

            String resp3 = sendCommand(in, out, "XEM SV04");
            assertTrue(resp3.contains("Canh bao hoc vu"), "XEM displays Optional academic warning: " + resp3);

            String resp4 = sendCommand(in, out, "TOP ALL");
            assertTrue(resp4.contains("TOP 3 Lop L01") && resp4.contains("TOP 3 Lop L03"), "TOP ALL works");

            String resp5 = sendCommand(in, out, "STATS");
            assertTrue(resp5.contains("Lop L01") && resp5.contains("Phan bo xep loai"), "STATS includes class averages and standing distribution");

            String resp6 = sendCommand(in, out, "THEM SV SV99 \"Pham Tran Thao Nguyen\" L01");
            assertTrue(resp6.startsWith("OK:"), "THEM SV adds student with quoted full name: " + resp6);

            String resp7 = sendCommand(in, out, "CSV");
            assertTrue(resp7.startsWith("OK:"), "CSV command exports immediately: " + resp7);
        } finally {
            server.stop();
        }
        System.out.println("[PASS] testTcpProtocolEndToEnd");
    }

    private static void runConcurrencyBenchmark() throws Exception {
        System.out.println("\n--- Concurrency Benchmark (Per-Class ReentrantLock over TCP) ---");
        int[] threadCounts = {1, 2, 4, 8};
        int requestsPerClient = 100;

        for (int numClients : threadCounts) {
            Path tempDir = Files.createTempDirectory("de02_bench_");
            QuanLyDiemService service = new QuanLyDiemService(
                    tempDir.resolve("bangdiem.csv"),
                    tempDir.resolve("diem_thanhphan.csv"));
            long initialCount = service.getTotalGradeCount();

            int port = 18890 + numClients;
            QuanLyDiemServer server = new QuanLyDiemServer(port, 60, service);
            server.startAsync();

            ExecutorService clientExec = Executors.newFixedThreadPool(numClients);
            List<Callable<Integer>> tasks = new ArrayList<>();
            String[] classes = {"L01", "L02", "L03"};
            String[] students = {"SV01", "SV05", "SV09"};

            for (int c = 0; c < numClients; c++) {
                final int clientIdx = c;
                tasks.add(() -> {
                    int okCount = 0;
                    String maLop = classes[clientIdx % classes.length];
                    String maSV = students[clientIdx % students.length];
                    try (Socket socket = new Socket("localhost", port);
                         BufferedReader in = new BufferedReader(
                                 new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                         PrintWriter out = new PrintWriter(
                                 new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
                        in.readLine(); // Read greeting
                        for (int r = 0; r < requestsPerClient; r++) {
                            String cmd = String.format(Locale.US,
                                    "NHAP %s %s HP%02d_%03d 8.0 8.5 9.0 2025-2",
                                    maLop, maSV, clientIdx, r);
                            String resp = sendCommand(in, out, cmd);
                            if (resp.startsWith("OK:")) {
                                okCount++;
                            }
                        }
                    }
                    return okCount;
                });
            }

            long t0 = System.nanoTime();
            List<Future<Integer>> futures = clientExec.invokeAll(tasks);
            int totalOk = 0;
            for (Future<Integer> f : futures) {
                totalOk += f.get();
            }
            long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
            clientExec.shutdown();

            long expectedTotal = initialCount + (long) numClients * requestsPerClient;
            long actualTotal = service.getTotalGradeCount();
            assertEquals(expectedTotal, actualTotal, "Zero lost updates under concurrent TCP NHAP");
            assertEquals((long) numClients * requestsPerClient, (long) totalOk, "All client requests succeeded");

            double throughput = (totalOk * 1000.0) / Math.max(1L, elapsedMs);
            System.out.printf(Locale.US,
                    "Clients=%d | TotalReq=%d | Elapsed=%d ms | Throughput=%.1f req/s | LostUpdates=0%n",
                    numClients, totalOk, elapsedMs, throughput);

            server.stop();
        }
    }

    private static String sendCommand(BufferedReader in, PrintWriter out, String command) throws IOException {
        out.println(command);
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = in.readLine()) != null) {
            if ("EOF".equals(line)) {
                break;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(line);
        }
        return sb.toString();
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertApprox(double actual, double expected, double eps, String msg) {
        if (Math.abs(actual - expected) > eps) {
            throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }
}
