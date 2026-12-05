# 7. SƠ ĐỒ TRẠNG THÁI VÒNG ĐỜI MÁY CHỦ & KẾT NỐI CLIENT

## 7.1. Sơ đồ trạng thái phiên làm việc của một kết nối (`XuLyKetNoiClient`)

```mermaid
stateDiagram-v2
    [*] --> KhoiTao : "ServerSocket.accept() giao Socket cho pool"
    KhoiTao --> ChoLenh : "setSoTimeout(300s) + gửi lời chào + <<END>>"
    ChoLenh --> XuLyLenh : "in.readLine() nhận được dòng lệnh"
    XuLyLenh --> ChoLenh : "Gửi KetQuaLenh + <<END>> (dongKetNoi == false)"
    XuLyLenh --> DongKetNoi : "dongKetNoi == true (THOAT/QUIT/EXIT)"
    ChoLenh --> DongKetNoi : "readLine() == null (Client ngắt kết nối)"
    ChoLenh --> DongKetNoi : "SocketTimeoutException (quá thời gian chờ)"
    ChoLenh --> DongKetNoi : "IOException"
    DongKetNoi --> [*] : "try-with-resources tự đóng Socket & luồng"
```

---

## 7.2. Mục lục toàn bộ bộ sơ đồ thiết kế (`docs/so-do/`)

| Tệp | Nội dung |
|---|---|
| `01-phan-ra-chuc-nang.md` | Sơ đồ phân rã chức năng toàn hệ thống (`CN01–CN10`) |
| `02-kien-truc-cac-tang.md` | Sơ đồ kiến trúc 5 tầng và đóng gói 2 tệp `.jar` |
| `03-so-do-lop-uml.md` | Sơ đồ lớp UML chi tiết toàn bộ `model`, `luutru`, `nghiepvu`, `mang`, `giaodien` |
| `04-so-do-tuan-tu.md` | 4 sơ đồ tuần tự cho `NHAP` đồng thời, `XEM` + cảnh báo `Optional`, `TOP`/`THONGKE`/`CSV`, luồng nền |
| `05-luu-do-xu-ly-loi.md` | Lưu đồ xử lý phần lõi: khóa theo lớp, đổi lớp chống deadlock, cảnh báo học vụ |
| `06-thiet-ke-du-lieu-va-kiem-tra-yeu-cau.md` | Thiết kế dữ liệu (`record`, `Map<String, List<Diem>>`, CSV) và đối chiếu 100% yêu cầu Đề 02 |
| `07-so-do-trang-thai-va-tong-quan.md` | Sơ đồ trạng thái kết nối `XuLyKetNoiClient` và mục lục sơ đồ |
