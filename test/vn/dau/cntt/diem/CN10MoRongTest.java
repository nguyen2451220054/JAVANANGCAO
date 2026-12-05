package vn.dau.cntt.diem;

import vn.dau.cntt.diem.luutru.KhoDuLieuDiem;
import vn.dau.cntt.diem.luutru.LuuTruTepService;
import vn.dau.cntt.diem.mang.BoXuLyLenh;
import vn.dau.cntt.diem.mang.MayChuDiem;
import vn.dau.cntt.diem.model.Diem;
import vn.dau.cntt.diem.model.HocLuc;
import vn.dau.cntt.diem.model.HocPhan;
import vn.dau.cntt.diem.model.KhongTimThayException;
import vn.dau.cntt.diem.model.SinhVien;
import vn.dau.cntt.diem.nghiepvu.NghiepVuDiem;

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
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Kiểm thử các chức năng mở rộng tùy chọn: THEM SV/HP, THONGKE xếp loại và CSV theo lớp.
 */
public final class CN10MoRongTest {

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
        System.out.println("--- Chạy CN10MoRongTest ---");

        TestHelper.chayTest("Thong ke so luong sinh vien theo tung bac HocLuc", () -> {
            KhoDuLieuDiem kho = new KhoDuLieuDiem();
            kho.themHocPhan(new HocPhan("IT101", "Java", 3));
            kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
            kho.themSinhVien(new SinhVien("SV02", "Binh", "K21A"));
            kho.themSinhVien(new SinhVien("SV03", "Cuong", "K21B"));
            kho.themSinhVien(new SinhVien("SV04", "Dung", "K21B"));

            kho.nhapDiem(new Diem("SV01", "IT101", "2025-1", 9, 9, 9)); // GIOI
            kho.nhapDiem(new Diem("SV02", "IT101", "2025-1", 7, 7, 7)); // KHA
            kho.nhapDiem(new Diem("SV03", "IT101", "2025-1", 5.5, 5.5, 5.5)); // TRUNG_BINH
            // SV04 chưa có điểm -> 0.0 -> YEU

            NghiepVuDiem nv = new NghiepVuDiem(kho);
            Map<HocLuc, Long> tk = nv.thongKeXepLoai();
            TestHelper.assertEquals(1L, tk.get(HocLuc.GIOI), "Có 1 SV Giỏi");
            TestHelper.assertEquals(1L, tk.get(HocLuc.KHA), "Có 1 SV Khá");
            TestHelper.assertEquals(1L, tk.get(HocLuc.TRUNG_BINH), "Có 1 SV Trung bình");
            TestHelper.assertEquals(1L, tk.get(HocLuc.YEU), "Có 1 SV Yếu");
        });

