# Thư viện JDBC cần có trong thư mục lib/

Không đính kèm tệp .jar (dung lượng lớn). Tải về và đặt vào đây:

| Buổi | Tệp | Nguồn |
|---|---|---|
| 7 (SQLite) | `sqlite-jdbc-3.x.x.jar` | https://github.com/xerial/sqlite-jdbc/releases (hoặc bản trong thư mục ShareSV của lớp) |
| 8-9 (PostgreSQL) | `postgresql-42.7.4.jar` | https://jdbc.postgresql.org/download/ — Dockerfile tự tải khi build, chỉ cần tải tay nếu chạy ngoài Docker |

Lưu ý: sqlite-jdbc bản mới cần thêm slf4j-api khi dùng một số tính năng ghi log; MiniStock không dùng nên không cần.
