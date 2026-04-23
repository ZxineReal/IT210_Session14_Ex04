# Phân tích I/O
## Input:
- cartId: ID giỏ hàng
- productId: ID sản phẩm
- quantity: Số lượng đặt
- userId: ID khách hàng
- expiredTime: 15 phút
## Output:
- Thêm vào giỏ thành công: Reserve stock, tạo pending order
- Thanh toán thành công: Chuyển pending -> confirmed, trừ stock vĩnh viễn
- Hết hạn: Hoàn stock, chuyển pending -> cancelled
# Giải pháp:
## Giải pháp 1: Trạng thái Pending + Scheduled Job
### Các bước:
Khi checkout: Tạo order với status = "PENDING", reserve_stock
Lưu thời gian hết hạn (expired_at)
Scheduled job chạy mỗi phút quét các order quá hạn
Hoàn stock cho các order quá hạn và chuyển status = "CANCELLED"
## Giải pháp 2: Redis + Message Queue
### Các bước:
Khi checkout: Lưu pending order vào Redis với TTL = 15 phút
Gửi event vào message queue
Nếu thanh toán thành công: Xóa key Redis, cập nhật DB   
Nếu Redis key hết hạn: Trigger hoàn kho qua listener

# So sánh và Lựa chọn
| Tiêu chí              | Giải pháp 1 (Pending + Scheduled)     | Giải pháp 2 (Redis + Queue)              |
|----------------------|--------------------------------------|------------------------------------------|
| Tốc độ xử lý         | Trung bình (quét định kỳ)            | Rất nhanh (xử lý real-time)              |
| Độ an toàn dữ liệu   | Cao (transaction DB)                 | Trung bình (cần đồng bộ DB-Redis)        |
| Tài nguyên bộ nhớ    | Thấp (chỉ DB)                        | Cao (Redis memory)                       |
| Độ phức tạp bảo trì  | Thấp                                 | Cao                                      |
| Khả năng mở rộng     | Trung bình                           | Rất tốt                                  |
| Xử lý lỗi timeout    | Dễ dàng (quét lại)                   | Phức tạp (cần dead letter queue)         |

## Giải pháp được chọn: Giải pháp 1
### Lý do:
- Đơn giản, dễ bảo trì
- Không cần infrastructure phức tạp
- An toàn dữ liệu tuyệt đối nhờ transaction
- Phù hợp với quy mô vừa và nhỏ
- Dễ dàng debug và xử lý lỗi

# Sơ đồ luồng
~~~
CHECKOUT
    │
    ▼
┌─────────────────────────┐
│ beginTransaction()      │
└───────────┬─────────────┘
            │
            ▼
┌─────────────────────────┐
│ Kiểm tra stock đủ?      │
└───────┬─────────┬───────┘
        │Đủ       │Không
        ▼         ▼
┌─────────────┐ ┌─────────────┐
│ Tạo Order   │ │ Rollback    │
│ PENDING     │ │ Báo lỗi     │
│ reserve     │ └─────────────┘
│ stock       │
│ expired_at  │
│ = now+15'   │
└───────┬─────┘
        │
        ▼
┌─────────────────────────┐
│ commit()                │
└─────────────────────────┘

THANH TOÁN THÀNH CÔNG
    │
    ▼
┌─────────────────────────┐
│ beginTransaction()      │
└───────────┬─────────────┘
            │
            ▼
┌─────────────────────────┐
│ Order PENDING?          │
│ Chưa quá hạn?           │
└───────┬─────────┬───────┘
        │Đúng      │Sai
        ▼          ▼
┌─────────────┐ ┌─────────────┐
│ Update      │ │ Throw       │
│ status=     │ │ Exception   │
│ CONFIRMED   │ └─────────────┘
│ Trừ stock   │
│ vĩnh viễn   │
└───────┬─────┘
        │
        ▼
┌─────────────────────────┐
│ commit()                │
└─────────────────────────┘

SCHEDULED JOB (mỗi phút)
    │
    ▼
┌─────────────────────────┐
│ SELECT * FROM orders    │
│ WHERE status='PENDING'  │
│ AND expired_at < NOW()  │
└───────────┬─────────────┘
            │
            ▼
    ┌───────┴───────┐
    ▼               ▼
┌─────────┐   ┌─────────┐
│ Có đơn  │   │ Không   │
│ quá hạn │   │ Kết thúc│
└────┬────┘   └─────────┘
     │
     ▼
┌─────────────────────────┐
│ beginTransaction()      │
└───────────┬─────────────┘
            │
            ▼
┌─────────────────────────┐
│ Hoàn stock cho product  │
│ status='CANCELLED'      │
└───────────┬─────────────┘
            │
            ▼
┌─────────────────────────┐
│ commit()                │
└─────────────────────────┘
~~~

