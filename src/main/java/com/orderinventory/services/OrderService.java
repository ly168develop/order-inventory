package com.orderinventory.services;

import com.orderinventory.dto.OrderDTO;
import com.orderinventory.dto.OrderItemDTO;
import com.orderinventory.models.OrderEntity;
import com.orderinventory.models.OrderItemEntity;
import com.orderinventory.models.ProductEntity;
import com.orderinventory.repositorys.OrderRepository;
import com.orderinventory.repositorys.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;

@Service
public class OrderService {
    private final OrderRepository repository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository repository, ProductRepository productRepository) {
        this.repository = repository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<OrderDTO.Response> get() {
        return repository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderDTO.Response> getOrderHasProducts(){
        return repository.findAll().stream()
                .filter(order -> !order.getProductList().isEmpty())
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderDTO.Response getDetail(Long orderId) {
        return toResponse(findOrder(orderId));
    }

    @Transactional
    public OrderDTO.Response create(OrderDTO.Create request) {
        List<OrderItemEntity> productList = reserveItems(request.productList());
        OrderEntity order = new OrderEntity();
        order.setStockReserved(true);
        applyCreate(request, order);
        order.replaceItems(productList);
        recalculateTotals(order);
        try {
            return toResponse(repository.saveAndFlush(order));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order code or customer conflicts with existing data", ex);
        }
    }

    @Transactional
    public OrderDTO.Response patch(OrderDTO.Update request, Long orderId) {
        OrderEntity order = findOrderForUpdate(orderId);
        requireEditable(order);
        if (request.productList() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order items cannot be changed; cancel this order and create a new one");
        }
        if ("CANCELLED".equals(request.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Use the cancel endpoint to restore product quantities");
        }
        if ("CANCELLED".equals(request.paymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Use the cancel endpoint to restore product quantities");
        }
        boolean changed = false;

        if (request.orderCode() != null && !Objects.equals(order.getOrderCode(), request.orderCode())) {
            order.setOrderCode(request.orderCode());
            changed = true;
        }
        if (request.customerId() != null && !Objects.equals(order.getCustomerId(), request.customerId())) {
            order.setCustomerId(request.customerId());
            changed = true;
        }
        if (request.status() != null && !Objects.equals(order.getStatus(), request.status())) {
            order.setStatus(request.status());
            changed = true;
        }
        if (request.discountAmount() != null && !sameAmount(order.getDiscountAmount(), request.discountAmount())) {
            order.setDiscountAmount(request.discountAmount());
            changed = true;
        }
        if (request.shippingFee() != null && !sameAmount(order.getShippingFee(), request.shippingFee())) {
            order.setShippingFee(request.shippingFee());
            changed = true;
        }
        if (request.paymentMethod() != null && !Objects.equals(order.getPaymentMethod(), request.paymentMethod())) {
            order.setPaymentMethod(request.paymentMethod());
            changed = true;
        }
        if (request.paymentStatus() != null && !Objects.equals(order.getPaymentStatus(), request.paymentStatus())) {
            order.setPaymentStatus(request.paymentStatus());
            changed = true;
        }
        if (request.shippingAddress() != null && !Objects.equals(order.getShippingAddress(), request.shippingAddress())) {
            order.setShippingAddress(request.shippingAddress());
            changed = true;
        }
        if (request.note() != null && !Objects.equals(order.getNote(), request.note())) {
            order.setNote(request.note());
            changed = true;
        }
        if (!changed) {
            return toResponse(order);
        }
        recalculateTotals(order);
        try {
            return toResponse(repository.saveAndFlush(order));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order update conflicts with existing data", ex);
        }
    }

    @Transactional
    public OrderDTO.Response put(OrderDTO.Create request, Long orderId) {
        OrderEntity order = findOrderForUpdate(orderId);
        requireEditable(order);
        if (!sameItemRequests(order.getProductList(), request.productList())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order items cannot be changed; cancel this order and create a new one");
        }
        BigDecimal discountAmount = request.discountAmount() == null ? BigDecimal.ZERO : request.discountAmount();
        BigDecimal shippingFee = request.shippingFee() == null ? BigDecimal.ZERO : request.shippingFee();
        String paymentMethod = request.paymentMethod() == null ? "COD" : request.paymentMethod();
        String paymentStatus = request.paymentStatus() == null ? "PENDING" : request.paymentStatus();

        boolean changed = !Objects.equals(order.getOrderCode(), request.orderCode())
                || !Objects.equals(order.getCustomerId(), request.customerId())
                || !Objects.equals(order.getStatus(), request.status())
                || !sameAmount(order.getDiscountAmount(), discountAmount)
                || !sameAmount(order.getShippingFee(), shippingFee)
                || !Objects.equals(order.getPaymentMethod(), paymentMethod)
                || !Objects.equals(order.getPaymentStatus(), paymentStatus)
                || !Objects.equals(order.getShippingAddress(), request.shippingAddress())
                || !Objects.equals(order.getNote(), request.note());

        if (!changed) {
            return toResponse(order);
        }
        applyCreate(request, order);
        recalculateTotals(order);
        try {
            return toResponse(repository.saveAndFlush(order));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order update conflicts with existing data", ex);
        }
    }

    @Transactional
    public OrderDTO.Response cancel(Long orderId) {
        OrderEntity order = findOrderForUpdate(orderId);
        if ("CANCELLED".equals(order.getStatus())) {
            return toResponse(order);
        }
        if (!("PENDING".equals(order.getStatus()) || "CONFIRMED".equals(order.getStatus()))
                || "PAID".equals(order.getPaymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only pending or confirmed unpaid orders can be cancelled");
        }

        if (order.isStockReserved()) {
            List<OrderItemEntity> items = new ArrayList<>(order.getProductList());
            items.sort(Comparator.comparing(item -> item.getProduct().getId()));
            for (OrderItemEntity item : items) {
                Long productId = item.getProduct().getId();
                ProductEntity product = productRepository.findByIdForUpdate(productId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                                "Product is missing: " + productId));
                try {
                    product.setQuantity(Math.addExact(product.getQuantity(), item.getQuantity()));
                } catch (ArithmeticException ex) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Product quantity exceeds the supported range: " + productId, ex);
                }
            }
            order.setStockReserved(false);
        }
        order.setStatus("CANCELLED");
        order.setPaymentStatus("CANCELLED");
        return toResponse(repository.saveAndFlush(order));
    }

    private OrderEntity findOrder(Long orderId) {
        return repository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order is not found: " + orderId));
    }

    private OrderEntity findOrderForUpdate(Long orderId) {
        return repository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order is not found: " + orderId));
    }

    private void requireEditable(OrderEntity order) {
        if ("CANCELLED".equals(order.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cancelled orders cannot be updated");
        }
    }

    private void applyCreate(OrderDTO.Create request, OrderEntity order) {
        order.setOrderCode(request.orderCode());
        order.setCustomerId(request.customerId());
        order.setStatus(request.status());
        order.setDiscountAmount(request.discountAmount() == null ? BigDecimal.ZERO : request.discountAmount());
        order.setShippingFee(request.shippingFee() == null ? BigDecimal.ZERO : request.shippingFee());
        order.setPaymentMethod(request.paymentMethod() == null ? "COD" : request.paymentMethod());
        order.setPaymentStatus(request.paymentStatus() == null ? "PENDING" : request.paymentStatus());
        order.setShippingAddress(request.shippingAddress());
        order.setNote(request.note());
    }

    private boolean sameAmount(BigDecimal current, BigDecimal requested) {
        return current == requested
                || current != null && requested != null && current.compareTo(requested) == 0;
    }

    private List<OrderItemEntity> reserveItems(List<OrderItemDTO.Create> requests) {
        Set<Long> productIds = new HashSet<>();
        for (OrderItemDTO.Create request : requests) {
            if (!productIds.add(request.productId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Product appears more than once: " + request.productId());
            }
        }

        List<OrderItemDTO.Create> sorted = new ArrayList<>(requests);
        sorted.sort(Comparator.comparing(OrderItemDTO.Create::productId));
        Map<Long, ProductEntity> lockedProducts = new HashMap<>();
        for (OrderItemDTO.Create request : sorted) {
            ProductEntity product = productRepository.findByIdForUpdate(request.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Product is not found: " + request.productId()));
            if (!product.isActive()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Product is inactive: " + product.getId());
            }
            if (product.getQuantity() < request.quantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Insufficient quantity for product " + product.getId());
            }
            product.setQuantity(product.getQuantity() - request.quantity());
            lockedProducts.put(product.getId(), product);
        }

        return requests.stream().map(request -> {
            ProductEntity product = lockedProducts.get(request.productId());
            OrderItemEntity item = new OrderItemEntity();
            item.setProduct(product);
            item.setQuantity(request.quantity());
            item.setUnitPrice(product.getPrice());
            item.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(request.quantity())));
            return item;
        }).toList();
    }

    private boolean sameItemRequests(List<OrderItemEntity> current, List<OrderItemDTO.Create> requested) {
        if (current.size() != requested.size()) {
            return false;
        }
        for (int i = 0; i < current.size(); i++) {
            OrderItemEntity before = current.get(i);
            OrderItemDTO.Create after = requested.get(i);
            if (!Objects.equals(before.getProduct().getId(), after.productId())
                    || !Objects.equals(before.getQuantity(), after.quantity())) {
                return false;
            }
        }
        return true;
    }

    private void recalculateTotals(OrderEntity order) {
        BigDecimal subtotal = order.getProductList().stream()
                .map(OrderItemEntity::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = subtotal.subtract(order.getDiscountAmount()).add(order.getShippingFee());
        BigDecimal maximum = new BigDecimal("9999999999.99");
        if (total.signum() < 0 || subtotal.compareTo(maximum) > 0 || total.compareTo(maximum) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Order amount is outside the allowed range");
        }
        order.setSubtotal(subtotal);
        order.setTotalAmount(total);
    }

    private OrderDTO.Response toResponse(OrderEntity order) {
        return new OrderDTO.Response(
                order.getId(),
                order.getOrderCode(),
                order.getCustomerId(),
                order.getStatus(),
                order.getSubtotal(),
                order.getDiscountAmount(),
                order.getShippingFee(),
                order.getTotalAmount(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getShippingAddress(),
                order.getNote(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getProductList().stream()
                        .map(item -> new OrderItemDTO.Response(
                                item.getId(),
                                item.getProduct().getId(),
                                item.getProduct().getName(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getTotalPrice()
                        ))
                        .toList()
        );
    }
}
