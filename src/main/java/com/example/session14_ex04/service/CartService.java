package com.example.session14_ex04.service;

import com.example.session14_ex04.model.Order;
import com.example.session14_ex04.model.Product;
import com.example.session14_ex04.repository.OrderRepository;
import com.example.session14_ex04.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class CartService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public CartService(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public String checkout(Long userId, Long productId, Integer quantity) {
        try {
            Product product = productRepository.findById(productId);
            if (product == null) {
                return "Không tìm thấy sản phẩm";
            }

            int availableStock = product.getStock() - product.getReservedStock();
            if (availableStock < quantity) {
                return "Số lượng không đủ, còn " + availableStock;
            }

            product.setReservedStock(product.getReservedStock() + quantity);
            productRepository.update(product);

            Order order = new Order();
            order.setUserId(userId);
            order.setProductId(productId);
            order.setQuantity(quantity);
            order.setStatus("PENDING");
            order.setExpiredAt(LocalDateTime.now().plusMinutes(15));
            order.setCreatedAt(LocalDateTime.now());
            order.setReservedStock(quantity);
            orderRepository.save(order);

            return "Checkout thành công. Vui lòng thanh toán trong 15 phút";

        } catch (Exception e) {
            return "Lỗi hệ thống: " + e.getMessage();
        }
    }

    @Transactional
    public String confirmPayment(Long orderId) {
        try {
            Order order = orderRepository.findById(orderId);
            if (order == null) {
                return "Không tìm thấy đơn hàng";
            }

            if (!"PENDING".equals(order.getStatus())) {
                return "Đơn hàng không thể thanh toán";
            }

            if (order.getExpiredAt().isBefore(LocalDateTime.now())) {
                return "Đơn hàng đã hết hạn";
            }

            Product product = productRepository.findById(order.getProductId());
            if (product == null) {
                return "Sản phẩm không tồn tại";
            }

            product.setStock(product.getStock() - order.getQuantity());
            product.setReservedStock(product.getReservedStock() - order.getQuantity());
            productRepository.update(product);

            order.setStatus("CONFIRMED");
            orderRepository.update(order);

            return "Thanh toán thành công";

        } catch (Exception e) {
            return "Lỗi hệ thống: " + e.getMessage();
        }
    }
}