package vn.dau.cntt.diem.mang;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;
import vn.dau.cntt.diem.nghiepvu.TacVuNenService;

import java.io.IOException;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Máy chủ TCP đa luồng phục vụ nhiều giảng viên nhập điểm, tra cứu và thống kê
 * đồng thời.
 */
public class MayChuDiem implements AutoCloseable {

    public static final int CONG_MAC_DINH = 5000;
    public static final int SO_LUONG_MAC_DINH = 20;
    public static final String DAU_KET_THUC = "<<END>>";

    private final int cong;
    private final int soLuongLuong;
    private final KhoDuLieuDiem kho;
    private final NghiepVuDiem nghiepVu;
    @SuppressWarnings("unused")
    private final LuuTruTepService luuTru;
    private final TacVuNenService tacVuNen;
    private final BoXuLyLenh boXuLyLenh;
    private final long chuKyNenMs;
    private final int thoiGianChoClientMs;

    private ServerSocket serverSocket;
    private ExecutorService pool;
    private Thread luongAccept;
    private volatile boolean dangChay = false;

    public MayChuDiem(int cong, Path thuMucDuLieu) {
        this(cong, SO_LUONG_MAC_DINH, new KhoDuLieuDiem(),
                new LuuTruTepService(thuMucDuLieu), TacVuNenService.CHU_KY_MAC_DINH_MS,
                XuLyKetNoiClient.THOI_GIAN_CHO_MAC_DINH_MS);
    }

    public MayChuDiem(
            int cong,
            int soLuongLuong,
            KhoDuLieuDiem kho,
            LuuTruTepService luuTru,
            long chuKyNenMs) {
        this(cong, soLuongLuong, kho, luuTru, chuKyNenMs, XuLyKetNoiClient.THOI_GIAN_CHO_MAC_DINH_MS);
    }

    public MayChuDiem(
            int cong,
            int soLuongLuong,
            KhoDuLieuDiem kho,
            LuuTruTepService luuTru,
            long chuKyNenMs,
            int thoiGianChoClientMs) {
        if (cong < 0 || cong > 65535) {
            throw new DuLieuKhongHopLeException("Cổng TCP phải nằm trong [0, 65535]");
        }
        if (soLuongLuong <= 0 || chuKyNenMs <= 0) {
            throw new DuLieuKhongHopLeException("Số luồng và chu kỳ nền phải lớn hơn 0");
        }
        if (thoiGianChoClientMs < 0) {
            throw new DuLieuKhongHopLeException("Thời gian chờ client không được âm");
        }
        if (kho == null || luuTru == null) {
            throw new DuLieuKhongHopLeException("Kho và dịch vụ lưu tệp không được null");
        }
        this.cong = cong;
        this.soLuongLuong = soLuongLuong;
        this.kho = kho;
        this.luuTru = luuTru;
        this.chuKyNenMs = chuKyNenMs;
        this.thoiGianChoClientMs = thoiGianChoClientMs;
        this.nghiepVu = new NghiepVuDiem(kho);
        this.tacVuNen = new TacVuNenService(kho, nghiepVu, luuTru);
        this.boXuLyLenh = new BoXuLyLenh(kho, nghiepVu, luuTru);
    }

    /**
     * Khởi động máy chủ ở chế độ không chặn (mở luồng riêng chạy accept), thuận
     * tiện cho kiểm thử.
     */
    public synchronized void khoiDongKhongChan() throws IOException {
        if (dangChay) {
            return;
        }
        serverSocket = new ServerSocket(cong);
        pool = Executors.newFixedThreadPool(soLuongLuong);
        dangChay = true;
        tacVuNen.batDau(chuKyNenMs);

        luongAccept = new Thread(this::vongLapAccept, "may-chu-accept");
        luongAccept.start();
    }

    /**
     * Khởi động máy chủ và lắng nghe kết nối trên luồng hiện tại (dùng cho main).
     */
    public void khoiDong() throws IOException {
        synchronized (this) {
            if (dangChay) {
                return;
            }
            serverSocket = new ServerSocket(cong);
            pool = Executors.newFixedThreadPool(soLuongLuong);
            dangChay = true;
            tacVuNen.batDau(chuKyNenMs);
        }
        System.out.println("Máy chủ Quản lý Điểm Khoa đang lắng nghe tại cổng " + getCongThucTe() + "...");
        vongLapAccept();
    }

    private void vongLapAccept() {
        while (dangChay) {
            try {
                Socket client = serverSocket.accept();
                if (dangChay && pool != null && !pool.isShutdown()) {
                    pool.submit(new XuLyKetNoiClient(client, boXuLyLenh, thoiGianChoClientMs));
                } else {
                    client.close();
                }
            } catch (SocketException e) {
                if (!dangChay) {
                    break;
                }
                System.err.println("[MayChu] Lỗi socket accept: " + e.getMessage());
            } catch (IOException e) {
                if (dangChay) {
                    System.err.println("[MayChu] Lỗi IO khi nhận kết nối: " + e.getMessage());
                }
            }
        }
    }

    public int getCongThucTe() {
        return serverSocket == null ? cong : serverSocket.getLocalPort();
    }

