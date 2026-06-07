package com.example.session20_ex3.repository;

import com.example.session20_ex3.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    List<PurchaseOrder> findByUserId(Long userId);
    
    @Query("SELECT o FROM PurchaseOrder o LEFT JOIN FETCH o.orderItems WHERE o.user.id = :userId")
    List<PurchaseOrder> findByUserIdWithOrderItems(@Param("userId") Long userId);
}
