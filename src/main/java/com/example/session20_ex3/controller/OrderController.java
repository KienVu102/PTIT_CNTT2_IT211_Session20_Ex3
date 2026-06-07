package com.example.session20_ex3.controller;

import com.example.session20_ex3.dto.OrderSummaryDTO;
import com.example.session20_ex3.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/orders")
public class OrderController {
    
    private final OrderService orderService;
    
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }
    
    @GetMapping("/my-summary")
    public ResponseEntity<OrderSummaryDTO> getMyOrderSummary() {
        OrderSummaryDTO summary = orderService.getMyOrderSummary();
        return ResponseEntity.ok(summary);
    }
}
