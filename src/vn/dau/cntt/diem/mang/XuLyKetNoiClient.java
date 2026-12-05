package vn.dau.cntt.diem.mang;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Tác vụ Runnable xử lý một kết nối Socket TCP của giảng viên trong bể luồng máy chủ.
 */
public class XuLyKetNoiClient implements Runnable {

    public static final int THOI_GIAN_CHO_MAC_DINH_MS = 300_000;

    private final Socket socket;
    private final BoXuLyLenh boXuLyLenh;
    private final int thoiGianChoMs;

    public XuLyKetNoiClient(Socket socket, BoXuLyLenh boXuLyLenh) {
        this(socket, boXuLyLenh, THOI_GIAN_CHO_MAC_DINH_MS);
    }

    public XuLyKetNoiClient(Socket socket, BoXuLyLenh boXuLyLenh, int thoiGianChoMs) {
        this.socket = socket;
        this.boXuLyLenh = boXuLyLenh;
        this.thoiGianChoMs = thoiGianChoMs;
    }

    @Override
    public void run() {
        String diaChi = socket.getRemoteSocketAddress() == null
                ? "unknown"
                : socket.getRemoteSocketAddress().toString();
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

            if (thoiGianChoMs > 0) {
                s.setSoTimeout(thoiGianChoMs);
            }

            guiPhanHoi(out, List.of(
                    "OK|Kết nối thành công tới Máy chủ Quản lý Điểm Khoa (TCP).",
                    "Gõ HELP để xem danh sách lệnh (NHAP, THEM, XEM, TOP, THONGKE, CSV, THOAT)."));

            String dong;
            while ((dong = in.readLine()) != null) {
                BoXuLyLenh.KetQuaLenh ketQua = boXuLyLenh.xuLy(dong);
                guiPhanHoi(out, ketQua.cacDong());
                if (ketQua.dongKetNoi()) {
                    break;
                }
            }
        } catch (SocketTimeoutException e) {
            System.err.println("[MayChu] Đóng kết nối client " + diaChi + " do quá thời gian chờ không hoạt động.");
        } catch (IOException e) {
            System.err.println("[MayChu] Kết nối client " + diaChi + " đã đóng: " + e.getMessage());
        }
    }

    private void guiPhanHoi(PrintWriter out, List<String> cacDong) {
        for (String dong : cacDong) {
            out.println(dong);
        }
        out.println(MayChuDiem.DAU_KET_THUC);
    }
}
