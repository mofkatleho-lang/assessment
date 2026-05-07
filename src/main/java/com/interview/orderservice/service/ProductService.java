package com.interview.orderservice.service;

import com.interview.orderservice.dto.request.CreateProductRequest;
import com.interview.orderservice.dto.response.PagedResponse;
import com.interview.orderservice.dto.response.ProductResponse;
import com.interview.orderservice.entity.Product;
import com.interview.orderservice.exception.ResourceNotFoundException;
import com.interview.orderservice.repository.ProductRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse create(CreateProductRequest req) {
        Product product = new Product();
        product.setName(req.name());
        product.setDescription(req.description());
        product.setPrice(req.price());
        product.setStockQuantity(req.stockQuantity());
        return ProductResponse.from(productRepository.save(product));
    }

    public ProductResponse getById(Long id) {
        return productRepository.findById(id)
                .map(ProductResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    public PagedResponse<ProductResponse> list(String nameFilter, int page, int size, String sortBy, String direction) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Product> result;
        if (nameFilter != null && !nameFilter.isBlank()) {
            result = productRepository.findAll(
                    (root, query, cb) -> cb.like(cb.lower(root.get("name")), "%" + nameFilter.toLowerCase() + "%"),
                    pageable
            );
        } else {
            result = productRepository.findAll(pageable);
        }

        return PagedResponse.from(result.map(ProductResponse::from));
    }

}