    public KhoDuLieuDiem getKho() {
        return kho;
    }

    public NghiepVuDiem getNghiepVu() {
        return nghiepVu;
    }

    /**
     * Dừng máy chủ, đóng Socket, dừng bể luồng và lưu dữ liệu lần cuối.
     */
    public synchronized void dung() {
        if (!dangChay) {
            return;
        }
        dangChay = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        if (pool != null) {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(3, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                }
            } catch (InterruptedException e) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        tacVuNen.dung();
    }

    @Override
    public void close() {
        dung();
    }

    /**
     * Nạp dữ liệu từ thư mục data; nếu chưa có tệp thì khởi tạo dữ liệu mẫu sẵn
     * sàng demo.
     */
    public static void napHoacTaoDuLieuMau(KhoDuLieuDiem kho, LuuTruTepService luuTru) throws IOException {
        if (luuTru.napDuLieu(kho)) {
            return;
        }
        kho.themHocPhan(new HocPhan("IT101", "Lập trình Java Nâng cao", 3));
        kho.themHocPhan(new HocPhan("IT102", "Cấu trúc dữ liệu và Giải thuật", 3));
        kho.themHocPhan(new HocPhan("IT103", "Cơ sở dữ liệu", 2));

        kho.themSinhVien(new SinhVien("SV01", "Nguyễn Văn An", "K21A"));
        kho.themSinhVien(new SinhVien("SV02", "Trần Thị Bình", "K21A"));
        kho.themSinhVien(new SinhVien("SV03", "Lê Hoàng Cường", "K21A"));
        kho.themSinhVien(new SinhVien("SV04", "Phạm Minh Dũng", "K21A"));

        kho.themSinhVien(new SinhVien("SV05", "Võ Thị Em", "K21B"));
        kho.themSinhVien(new SinhVien("SV06", "Đặng Quốc Khánh", "K21B"));
        kho.themSinhVien(new SinhVien("SV07", "Hoàng Lan Anh", "K21B"));

        kho.nhapDiem(new Diem("SV01", "IT101", "2024-1", 9.0, 8.5, 9.0));
        kho.nhapDiem(new Diem("SV01", "IT102", "2024-2", 8.5, 9.0, 9.0));
        kho.nhapDiem(new Diem("SV02", "IT101", "2024-1", 8.0, 7.5, 8.0));
        kho.nhapDiem(new Diem("SV03", "IT101", "2024-1", 4.0, 4.5, 4.0));
        kho.nhapDiem(new Diem("SV03", "IT102", "2024-2", 4.5, 4.0, 4.5)); // 2 kỳ liên tiếp < 5.0 -> Cảnh báo học vụ
        kho.nhapDiem(new Diem("SV04", "IT103", "2024-1", 7.0, 7.0, 7.5));

        kho.nhapDiem(new Diem("SV05", "IT101", "2024-1", 9.5, 9.0, 9.5));
        kho.nhapDiem(new Diem("SV06", "IT102", "2024-1", 7.5, 8.0, 7.5));
        kho.nhapDiem(new Diem("SV07", "IT103", "2024-1", 6.0, 6.5, 6.5));

        luuTru.luuDuLieu(kho);
    }

    public static void main(String[] args) throws IOException {
        Path thuMucData = Path.of("data");
        KhoDuLieuDiem kho = new KhoDuLieuDiem();
        LuuTruTepService luuTru = new LuuTruTepService(thuMucData);
        napHoacTaoDuLieuMau(kho, luuTru);

        if (args.length >= 1 && "--khoi-tao-data".equalsIgnoreCase(args[0])) {
            NghiepVuDiem nv = new NghiepVuDiem(kho);
            Path csv = luuTru.xuatBangDiemCsv(kho, nv, thuMucData.resolve("bang-diem.csv"));
            System.out.println("Đã khởi tạo dữ liệu mẫu tại: " + thuMucData.toAbsolutePath());
            System.out.println("Đã xuất bảng điểm CSV tại: " + csv);
            return;
        }

        int port = CONG_MAC_DINH;
        if (args.length >= 1) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Cổng không hợp lệ: " + args[0] + ". Sử dụng cổng mặc định " + CONG_MAC_DINH);
                port = CONG_MAC_DINH;
            }
        }

        MayChuDiem server = new MayChuDiem(
                port, SO_LUONG_MAC_DINH, kho, luuTru, TacVuNenService.CHU_KY_MAC_DINH_MS,
                XuLyKetNoiClient.THOI_GIAN_CHO_MAC_DINH_MS);
        Runtime.getRuntime().addShutdownHook(new Thread(server::dung, "may-chu-shutdown"));
        try {
            server.khoiDong();
        } catch (BindException e) {
            System.err.println("Lỗi: Cổng " + port + " đã được sử dụng bởi chương trình khác. "
                    + "Hãy tắt tiến trình cũ hoặc truyền cổng khác (ví dụ: chay-server.bat 5001).");
            server.dung();
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Lỗi khởi động máy chủ tại cổng " + port + ": " + e.getMessage());
            server.dung();
            System.exit(1);
        }
    }
}
