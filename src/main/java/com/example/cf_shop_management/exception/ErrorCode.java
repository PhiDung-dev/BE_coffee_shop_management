package com.example.cf_shop_management.exception;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public enum ErrorCode {
    OTHERS_ERROR(9999, "Lỗi không xác định", HttpStatus.INTERNAL_SERVER_ERROR),
    EMAIL_EXISTED(1001, "Email đã tồn tại trong hệ thống", HttpStatus.BAD_REQUEST),
    ACCOUNT_NOT_EXISTED(1002, "Tài khoản không tồn tại", HttpStatus.NOT_FOUND),
    ROLE_NOT_EXISTED(1003, "Role không tồn tại", HttpStatus.NOT_FOUND),
    USER_NOT_EXISTED(1004, "Người dùng không tồn tại", HttpStatus.NOT_FOUND),
    PHONE_EXISTED(1005, "Số điện thoại đã tồn tại", HttpStatus.BAD_REQUEST),
    ACCOUNT_ALREADY_LINKED(1006, "Tài khoản đã được liên kết với người dùng khác", HttpStatus.BAD_REQUEST),
    TOKEN_NOT_EXISTED(1007, "Token đặt lại mật khẩu không tồn tại", HttpStatus.NOT_FOUND),
    TOKEN_INVALID(1008, "Token không hợp lệ hoặc không tồn tại", HttpStatus.BAD_REQUEST),
    TOKEN_ALREADY_USED(1009, "Token đặt lại mật khẩu đã được sử dụng", HttpStatus.BAD_REQUEST),
    TOKEN_EXPIRED(1010, "Token đặt lại mật khẩu đã hết hạn", HttpStatus.BAD_REQUEST),
    VOUCHER_NOT_EXISTED(1011, "Voucher không tồn tại", HttpStatus.NOT_FOUND),
    VOUCHER_CODE_EXISTED(1012, "Mã voucher đã tồn tại", HttpStatus.BAD_REQUEST),
    CATEGORY_NOT_EXISTED(1013, "Danh mục không tồn tại", HttpStatus.NOT_FOUND),
    CATEGORY_NAME_EXISTED(1014, "Tên danh mục đã tồn tại", HttpStatus.BAD_REQUEST),
    CATEGORY_SLUG_EXISTED(1015, "Slug danh mục đã tồn tại", HttpStatus.BAD_REQUEST),
    CATEGORY_HAS_PRODUCTS(1016, "Không thể xóa danh mục đang chứa sản phẩm", HttpStatus.BAD_REQUEST),
    PRODUCT_NOT_FOUND(1017, "Không tìm thấy sản phẩm", HttpStatus.NOT_FOUND),
    PRODUCT_EXISTED(1018, "Tên sản phẩm đã tồn tại", HttpStatus.BAD_REQUEST),
    PRODUCT_IN_USE(1019, "Không thể xóa sản phẩm đã phát sinh đơn hàng, hãy chuyển trạng thái ngừng bán", HttpStatus.BAD_REQUEST),
    CATEGORY_NOT_FOUND(1020, "Không tìm thấy danh mục", HttpStatus.NOT_FOUND),
    PAYMENT_NOT_FOUND(1021, "Không tìm thấy giao dịch thanh toán", HttpStatus.NOT_FOUND),
    ORDER_NOT_FOUND(1022, "Không tìm thấy đơn hàng", HttpStatus.NOT_FOUND),
    PAYMENT_TRANSACTION_EXISTED(1023, "Mã giao dịch thanh toán đã tồn tại", HttpStatus.BAD_REQUEST),
    PAYMENT_INVALID_AMOUNT(1024, "Số tiền thanh toán vượt quá số tiền còn lại của đơn hàng", HttpStatus.BAD_REQUEST),
    PAYMENT_ALREADY_COMPLETED(1025, "Không thể chỉnh sửa thông tin hoặc xóa giao dịch đã thanh toán thành công", HttpStatus.BAD_REQUEST),
    ORDER_ALREADY_PAID(1026, "Đơn hàng này đã được thanh toán đủ", HttpStatus.BAD_REQUEST),
    ORDER_ITEM_NOT_FOUND(1027, "Không tìm thấy chi tiết món trong đơn hàng", HttpStatus.NOT_FOUND),
    PRODUCT_UNAVAILABLE(1028, "Sản phẩm hiện đang ngừng phục vụ", HttpStatus.BAD_REQUEST),
    ORDER_CANNOT_BE_MODIFIED(1029, "Không thể thêm, sửa hoặc xóa món của đơn hàng đã hoàn tất hoặc đã hủy", HttpStatus.BAD_REQUEST),
    USER_VOUCHER_NOT_FOUND(1029, "Không tìm thấy voucher của người dùng", HttpStatus.NOT_FOUND),
    ACCOUNT_NOT_FOUND(1031, "Không tìm thấy tài khoản", HttpStatus.NOT_FOUND),
    VOUCHER_NOT_FOUND(1032, "Không tìm thấy voucher", HttpStatus.NOT_FOUND),
    USER_VOUCHER_EXISTED(1033, "Tài khoản đã lưu voucher này", HttpStatus.BAD_REQUEST),
    VOUCHER_UNAVAILABLE(1034, "Voucher đã ngừng hoạt động, hết hạn hoặc hết lượt sử dụng", HttpStatus.BAD_REQUEST),
    USER_VOUCHER_ALREADY_USED(1035, "Voucher này đã được sử dụng, không thể chỉnh sửa hoặc xóa", HttpStatus.BAD_REQUEST),
    TAX_PROFILE_NOT_FOUND(1036, "Không tìm thấy hồ sơ thông tin xuất hóa đơn", HttpStatus.NOT_FOUND),
    TAX_PROFILE_EXISTED(1037, "Mã số thuế này đã tồn tại trong danh sách của tài khoản", HttpStatus.BAD_REQUEST),
    TAX_PROFILE_IN_USE(1038, "Không thể xóa hồ sơ thuế đã được sử dụng để xuất hóa đơn", HttpStatus.BAD_REQUEST),
    INVOICE_NOT_FOUND(1039, "Không tìm thấy hóa đơn", HttpStatus.NOT_FOUND),
    INVOICE_NUMBER_EXISTED(1040, "Số hóa đơn đã tồn tại trong hệ thống", HttpStatus.BAD_REQUEST),
    INVOICE_ALREADY_EXISTED_FOR_ORDER(1041, "Đơn hàng này đã được xuất hóa đơn", HttpStatus.BAD_REQUEST),
    ORDER_CANCELLED_CANNOT_INVOICE(1042, "Không thể xuất hóa đơn cho đơn hàng đã bị hủy", HttpStatus.BAD_REQUEST),
    AREA_NOT_FOUND(1043, "Không tìm thấy khu vực", HttpStatus.NOT_FOUND),
    AREA_EXISTED(1044, "Tên khu vực đã tồn tại", HttpStatus.BAD_REQUEST),
    AREA_IN_USE(1045, "Không thể xóa khu vực đang có bàn trực thuộc", HttpStatus.BAD_REQUEST),
    ORDER_CODE_EXISTED(1046, "Mã đơn hàng đã tồn tại", HttpStatus.BAD_REQUEST),
    TABLE_NOT_FOUND(1047, "Không tìm thấy bàn", HttpStatus.NOT_FOUND),
    TABLE_NOT_AVAILABLE(1048, "Bàn hiện không ở trạng thái sẵn sàng phục vụ", HttpStatus.BAD_REQUEST),
    VOUCHER_MIN_ORDER_NOT_MET(1049, "Giá trị đơn hàng chưa đạt mức tối thiểu để áp dụng voucher", HttpStatus.BAD_REQUEST),
    ORDER_HAS_PAYMENTS_OR_INVOICE(1050, "Không thể xóa đơn hàng đã phát sinh thanh toán hoặc hóa đơn", HttpStatus.BAD_REQUEST),
    CUSTOMER_ACCOUNT_NOT_FOUND(1051, "Không tìm thấy tài khoản khách hàng", HttpStatus.NOT_FOUND),
    STAFF_ACCOUNT_NOT_FOUND(1052, "Không tìm thấy tài khoản nhân viên", HttpStatus.NOT_FOUND),
    RESERVATION_NOT_EXISTED(1053, "Không tìm thấy thông tin đặt bàn", HttpStatus.NOT_FOUND),
    TABLE_NOT_EXISTED(1054, "Không tìm thấy bàn", HttpStatus.NOT_FOUND),
    TABLE_NUMBER_EXISTED(1055, "Số bàn đã tồn tại", HttpStatus.BAD_REQUEST),
    AREA_NOT_EXISTED(1056, "Không tìm thấy khu vực", HttpStatus.NOT_FOUND),
    RATING_NOT_FOUND(1061, "Không tìm thấy đánh giá", HttpStatus.NOT_FOUND),
    RATING_ALREADY_EXISTED(1062, "Bạn đã đánh giá món này trong đơn hàng rồi", HttpStatus.BAD_REQUEST),
    RATING_NOT_ALLOWED(1063, "Chỉ được đánh giá món sau khi đơn hàng của bạn đã hoàn tất", HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED(1059, "sai tai khoan hoac mat khau", HttpStatus.UNAUTHORIZED),
    ;

    int code;
    String message;
    HttpStatusCode statusCode;
}