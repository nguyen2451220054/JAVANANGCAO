package vn.dau.cntt.diem.nghiepvu;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.model.DuLieuKhongHopLeException;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dịch vụ chạy nền định kỳ sử dụng ScheduledExecutorService để tính lại GPA và lưu tệp.
 */
public class TacVuNenService implements AutoCloseable {

    public static final long CHU_KY_MAC_DINH_MS = 5000L;

    private final KhoDuLieuDiem kho;
    private final NghiepVuDiem nghiepVu;
    private final LuuTruTepService luuTru;
    private final AtomicInteger soLanChay = new AtomicInteger(0);

    private ScheduledExecutorService scheduler;
    private volatile boolean dangChay = false;

    public TacVuNenService(KhoDuLieuDiem kho, NghiepVuDiem nghiepVu, LuuTruTepService luuTru) {
        if (kho == null || nghiepVu == null || luuTru == null) {
            throw new DuLieuKhongHopLeException("Tham số khởi tạo TacVuNenService không được null");
        }
        this.kho = kho;
        this.nghiepVu = nghiepVu;
        this.luuTru = luuTru;
    }

    /**
     * Bắt đầu lịch chạy nền theo chu kỳ mili-giây.
     */
    public synchronized void batDau(long chuKyMs) {
        if (chuKyMs <= 0) {
            throw new DuLieuKhongHopLeException("Chu kỳ chạy nền phải lớn hơn 0 ms");
        }
        if (dangChay) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread t = new Thread(runnable, "tac-vu-nen-gpa");
            t.setDaemon(true);
            return t;
        });
        dangChay = true;
        scheduler.scheduleAtFixedRate(this::chayMotChuKyAnToan, chuKyMs, chuKyMs, TimeUnit.MILLISECONDS);
    }

    public synchronized void batDauMacDinh() {
        batDau(CHU_KY_MAC_DINH_MS);
    }

    /**
     * Thực hiện một chu kỳ: tính lại cache GPA toàn khoa và lưu dữ liệu ra tệp.
     */
    public void chayMotChuKy() throws IOException {
        nghiepVu.capNhatCacheGpa();
        luuTru.luuDuLieu(kho);
        soLanChay.incrementAndGet();
    }

    private void chayMotChuKyAnToan() {
        try {
            chayMotChuKy();
        } catch (Exception e) {
            // Không để ngoại lệ ném ra ngoài làm ScheduledExecutorService ngừng các lần chạy tiếp theo
            System.err.println("[TacVuNen] Lỗi trong chu kỳ nền: " + e.getMessage());
        }
    }

    /**
     * Dừng luồng nền an toàn và lưu dữ liệu lần cuối trước khi thoát.
     */
    public synchronized void dung() {
        if (!dangChay) {
            return;
        }
        dangChay = false;
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(3, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
            scheduler = null;
        }
        chayMotChuKyAnToan();
    }

    public boolean dangChay() {
        return dangChay;
    }

    public int getSoLanChay() {
        return soLanChay.get();
    }

    @Override
    public void close() {
        dung();
    }
}
