package br.edu.uniesp.devops.smp.controller;

import br.edu.uniesp.devops.smp.model.Product;
import br.edu.uniesp.devops.smp.repository.ProductRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*")
public class ProductController {

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping
    public List<Product> list(@RequestParam(required = false) String search) {
        if (search != null && !search.isBlank()) {
            return productRepository.searchByNameOrCode(search.trim());
        }
        return productRepository.findAllByOrderByNameAsc();
    }

    @GetMapping("/{id}")
    public Product getById(@PathVariable Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody Product product) {
        product.setId(null);
        return productRepository.save(product);
    }

    @PutMapping("/{id}")
    public Product update(@PathVariable Long id, @Valid @RequestBody Product payload) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));

        existing.setCode(payload.getCode());
        existing.setName(payload.getName());
        existing.setCategory(payload.getCategory());
        existing.setUnit(payload.getUnit());
        existing.setPurchasePrice(payload.getPurchasePrice());
        existing.setSalePrice(payload.getSalePrice());
        existing.setCurrentStock(payload.getCurrentStock());
        existing.setMinStock(payload.getMinStock());
        if (payload.getActive() != null) {
            existing.setActive(payload.getActive());
        }
        return productRepository.save(existing);
    }
}
