package com.inventory_service.repository;

import com.inventory_service.model.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    Optional<Inventory> findBySkuCode(String skuCode);
    boolean existsBySkuCode(String skuCode);

    boolean existsBySkuCodeAndQuantityGreaterThanEqual(
            String skuCode, Integer quantity);

    @Modifying
    @Query("update Inventory i set i.quantity = i.quantity - :quantity where i.skuCode = :skuCode and i.quantity >= :quantity")
    int reserve(@Param("skuCode") String skuCode, @Param("quantity") int quantity);

    @Modifying
    @Query("update Inventory i set i.quantity = i.quantity + :quantity where i.skuCode = :skuCode")
    int release(@Param("skuCode") String skuCode, @Param("quantity") int quantity);
}
