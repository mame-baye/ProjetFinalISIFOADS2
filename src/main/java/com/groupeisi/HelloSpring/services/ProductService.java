package com.groupeisi.HelloSpring.services;

import com.groupeisi.HelloSpring.dto.ProductRequest;
import com.groupeisi.HelloSpring.dto.ProductResponse;
import com.groupeisi.HelloSpring.entities.Product;
import com.groupeisi.HelloSpring.exceptions.ResourceNotFoundException;
import com.groupeisi.HelloSpring.repositories.ProductRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return ProductResponse.from(getOrThrow(id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        return ProductResponse.from(repository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getOrThrow(id);   // un PUT ne cree jamais une ressource absente
        apply(product, request);
        return ProductResponse.from(repository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Produit introuvable");
        }
        repository.deleteById(id);
    }

    private Product getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));
    }

    private void apply(Product product, ProductRequest request) {
        product.setName(request.name());
        product.setDescription(request.description());
        // L'echelle est deja <= 2 (validee) : setScale(2) n'arrondit jamais, il uniformise seulement.
        product.setPrice(request.price().setScale(2, RoundingMode.UNNECESSARY));
    }
}
