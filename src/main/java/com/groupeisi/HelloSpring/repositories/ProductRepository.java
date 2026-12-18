package com.groupeisi.HelloSpring.repositories;

import com.groupeisi.HelloSpring.entities.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
