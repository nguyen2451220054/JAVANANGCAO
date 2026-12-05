package vn.dau.cntt.diem.giaodien;

import vn.dau.cntt.diem.mang.MayChuDiem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.KiemTraDuLieu;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Ứng dụng Console (Client TCP) cho giảng viên kết nối tới máy chủ nhập và tra cứu điểm.
 */
public class MayKhachGiangVien {

    private final String host;
    private final int port;

    public MayKhachGiangVien(String host, int port) {
        this.host = KiemTraDuLieu.chuanHoaChuoi(host, "Địa chỉ máy chủ");
        if (port <= 0 || port > 65535) {
            throw new DuLieuKhongHopLeException("Cổng kết nối phải nằm trong [1, 65535]");
        }
        this.port = port;
    }

    /**
     * Chạy một phiên tương tác với máy chủ (tách luồng vào/ra để dễ kiểm thử tự động).
     */
    public void chayPhien(BufferedReader banPhim, PrintStream manHinh) {
        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            if (!docVaInPhanHoi(in, manHinh)) {
                manHinh.println("Máy chủ đã đóng kết nối.");
                return;
            }

            while (true) {
                manHinh.print("Lệnh > ");
                manHinh.flush();
                String dongNhap = banPhim.readLine();
                if (dongNhap == null) {
                    break;
                }
                String lenh = dongNhap.strip();
                if (lenh.isEmpty()) {
                    continue;
                }

                out.println(lenh);
                boolean conKetNoi = docVaInPhanHoi(in, manHinh);
                String tuKhoa = lenh.split("\\s+")[0].toUpperCase(Locale.ROOT);
                if (!conKetNoi) {
                    manHinh.println("Máy chủ đã đóng kết nối.");
                    break;
                }
                if ("THOAT".equals(tuKhoa) || "QUIT".equals(tuKhoa) || "EXIT".equals(tuKhoa)) {
                    break;
                }
            }
        } catch (IOException e) {
            manHinh.println("Không thể kết nối hoặc mất kết nối tới máy chủ ("
                    + host + ":" + port + "): " + e.getMessage());
        }
    }

    private boolean docVaInPhanHoi(BufferedReader in, PrintStream manHinh) throws IOException {
        String dong;
        while ((dong = in.readLine()) != null) {
            if (MayChuDiem.DAU_KET_THUC.equals(dong)) {
                return true;
            }
            manHinh.println(dong);
        }
        return false;
    }

    public static void main(String[] args) {
        String host = args.length >= 1 ? args[0] : "localhost";
        int port = MayChuDiem.CONG_MAC_DINH;
        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Cổng không hợp lệ: " + args[1] + ". Sử dụng cổng mặc định " + MayChuDiem.CONG_MAC_DINH);
            }
        }

        PrintStream outUtf8 = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        BufferedReader banPhim = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        new MayKhachGiangVien(host, port).chayPhien(banPhim, outUtf8);
    }
}
