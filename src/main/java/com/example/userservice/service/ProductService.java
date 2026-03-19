package com.example.userservice.service;

import com.example.userservice.messaging.MessagePublisher;
import com.example.userservice.model.EmailNotification;
import com.example.userservice.model.Product;
import com.example.userservice.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final MessagePublisher messagePublisher;

    public ProductService(ProductRepository productRepository, MessagePublisher messagePublisher) {
        this.productRepository = productRepository;
        this.messagePublisher = messagePublisher;
    }

    public List<Product> getAllProduct() {
        return productRepository.findAll();
    }

    public Optional<Product> getProductById(Long id) {
        return productRepository.findById(id);
    }

    @Transactional
    public Product createProduct(Product product) {
        if (productRepository.existsByName(product.getName())) {
            throw new IllegalArgumentException("Name is already in use: " + product.getName());
        }

        Product savedProduct = productRepository.save(product);
        logger.info("Product created successfully: {}", savedProduct.getId());

        try {
            EmailNotification notification = EmailNotification.forNewProductCreation(savedProduct);
            messagePublisher.publishEmailNotification(notification);
        } catch (Exception e) {
            logger.error("Failed to process email notification: {}", e.getMessage());
        }

        return savedProduct;
    }

    @Transactional
    public Optional<Product> updateProduct(Long id, Product productDetails) {
        return productRepository.findById(id)
                .map(existingProduct -> {
                    existingProduct.setName(productDetails.getName());
                    existingProduct.setPrice(productDetails.getPrice());
                    existingProduct.setQuantity(productDetails.getQuantity());
                    return productRepository.save(existingProduct);
                });
    }

    @Transactional
    public boolean deleteProduct(Long id) {
        return productRepository.findById(id)
                .map(product -> {
                    productRepository.delete(product);
                    logger.info("Product deleted: {}", id);
                    return true;
                })
                .orElse(false);
    }
}