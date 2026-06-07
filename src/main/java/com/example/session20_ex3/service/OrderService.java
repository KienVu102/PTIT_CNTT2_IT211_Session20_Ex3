package com.example.session20_ex3.service;

import com.example.session20_ex3.dto.OrderSummaryDTO;
import com.example.session20_ex3.entity.OrderItem;
import com.example.session20_ex3.entity.OrderStatus;
import com.example.session20_ex3.entity.PurchaseOrder;
import com.example.session20_ex3.repository.PurchaseOrderRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderService {
    
    private final PurchaseOrderRepository purchaseOrderRepository;
    
    public OrderService(PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }
    
    public OrderSummaryDTO getMyOrderSummary() {
        // Get current user_id from SecurityContextHolder
        String userIdStr = SecurityContextHolder.getContext().getAuthentication().getName();
        Long userId = Long.parseLong(userIdStr);
        
        // Fetch all PurchaseOrder with OrderItems for this user from Database
        List<PurchaseOrder> orders = purchaseOrderRepository.findByUserIdWithOrderItems(userId);
        
        // Use Stream API to process data - NO LOOPS ALLOWED
        
        // Filter: Only keep COMPLETED orders
        // Calculate total spent: flatMap to get OrderItems, map to price * quantity, sum
        Double totalSpent = orders.stream()
            .filter(order -> order.getStatus() == OrderStatus.COMPLETED)
            .flatMap(order -> order.getOrderItems().stream())
            .mapToDouble(item -> item.getQuantity() * item.getUnitPrice())
            .sum();
        
        // Extract unique product names from completed orders
        List<String> purchasedItems = orders.stream()
            .filter(order -> order.getStatus() == OrderStatus.COMPLETED)
            .flatMap(order -> order.getOrderItems().stream())
            .map(item -> item.getProduct().getName())
            .distinct()
            .toList();
        
        return new OrderSummaryDTO(totalSpent, purchasedItems);
    }
}