        TestHelper.chayTest("Lenh THEM SV, THEM HP (ho tro ten trong ngoac kep) va THONGKE qua BoXuLyLenh", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn10-them-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                NghiepVuDiem nv = new NghiepVuDiem(kho);
                LuuTruTepService luuTru = new LuuTruTepService(tam);
                BoXuLyLenh boXuLy = new BoXuLyLenh(kho, nv, luuTru);

                BoXuLyLenh.KetQuaLenh kqSV = boXuLy.xuLy("THEM SV SV08 \"Nguyễn Thị Lan\" K21C");
                TestHelper.assertTrue(kqSV.cacDong().get(0).startsWith("OK|"), "THEM SV phải trả OK|");
                TestHelper.assertEquals("Nguyễn Thị Lan", kho.laySinhVienBatBuoc("SV08").hoTen(),
                        "Họ tên có dấu cách trong ngoặc kép phải lưu đúng");

                BoXuLyLenh.KetQuaLenh kqHP = boXuLy.xuLy("THEM HP IT104 \"Mạng máy tính\" 3");
                TestHelper.assertTrue(kqHP.cacDong().get(0).startsWith("OK|"), "THEM HP phải trả OK|");
                TestHelper.assertEquals(3, kho.layHocPhanBatBuoc("IT104").soTinChi(), "Số tín chỉ IT104 = 3");

                BoXuLyLenh.KetQuaLenh kqNhap = boXuLy.xuLy("NHAP SV08 IT104 2025-1 8.5 8.5 8.5");
                TestHelper.assertTrue(kqNhap.cacDong().get(0).startsWith("OK|"), "Nhập điểm cho SV & HP mới thêm phải OK|");

                String tk = String.join("\n", boXuLy.xuLy("THONGKE").cacDong());
                TestHelper.assertTrue(tk.contains("Giỏi") && tk.contains("1"), "THONGKE phải hiển thị 1 Giỏi");
                String stats = String.join("\n", boXuLy.xuLy("STATS").cacDong());
                TestHelper.assertEquals(tk, stats, "STATS phải trả về kết quả giống THONGKE");

                String topDefault = String.join("\n", boXuLy.xuLy("TOP").cacDong());
                String topAll = String.join("\n", boXuLy.xuLy("TOP ALL").cacDong());
                TestHelper.assertEquals(topDefault, topAll, "TOP ALL phải trả về kết quả giống TOP");

                // Kiểm tra lỗi đóng ngoặc kép và sai số tín chỉ
                TestHelper.assertTrue(boXuLy.xuLy("THEM SV SV09 \"Thieu ngoac K21C").cacDong().get(0).startsWith("ERR|"),
                        "Thiếu ngoặc kép đóng phải trả ERR|");
                TestHelper.assertTrue(boXuLy.xuLy("THEM HP IT105 \"Mon loi\" abc").cacDong().get(0).startsWith("ERR|"),
                        "Số tín chỉ không phải số phải trả ERR|");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test CN10: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Xuat CSV rieng theo tung lop va lenh CSV LOP <maLop>", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn10-csvlop-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
                kho.themSinhVien(new SinhVien("SV02", "Binh", "K21B"));
                kho.themHocPhan(new HocPhan("IT101", "Java", 3));
                kho.nhapDiem(new Diem("SV01", "IT101", "2025-1", 8, 8, 8));
                kho.nhapDiem(new Diem("SV02", "IT101", "2025-1", 7, 7, 7));

                NghiepVuDiem nv = new NghiepVuDiem(kho);
                LuuTruTepService luuTru = new LuuTruTepService(tam);

                final Path thuMucTam = tam;
                TestHelper.assertThrows(KhongTimThayException.class,
                        () -> {
                            try {
                                luuTru.xuatBangDiemCsvTheoLop(kho, nv, "K99Z", thuMucTam.resolve("k99z.csv"));
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        },
                        "Xuất CSV lớp không tồn tại phải báo KhongTimThayException");

                BoXuLyLenh boXuLy = new BoXuLyLenh(kho, nv, luuTru);
                BoXuLyLenh.KetQuaLenh kq = boXuLy.xuLy("CSV LOP K21A");
                TestHelper.assertTrue(kq.cacDong().get(0).startsWith("OK|"), "CSV LOP K21A phải trả OK|");

                Path csvLop = tam.resolve("bang-diem-K21A.csv");
                TestHelper.assertTrue(Files.exists(csvLop), "Phải tạo tệp bang-diem-K21A.csv");
                List<String> lines = Files.readAllLines(csvLop, StandardCharsets.UTF_8);
                TestHelper.assertEquals(2, lines.size(), "CSV lớp K21A chỉ có tiêu đề + 1 SV K21A");
                TestHelper.assertTrue(lines.get(1).contains("SV01") && !lines.get(1).contains("SV02"),
                        "CSV lớp K21A chỉ chứa SV01");
            } catch (IOException e) {
                throw new AssertionError("Lỗi IO trong test CSV lớp: " + e.getMessage(), e);
            } finally {
                if (tam != null) {
                    try {
                        xoaThuMuc(tam);
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        TestHelper.chayTest("Do thong luong da luong qua TCP (4 client, 200 lenh NHAP, 0 mat du lieu)", () -> {
            Path tam = null;
            try {
                tam = Files.createTempDirectory("cn10-bench-");
                KhoDuLieuDiem kho = new KhoDuLieuDiem();
                kho.themSinhVien(new SinhVien("SV01", "An", "K21A"));
                kho.themSinhVien(new SinhVien("SV02", "Binh", "K21B"));
                kho.themSinhVien(new SinhVien("SV03", "Cuong", "K21C"));
                kho.themSinhVien(new SinhVien("SV04", "Dung", "K21A"));
                int soClient = 4;
                int soLenhMoiClient = 50;
                for (int i = 0; i < soLenhMoiClient; i++) {
                    kho.themHocPhan(new HocPhan(String.format("HP%03d", i), "Hoc phan " + i, 3));
                }

                LuuTruTepService luuTru = new LuuTruTepService(tam);
                try (MayChuDiem server = new MayChuDiem(0, 8, kho, luuTru, 600)) {
                    server.khoiDongKhongChan();
                    int port = server.getCongThucTe();

                    ExecutorService pool = Executors.newFixedThreadPool(soClient);
                    try {
                        String[] maSvs = {"SV01", "SV02", "SV03", "SV04"};
                        List<Callable<Integer>> jobs = new ArrayList<>();
                        for (int c = 0; c < soClient; c++) {
                            final String maSV = maSvs[c];
                            jobs.add(() -> {
                                int ok = 0;
                                try (Socket s = new Socket("localhost", port);
                                     BufferedReader in = new BufferedReader(
                                             new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                                     PrintWriter out = new PrintWriter(
                                             new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {
                                    // Đọc lời chào ban đầu
                                    String line;
                                    while ((line = in.readLine()) != null && !MayChuDiem.DAU_KET_THUC.equals(line)) {
                                    }
                                    for (int r = 0; r < soLenhMoiClient; r++) {
                                        out.printf(Locale.US, "NHAP %s HP%03d 2025-1 8.0 8.5 9.0%n", maSV, r);
                                        String dongDau = null;
                                        while ((line = in.readLine()) != null) {
                                            if (MayChuDiem.DAU_KET_THUC.equals(line)) {
                                                break;
                                            }
                                            if (dongDau == null) {
                                                dongDau = line;
                                            }
                                        }
                                        if (dongDau != null && dongDau.startsWith("OK|")) {
                                            ok++;
                                        }
                                    }
                                    out.println("THOAT");
                                }
                                return ok;
                            });
                        }

                        long batDau = System.nanoTime();
                        List<Future<Integer>> results = pool.invokeAll(jobs);
                        long thoiGianMs = Math.max(1L, (System.nanoTime() - batDau) / 1_000_000L);

                        int tongOk = 0;
                        for (Future<Integer> f : results) {
                            tongOk += f.get();
                        }
                        int kyVong = soClient * soLenhMoiClient;
                        TestHelper.assertEquals(kyVong, tongOk, "Tất cả lệnh NHAP đồng thời phải thành công");

                        int tongBanGhi = kho.layTatCaSinhVien().stream()
                                .mapToInt(sv -> kho.layDiemCuaSinhVien(sv.maSV()).size())
                                .sum();
                        TestHelper.assertEquals(kyVong, tongBanGhi, "Không được mất bất kỳ bản ghi điểm nào");

                        double throughput = (tongOk * 1000.0) / thoiGianMs;
                        System.out.printf(Locale.US,
                                "  [Thong luong TCP] Clients=%d | TongReq=%d | ThoiGian=%d ms | %.1f req/s | Lost=0%n",
                                soClient, tongOk, thoiGianMs, throughput);
                    } finally {
                        pool.shutdown();
                    }
                }
            } catch (Exception e) {
                throw new AssertionError("Lỗi trong test thông lượng TCP: " + e.getMessage(), e);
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
        TestHelper.ketThucNhom("CN10MoRongTest");
    }
}
