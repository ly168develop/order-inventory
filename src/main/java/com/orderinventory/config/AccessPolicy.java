package com.orderinventory.config;

import com.orderinventory.dto.OrderDTO;
import com.orderinventory.repositorys.OrderRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component("access")
public class AccessPolicy {
    private final OrderRepository orders;

    public AccessPolicy(OrderRepository orders) {
        this.orders = orders;
    }

    public boolean canUpdateUser(Long userId, Authentication authentication) {
        return isStaff(authentication) || owns(userId, authentication);
    }

    public boolean canReadOrder(Long orderId, Authentication authentication) {
        return isStaff(authentication) || orders.findById(orderId)
                .map(order -> owns(order.getCustomerId(), authentication))
                .orElse(false);
    }

    public boolean canCreateOrder(OrderDTO.Create request, Authentication authentication) {
        return isStaff(authentication) || owns(request.customerId(), authentication);
    }

    private boolean isStaff(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_STAFF"));
    }

    private boolean owns(Long id, Authentication authentication) {
        return id != null && authentication != null && Objects.equals(id.toString(), authentication.getName());
    }
}
