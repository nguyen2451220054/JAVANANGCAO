package server;

import exceptions.DiemKhongHopLeException;
import models.Diem;
import models.SinhVien;
import models.XepLoai;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Core thread-safe service managing students, component grades, per-class locking,
 * Stream-based GPA/ranking analytics, academic warnings, and CSV persistence.
 */
public class QuanLyDiemService {

    private static final double WARNING_THRESHOLD = 4.0;
    private static final Pattern SEMESTER_PATTERN = Pattern.compile("(\\d+)");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Map<String, SinhVien> danhSachSV = new ConcurrentHashMap<>();
    private final Map<String, List<Diem>> bangDiem = new ConcurrentHashMap<>();
    private final Map<String, Double> gpaCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ReentrantLock> classLocks = new ConcurrentHashMap<>();
    private final AtomicLong totalWriteOps = new AtomicLong(0);

    private final Path summaryCsvPath;
    private final Path detailCsvPath;

    public QuanLyDiemService() {
        this(Path.of("bangdiem.csv"), Path.of("diem_thanhphan.csv"));
    }

    public QuanLyDiemService(Path summaryCsvPath, Path detailCsvPath) {
        this.summaryCsvPath = summaryCsvPath;
        this.detailCsvPath = detailCsvPath;
        khoiTaoDuLieuMau();
        napDuLieuTuCSV();
        recomputeAllGPA();
    }

    private void khoiTaoDuLieuMau() {
        // Seed 12 students across 3 classes (4 per class) so TOP 3 demonstrates filtering
        List<SinhVien> defaults = List.of(
                new SinhVien("SV01", "Nguyen Van An", "L01"),
                new SinhVien("SV02", "Tran Thi Binh", "L01"),
                new SinhVien("SV03", "Le Van Cuong", "L01"),
                new SinhVien("SV04", "Pham Minh Duc", "L01"),
                new SinhVien("SV05", "Hoang Thi Em", "L02"),
                new SinhVien("SV06", "Vu Quoc Phong", "L02"),
                new SinhVien("SV07", "Doan Thi Giang", "L02"),
                new SinhVien("SV08", "Bui Quang Huy", "L02"),
                new SinhVien("SV09", "Dang Thi Khanh", "L03"),
                new SinhVien("SV10", "Ngo Van Long", "L03"),
                new SinhVien("SV11", "Phan Thi Mai", "L03"),
                new SinhVien("SV12", "Trinh Xuan Nam", "L03")
        );
        for (SinhVien sv : defaults) {
            danhSachSV.put(sv.maSV(), sv);
            bangDiem.put(sv.maSV(), new CopyOnWriteArrayList<>());
        }

        // Seed realistic initial grades if no CSV detail file exists yet
        if (!Files.exists(detailCsvPath)) {
            seedGrade("SV01", new Diem("AJP201", 9.0, 8.5, 9.0, "2025-1"));
            seedGrade("SV01", new Diem("DBS201", 8.5, 8.0, 8.5, "2025-2"));
            seedGrade("SV02", new Diem("AJP201", 8.0, 7.5, 8.0, "2025-1"));
            seedGrade("SV03", new Diem("AJP201", 9.5, 9.0, 9.5, "2025-1"));
            // SV04 has two consecutive semesters below 4.0 to demonstrate Optional warning
            seedGrade("SV04", new Diem("MAT101", 4.0, 3.5, 3.0, "2025-1"));
            seedGrade("SV04", new Diem("PRG102", 3.5, 3.0, 3.5, "2025-2"));

            seedGrade("SV05", new Diem("AJP201", 8.5, 8.0, 8.5, "2025-1"));
            seedGrade("SV06", new Diem("AJP201", 7.0, 7.5, 7.0, "2025-1"));
            seedGrade("SV07", new Diem("AJP201", 9.0, 9.0, 8.5, "2025-1"));
            seedGrade("SV08", new Diem("AJP201", 6.0, 5.5, 6.0, "2025-1"));

            seedGrade("SV09", new Diem("AJP201", 8.0, 8.5, 8.0, "2025-1"));
            seedGrade("SV10", new Diem("AJP201", 7.5, 7.0, 7.5, "2025-1"));
            seedGrade("SV11", new Diem("AJP201", 9.0, 9.5, 9.0, "2025-1"));
            seedGrade("SV12", new Diem("AJP201", 5.5, 6.0, 5.5, "2025-1"));
        }
    }

    private void seedGrade(String maSV, Diem diem) {
        bangDiem.get(maSV).add(diem);
    }

