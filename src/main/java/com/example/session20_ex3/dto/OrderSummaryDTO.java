package com.example.session20_ex3.dto;

import java.util.List;

public class OrderSummaryDTO {
    
    private Double totalSpent;
    private List<String> purchasedItems;
    
    public OrderSummaryDTO() {}
    
    public OrderSummaryDTO(Double totalSpent, List<String> purchasedItems) {
        this.totalSpent = totalSpent;
        this.purchasedItems = purchasedItems;
    }
    
    public Double getTotalSpent() {
        return totalSpent;
    }
    
    public void setTotalSpent(Double totalSpent) {
        this.totalSpent = totalSpent;
    }
    
    public List<String> getPurchasedItems() {
        return purchasedItems;
    }
    
    public void setPurchasedItems(List<String> purchasedItems) {
        this.purchasedItems = purchasedItems;
    }
}
