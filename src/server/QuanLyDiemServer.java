package server;

import exceptions.DiemKhongHopLeException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Multi-threaded TCP server accepting concurrent TeacherClient connections,
 * scheduling periodic GPA recomputation/CSV export, and dispatching protocol commands.
 */
public class QuanLyDiemServer {

    public static final int DEFAULT_PORT = 8888;
    public static final long DEFAULT_EXPORT_INTERVAL_SECONDS = 30L;

    private final int port;
    private final long exportIntervalSeconds;
    private final QuanLyDiemService service;
    private final ExecutorService clientPool;
    private final ScheduledExecutorService scheduler;
    private volatile boolean running;
    private ServerSocket serverSocket;

    public QuanLyDiemServer(int port, long exportIntervalSeconds, QuanLyDiemService service) {
        this.port = port;
        this.exportIntervalSeconds = exportIntervalSeconds;
        this.service = service;
        this.clientPool = Executors.newCachedThreadPool();
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length >= 1) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port argument, using default: " + DEFAULT_PORT);
            }
        }
        QuanLyDiemServer server = new QuanLyDiemServer(port, DEFAULT_EXPORT_INTERVAL_SECONDS, new QuanLyDiemService());
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start();
    }

    /**
     * Starts background scheduler and blocking TCP accept loop.
     */
    public void start() {
        running = true;
        scheduler.scheduleAtFixedRate(
                service::tinhLaiGpaVaLuuCSV,
                exportIntervalSeconds,
                exportIntervalSeconds,
                TimeUnit.SECONDS);

        try (ServerSocket ss = new ServerSocket(port)) {
            this.serverSocket = ss;
            System.out.println("=== QuanLyDiemServer listening on port " + port + " ===");
            while (running) {
                try {
                    Socket clientSocket = ss.accept();
                    clientPool.submit(new ClientHandler(clientSocket, service));
                } catch (IOException e) {
                    if (running) {
                        System.err.println("[Server] Accept error: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("[Server] Startup failed: " + e.getMessage());
            }
        } finally {
            stop();
        }
    }

    /**
     * Starts server accept loop on a background thread (useful for automated tests).
     */
    public Thread startAsync() throws InterruptedException {
        Thread serverThread = new Thread(this::start, "QuanLyDiemServer-Main");
        serverThread.setDaemon(true);
        serverThread.start();
        // Wait briefly until ServerSocket is bound
        for (int i = 0; i < 50 && (serverSocket == null || !serverSocket.isBound()); i++) {
            Thread.sleep(20);
        }
        return serverThread;
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        scheduler.shutdownNow();
        clientPool.shutdownNow();
        service.tinhLaiGpaVaLuuCSV();
    }

    public QuanLyDiemService getService() {
        return service;
    }

    /**
     * Handles one TCP client session line by line until disconnection.
     */
    static class ClientHandler implements Runnable {
        private final Socket socket;
        private final QuanLyDiemService service;

        public ClientHandler(Socket socket, QuanLyDiemService service) {
            this.socket = socket;
            this.service = service;
        }

        @Override
        public void run() {
            try (Socket s = this.socket;
                 BufferedReader in = new BufferedReader(
                         new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(
                         new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

                out.println("Ket noi thanh cong. Lenh: NHAP <maLop> <maSV> <maHP> <cc> <gk> <ck> <hocKy> | XEM <maSV> | TOP [maLop|ALL] | STATS | HELP");

                String line;
                while ((line = in.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty()) {
                        continue;
                    }
                    String response = processCommand(trimmed);
                    out.println(response);
                    out.println("EOF");
                }
            } catch (IOException e) {
                System.out.println("[Server] Client disconnected: " + e.getMessage());
            }
        }

        private String processCommand(String line) {
            String[] parts = line.split("\\s+");
            String cmd = parts[0].toUpperCase();

            try {
                return switch (cmd) {
                    case "NHAP" -> handleNhap(parts);
                    case "XEM" -> {
                        if (parts.length != 2) {
                            yield "Loi cu phap. Dung: XEM <maSV>";
                        }
                        yield service.xemSinhVien(parts[1]);
                    }
                    case "TOP" -> {
                        if (parts.length == 1 || (parts.length == 2 && parts[1].equalsIgnoreCase("ALL"))) {
                            yield service.top3MoiLop();
                        }
                        if (parts.length == 2) {
                            yield service.top3(parts[1]);
                        }
                        yield "Loi cu phap. Dung: TOP [maLop|ALL]";
                    }
                    case "STATS" -> service.thongKeKhoa();
                    case "HELP" -> "Lenh ho tro:\n"
                            + "  NHAP <maLop> <maSV> <maHP> <cc> <gk> <ck> <hocKy>\n"
                            + "  NHAP <maLop> <maSV> <maHP> <diemTK> <hocKy>\n"
                            + "  XEM <maSV>\n"
                            + "  TOP [maLop|ALL]\n"
                            + "  STATS";
                    default -> "Lenh khong duoc ho tro: " + cmd + " (go HELP de xem huong dan)";
                };
            } catch (DiemKhongHopLeException e) {
                return "LOI_NGHIEP_VU: " + e.getMessage();
            } catch (NumberFormatException e) {
                return "LOI_CU_PHAP: Gia tri diem phai la so thuc hop le.";
            } catch (Exception e) {
                return "LOI_HE_THONG: " + e.getMessage();
            }
        }

        private String handleNhap(String[] parts) throws DiemKhongHopLeException {
            if (parts.length == 8) {
                double cc = Double.parseDouble(parts[4]);
                double gk = Double.parseDouble(parts[5]);
                double ck = Double.parseDouble(parts[6]);
                return service.nhapDiem(parts[1], parts[2], parts[3], cc, gk, ck, parts[7]);
            }
            if (parts.length == 6) {
                // Shorthand syntax: single final score applied equally to all components
                double diem = Double.parseDouble(parts[4]);
                return service.nhapDiem(parts[1], parts[2], parts[3], diem, diem, diem, parts[5]);
            }
            return "Loi cu phap. Dung: NHAP <maLop> <maSV> <maHP> <cc> <gk> <ck> <hocKy>";
        }
    }
}