    /**
     * Reloads previously persisted component grades from detail CSV if available.
     */
    private void napDuLieuTuCSV() {
        if (!Files.exists(detailCsvPath)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(detailCsvPath, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // Skip header
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] cols = line.split(",");
                if (cols.length >= 6) {
                    String maSV = cols[0].trim().toUpperCase();
                    if (danhSachSV.containsKey(maSV)) {
                        String maHP = cols[1].trim().toUpperCase();
                        double cc = Double.parseDouble(cols[2].trim());
                        double gk = Double.parseDouble(cols[3].trim());
                        double ck = Double.parseDouble(cols[4].trim());
                        String hocKy = cols[5].trim().toUpperCase();
                        bangDiem.get(maSV).add(new Diem(maHP, cc, gk, ck, hocKy));
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Warn] Could not reload detail CSV: " + e.getMessage());
        }
    }

    /**
     * Enters a grade entry for a student, protected by an exclusive per-class ReentrantLock.
     */
    public String nhapDiem(
            String maLop,
            String maSV,
            String maHP,
            double chuyenCan,
            double giuaKy,
            double cuoiKy,
            String hocKy) throws DiemKhongHopLeException {

        if (maLop == null || maLop.isBlank() || maSV == null || maSV.isBlank()) {
            throw new DiemKhongHopLeException("Ma lop va ma sinh vien khong duoc de trong.");
        }

        String lopKey = maLop.trim().toUpperCase();
        String svKey = maSV.trim().toUpperCase();

        SinhVien sv = danhSachSV.get(svKey);
        if (sv == null) {
            throw new DiemKhongHopLeException("Khong tim thay sinh vien co ma: " + svKey);
        }
        if (!sv.maLop().equals(lopKey)) {
            throw new DiemKhongHopLeException(
                    String.format("Sinh vien %s thuoc lop %s, khong thuoc lop %s.", svKey, sv.maLop(), lopKey));
        }

        // Validate component scores before acquiring lock
        Diem diemMoi = Diem.create(maHP, chuyenCan, giuaKy, cuoiKy, hocKy);

        // Acquire per-class lock so concurrent updates to different classes run in parallel
        ReentrantLock lock = classLocks.computeIfAbsent(lopKey, k -> new ReentrantLock());
        lock.lock();
        try {
            bangDiem.get(svKey).add(diemMoi);
            totalWriteOps.incrementAndGet();
            double updatedGpa = tinhGPA(svKey);
            gpaCache.put(svKey, updatedGpa);
            return String.format(Locale.US,
                    "OK: Da nhap %s cho %s (%s) [CC=%.1f, GK=%.1f, CK=%.1f -> TK=%.2f] | GPA moi: %.2f (%s)",
                    diemMoi.maHP(), sv.maSV(), sv.maLop(),
                    diemMoi.chuyenCan(), diemMoi.giuaKy(), diemMoi.cuoiKy(),
                    diemMoi.diemTongKet(), updatedGpa, XepLoai.fromGPA(updatedGpa).getLabel());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Computes student GPA using Collectors.averagingDouble over course final scores.
     */
    public double tinhGPA(String maSV) {
        List<Diem> diems = bangDiem.getOrDefault(maSV.trim().toUpperCase(), List.of());
        if (diems.isEmpty()) {
            return 0.0;
        }
        return diems.stream().collect(Collectors.averagingDouble(Diem::diemTongKet));
    }

    /**
     * Evaluates academic warning: returns Optional message if two most recent consecutive
     * semesters both have GPA below threshold (4.0).
     */
    public Optional<String> canhBaoHocVu(String maSV) {
        List<Diem> diems = bangDiem.getOrDefault(maSV.trim().toUpperCase(), List.of());
        if (diems.isEmpty()) {
            return Optional.empty();
        }

        // Group grades by semester and compute per-semester average
        Map<String, Double> gpaTheoKy = diems.stream()
                .collect(Collectors.groupingBy(
                        Diem::hocKy,
                        Collectors.averagingDouble(Diem::diemTongKet)));

        List<String> sortedSemesters = gpaTheoKy.keySet().stream()
                .sorted(QuanLyDiemService::compareSemestersDesc)
                .toList();

        if (sortedSemesters.size() >= 2) {
            double latest = gpaTheoKy.get(sortedSemesters.get(0));
            double previous = gpaTheoKy.get(sortedSemesters.get(1));
            if (latest < WARNING_THRESHOLD && previous < WARNING_THRESHOLD) {
                return Optional.of(String.format(Locale.US,
                        "Canh bao hoc vu: 2 ky lien tiep (%s: %.2f, %s: %.2f) duoi nguong %.1f",
                        sortedSemesters.get(1), previous,
                        sortedSemesters.get(0), latest,
                        WARNING_THRESHOLD));
            }
        }
        return Optional.empty();
    }

    private static int compareSemestersDesc(String s1, String s2) {
        List<Integer> n1 = extractNumbers(s1);
        List<Integer> n2 = extractNumbers(s2);
        int len = Math.min(n1.size(), n2.size());
        for (int i = 0; i < len; i++) {
            int cmp = Integer.compare(n2.get(i), n1.get(i));
            if (cmp != 0) {
                return cmp;
            }
        }
        if (n1.size() != n2.size()) {
            return Integer.compare(n2.size(), n1.size());
        }
        return s2.compareTo(s1);
    }

    private static List<Integer> extractNumbers(String text) {
        List<Integer> nums = new ArrayList<>();
        Matcher m = SEMESTER_PATTERN.matcher(text);
        while (m.find()) {
            nums.add(Integer.parseInt(m.group(1)));
        }
        return nums;
    }

    /**
     * Formats full grade report for a single student including academic warning if present.
     */
    public String xemSinhVien(String maSV) throws DiemKhongHopLeException {
        if (maSV == null || maSV.isBlank()) {
            throw new DiemKhongHopLeException("Ma sinh vien khong duoc de trong.");
        }
        String svKey = maSV.trim().toUpperCase();
        SinhVien sv = danhSachSV.get(svKey);
        if (sv == null) {
            throw new DiemKhongHopLeException("Khong tim thay sinh vien co ma: " + svKey);
        }

        double gpa = tinhGPA(svKey);
        XepLoai xl = XepLoai.fromGPA(gpa);
        List<Diem> dsDiem = bangDiem.getOrDefault(svKey, List.of());

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US,
                "Sinh vien %s - %s (Lop %s) | So mon: %d | GPA: %.2f | Xep loai: %s",
                sv.maSV(), sv.hoTen(), sv.maLop(), dsDiem.size(), gpa, xl.getLabel()));

        canhBaoHocVu(svKey).ifPresent(msg -> sb.append("\n[!] ").append(msg));

        if (!dsDiem.isEmpty()) {
            sb.append("\nChi tiet diem:");
            for (Diem d : dsDiem) {
                sb.append(String.format(Locale.US,
                        "\n  - %s (%s): CC=%.1f, GK=%.1f, CK=%.1f => TK=%.2f",
                        d.maHP(), d.hocKy(), d.chuyenCan(), d.giuaKy(), d.cuoiKy(), d.diemTongKet()));
            }
        }
        return sb.toString();
    }

    /**
     * Returns top 3 students in a specific class sorted by GPA descending.
     */
    public String top3(String maLop) throws DiemKhongHopLeException {
        if (maLop == null || maLop.isBlank()) {
            throw new DiemKhongHopLeException("Ma lop khong duoc de trong.");
        }
        String lopKey = maLop.trim().toUpperCase();
        List<SinhVien> svLop = danhSachSV.values().stream()
                .filter(sv -> sv.maLop().equals(lopKey))
                .toList();

        if (svLop.isEmpty()) {
            throw new DiemKhongHopLeException("Khong co sinh vien nao trong lop: " + lopKey);
        }

        return formatTop3ForClass(lopKey, svLop);
    }

    /**
     * Groups all students by class using Collectors.groupingBy and prints top 3 per class.
     */
    public String top3MoiLop() {
        Map<String, List<SinhVien>> byClass = danhSachSV.values().stream()
                .collect(Collectors.groupingBy(SinhVien::maLop, TreeMap::new, Collectors.toList()));

        return byClass.entrySet().stream()
                .map(entry -> formatTop3ForClass(entry.getKey(), entry.getValue()))
                .collect(Collectors.joining("\n"));
    }

    private String formatTop3ForClass(String maLop, List<SinhVien> students) {
        String rows = students.stream()
                .sorted(Comparator
                        .comparingDouble((SinhVien sv) -> tinhGPA(sv.maSV()))
                        .reversed()
                        .thenComparing(SinhVien::maSV))
                .limit(3)
                .map(sv -> {
                    double gpa = tinhGPA(sv.maSV());
                    return String.format(Locale.US, "  - %s (%s): GPA = %.2f [%s]",
                            sv.maSV(), sv.hoTen(), gpa, XepLoai.fromGPA(gpa).getLabel());
                })
                .collect(Collectors.joining("\n"));
        return "TOP 3 Lop " + maLop + ":\n" + rows;
    }

    /**
     * Adds a new student or updates an existing student's metadata under per-class lock.
     */
    public String themSinhVien(String maSV, String hoTen, String maLop) throws DiemKhongHopLeException {
        if (maSV == null || maSV.isBlank() || hoTen == null || hoTen.isBlank() || maLop == null || maLop.isBlank()) {
            throw new DiemKhongHopLeException("Ma sinh vien, ho ten va ma lop khong duoc de trong.");
        }
        SinhVien sv = new SinhVien(maSV, hoTen, maLop);
        ReentrantLock lock = classLocks.computeIfAbsent(sv.maLop(), k -> new ReentrantLock());
        lock.lock();
        try {
            danhSachSV.put(sv.maSV(), sv);
            bangDiem.putIfAbsent(sv.maSV(), new CopyOnWriteArrayList<>());
            gpaCache.putIfAbsent(sv.maSV(), 0.0);
            return String.format("OK: Da them/cap nhat sinh vien %s - %s (Lop %s)",
                    sv.maSV(), sv.hoTen(), sv.maLop());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Computes average GPA per class and standing counts using groupingBy, averagingDouble, and counting.
     */
    public String thongKeKhoa() {
        Map<String, Double> avgByClass = danhSachSV.values().stream()
                .collect(Collectors.groupingBy(
                        SinhVien::maLop,
                        TreeMap::new,
                        Collectors.averagingDouble(sv -> tinhGPA(sv.maSV()))));

        Map<XepLoai, Long> countByStanding = danhSachSV.values().stream()
                .collect(Collectors.groupingBy(
                        sv -> XepLoai.fromGPA(tinhGPA(sv.maSV())),
                        () -> new EnumMap<>(XepLoai.class),
                        Collectors.counting()));

        long totalGrades = bangDiem.values().stream().mapToLong(List::size).sum();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Tong sinh vien: %d | Tong luot nhap diem: %d | Thao tac ghi: %d",
                danhSachSV.size(), totalGrades, totalWriteOps.get()));
        avgByClass.forEach((lop, avg) ->
                sb.append(String.format(Locale.US, "\n  - Lop %s: GPA trung binh = %.2f", lop, avg)));
        sb.append("\nPhan bo xep loai:");
        for (XepLoai xl : XepLoai.values()) {
            sb.append(String.format("\n  - %s: %d sinh vien",
                    xl.getLabel(), countByStanding.getOrDefault(xl, 0L)));
        }
        return sb.toString();
    }

    /**
     * Recomputes cached GPA for all students using Streams.
     */
    public void recomputeAllGPA() {
        danhSachSV.keySet().forEach(maSV -> gpaCache.put(maSV, tinhGPA(maSV)));
    }

    /**
     * Background job: recomputes all student GPAs and exports summary + detail CSV files.
     */
    public void tinhLaiGpaVaLuuCSV() {
        recomputeAllGPA();

        List<SinhVien> sortedStudents = danhSachSV.values().stream()
                .sorted(Comparator.comparing(SinhVien::maLop).thenComparing(SinhVien::maSV))
                .toList();

        try (PrintWriter summaryWriter = new PrintWriter(
                     Files.newBufferedWriter(summaryCsvPath, StandardCharsets.UTF_8));
             PrintWriter detailWriter = new PrintWriter(
                     Files.newBufferedWriter(detailCsvPath, StandardCharsets.UTF_8))) {

            summaryWriter.println("MaSV,HoTen,MaLop,SoMon,GPA,XepLoai,CanhBao");
            for (SinhVien sv : sortedStudents) {
                double gpa = gpaCache.getOrDefault(sv.maSV(), 0.0);
                XepLoai xl = XepLoai.fromGPA(gpa);
                int soMon = bangDiem.getOrDefault(sv.maSV(), List.of()).size();
                String canhBao = canhBaoHocVu(sv.maSV()).orElse("Khong");
                summaryWriter.printf(Locale.US, "%s,%s,%s,%d,%.2f,%s,\"%s\"%n",
                        sv.maSV(), sv.hoTen(), sv.maLop(), soMon, gpa, xl.name(), canhBao);
            }

            detailWriter.println("MaSV,MaHP,ChuyenCan,GiuaKy,CuoiKy,HocKy,TongKet");
            for (SinhVien sv : sortedStudents) {
                for (Diem d : bangDiem.getOrDefault(sv.maSV(), List.of())) {
                    detailWriter.printf(Locale.US, "%s,%s,%.2f,%.2f,%.2f,%s,%.2f%n",
                            sv.maSV(), d.maHP(), d.chuyenCan(), d.giuaKy(), d.cuoiKy(),
                            d.hocKy(), d.diemTongKet());
                }
            }

            System.out.printf("[%s] [Background] Recomputed GPA & exported %s (%d students).%n",
                    LocalDateTime.now().format(TS_FMT), summaryCsvPath.getFileName(), sortedStudents.size());
        } catch (IOException e) {
            System.err.println("[Error] Failed to write CSV files: " + e.getMessage());
        }
    }

    public int getGradeCount(String maSV) {
        return bangDiem.getOrDefault(maSV.trim().toUpperCase(), List.of()).size();
    }

    public long getTotalGradeCount() {
        return bangDiem.values().stream().mapToLong(List::size).sum();
    }

    public long getTotalWriteOps() {
        return totalWriteOps.get();
    }

    public Map<String, SinhVien> getDanhSachSV() {
        return Collections.unmodifiableMap(danhSachSV);
    }
}
