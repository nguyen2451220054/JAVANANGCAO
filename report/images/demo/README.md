# Thư mục lưu ảnh minh chứng thực tế (`images/demo/`)

Đặt ảnh chụp màn hình thật (định dạng `.png` hoặc `.jpg`) vào đúng tên tệp bên dưới rồi biên dịch lại báo cáo trên Overleaf (`pdfLaTeX`), các khung ảnh trong Chương 4 và Phụ lục D sẽ tự động hiển thị ảnh thật.

## Nhóm A – Biên dịch, đóng gói và khởi động (`nhomA/`)
- `nhomA/01-bien-dich-dong-goi.png`: Màn hình chạy `donggoi.bat` biên dịch `javac` và đóng gói 2 tệp `.jar` vào `dist/`.
- `nhomA/02-bo-kiem-thu.png`: Màn hình chạy `kiemthu.bat` đạt `39/39 test đạt, 0 lỗi`.
- `nhomA/03-server-client-ket-noi.png`: Hai cửa sổ song song gồm Server (`chay-server.bat`) đang lắng nghe cổng `5000` và Client (`chay-client.bat`) kết nối thành công.

## Nhóm B – Kiểm thử từng chức năng (`nhomB/`)
- `nhomB/01-nhap-them-xem.png`: Màn hình Client chạy các lệnh `THEM SV`, `THEM HP`, `NHAP` và `XEM SV SV01`.
- `nhomB/02-canh-bao-hoc-vu.png`: Màn hình Client chạy `XEM SV SV03` hiển thị cảnh báo học vụ 2 kỳ liên tiếp `< 5.0`.
- `nhomB/03-top-thongke-csv.png`: Màn hình Client chạy `TOP`, `THONGKE` và `CSV` / `CSV LOP K21A`.
- `nhomB/04-xu-ly-loi-dau-vao.png`: Màn hình Client thử dữ liệu sai (`11`, `abc`, `SV999`) và nhận phản hồi `ERR|...`.

## Nhóm C – Đa luồng đồng thời & Tệp CSV (`nhomC/`)
- `nhomC/01-nhieu-client-song-song.png`: Màn hình mở 2+ cửa sổ `chay-client.bat` đồng thời gửi lệnh `NHAP` / `XEM` / `TOP` tới cùng Server.
- `nhomC/02-tep-csv-trong-data.png`: Cửa sổ thư mục `data/` hiển thị các tệp `sinhvien.csv`, `hocphan.csv`, `diem.csv`, `bang-diem.csv`, `bang-diem-K21A.csv`.
- `nhomC/03-noi-dung-bang-diem-csv.png`: Nội dung mở xem tệp `data/bang-diem.csv` chuẩn UTF-8.
