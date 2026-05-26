Phần 1 - Phân tích logic kịch bản phức tạp
Kịch bản: * Tồn kho ban đầu của Sản phẩm X là 10.

Người dùng A thêm X vào giỏ hàng với số lượng 5. (Tồn kho hệ thống vẫn là 10, giỏ hàng A ghi nhận 5).

Người dùng B mua đứt 4 Sản phẩm X và thanh toán thành công. Tồn kho của X giảm xuống còn 6.

Người dùng A vào lại giỏ hàng và thay đổi số lượng X từ 5 lên 8.

Phân tích những điểm tiềm ẩn gây lỗi trong ShoppingCartService:

Lỗ hổng "Tin tưởng dữ liệu cũ" (Stale Data):

Nếu hàm updateProductQuantity chỉ kiểm tra số lượng mới (8) so với dữ liệu tồn kho đã được lưu cache trong giỏ hàng từ trước (là 10), hệ thống sẽ cho phép cập nhật.

Hậu quả: Gây ra lỗi Overselling (bán vượt tồn kho). Người dùng A sau đó vào thanh toán sẽ bị crash hoặc hệ thống ghi nhận âm tồn kho.

Lỗi không đồng bộ Giá hiện hành (Price Desync):

Giả sử cùng thời điểm B mua hàng, hệ thống cũng tăng giá sản phẩm X. Nếu khi A cập nhật số lượng, hệ thống chỉ nhân số lượng mới (8) với giá cũ đang lưu trong giỏ hàng, doanh thu sẽ bị thất thoát.

Hậu quả: Khách hàng thanh toán sai với giá niêm yết mới nhất (vi phạm quy tắc nghiệp vụ số 3).

Lỗi NullPointerException khi sản phẩm bị xóa đột ngột:

Thay vì B mua hết, giả sử admin xóa luôn sản phẩm X khỏi hệ thống (hoặc de-active). Khi A mở giỏ hàng ra và bấm "Xóa sản phẩm X khỏi giỏ", nếu service gọi productRepository.findById("X") để lấy thông tin (ví dụ để log lại hoặc tính toán lại tổng tiền giỏ hàng) mà không bọc trong Optional hoặc check null.

Hậu quả: Quăng lỗi HTTP 500, khách hàng kẹt cứng, không thể xóa sản phẩm lỗi ra khỏi giỏ, dẫn đến không thể thanh toán các sản phẩm hợp lệ khác trong cùng giỏ.