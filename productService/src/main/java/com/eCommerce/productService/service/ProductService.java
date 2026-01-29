package com.eCommerce.productService.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.eCommerce.productService.entity.AvailabilityStatus;
import com.eCommerce.productService.entity.Product;
import com.eCommerce.productService.exception.ResourceNotFoundException;
import com.eCommerce.productService.repository.ProductRepository;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProductService {

    @Autowired
    private ProductRepository repository;

    public List<Product> getAllProducts() {
        return repository.findAll();
    }

    public Product getProductById(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));
    }
    
    public List<Product> searchProducts(String keyword) {
        return repository.findByNameContainingIgnoreCase(keyword);
    }
    
    public List<Product> getProductsByCategory(String category) {
        return repository.findByCategory(category);
    }

    public List<Product> getByIdsPreserveOrder(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return Collections.emptyList();

        // fetch all in one query
        List<Product> fetched = repository.findByProductIDIn(ids);

        // index by id
        Map<Long, Product> map = fetched.stream()
                .collect(Collectors.toMap(Product::getProductID, p -> p));

        // return in the same order as input, skipping missing ids safely
        List<Product> ordered = new ArrayList<>(ids.size());
        for (Long id : ids) {
            Product p = map.get(id);
            if (p != null) ordered.add(p);
        }
        return ordered;
    }

    public Product createProduct(Product product) {
    	if (repository.findByName(product.getName()).isPresent()) {
    	    throw new IllegalArgumentException("Product already exists");
    	}
        return repository.save(product);
    }
    
    public Page<Product> getAllPaginated(int page, int size, String sortBy) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));
        return repository.findAll(pageable);
    }
    
    //FUZZY SEARCH LOOSE
    public String buildLoosePattern(String keyword) {
        return "%" + keyword.chars()
            .mapToObj(c -> String.valueOf((char)c))
            .collect(Collectors.joining("%")) + "%";
    }
    
    public List<Product> looseFuzzySearch(String keyword) {
        String pattern = buildLoosePattern(keyword);
        return repository.fuzzyLooseMatch(pattern);
    }
    

    public Product updateProduct(Long id, Product updatedProduct) {
        Product existing = getProductById(id);
        existing.setName(updatedProduct.getName());
        existing.setDescription(updatedProduct.getDescription());
        existing.setPrice(updatedProduct.getPrice());
        existing.setCategory(updatedProduct.getCategory());
        existing.setImageURL(updatedProduct.getImageURL());
        existing.setQuantity(updatedProduct.getQuantity());
        return repository.save(existing);
    }
    
    
    public void deleteProduct(Long id) {
        repository.deleteById(id);
    }

	public List<Product> createProducts(@Valid List<Product> products) {
		// TODO Auto-generated method stub
		return repository.saveAll(products);
	}
	
	//update the availability
	public Product reserveProduct(Long id, int qty) {
        Product product = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (product.getAvailability() == AvailabilityStatus.UNAVAILABLE || product.getQuantity() < qty) {
            throw new IllegalStateException("Product unavailable or insufficient stock");
        }

        product.setQuantity(product.getQuantity() - qty);
        repository.save(product); // @PreUpdate will update availability automatically
        return product;
    }
	//without updating the product only checking the availability and adding into cart
		public Product reserveProductCart(Long id, int qty) {
	        Product product = repository.findById(id)
	                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

	        if (product.getAvailability() == AvailabilityStatus.UNAVAILABLE || product.getQuantity() < qty) {
	            throw new IllegalStateException("Product unavailable or insufficient stock");
	        }

	        //product.setQuantity(product.getQuantity() - qty);
	        //repository.save(product); // @PreUpdate will update availability automatically
	        return product;
	    }
	
	public Product releaseProduct(Long id, int qty) {
	    Product product = repository.findById(id)
	            .orElseThrow(() -> new IllegalArgumentException("Product not found"));

	    product.setQuantity(product.getQuantity() + qty);

	    //if (product.getQuantity() > 0) {
	    //    product.setAvailability(AvailabilityStatus.AVAILABLE);
	    //}

	    return repository.save(product);
	}


}