package br.edu.uniesp.devops.smp.controller;

import br.edu.uniesp.devops.smp.model.Supplier;
import br.edu.uniesp.devops.smp.repository.SupplierRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
@CrossOrigin(origins = "*")
public class SupplierController {

    private final SupplierRepository supplierRepository;

    public SupplierController(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @GetMapping
    public List<Supplier> list() {
        return supplierRepository.findAllByOrderByNameAsc();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Supplier create(@Valid @RequestBody Supplier supplier) {
        supplier.setId(null);
        return supplierRepository.save(supplier);
    }

    @PutMapping("/{id}")
    public Supplier update(@PathVariable Long id, @Valid @RequestBody Supplier payload) {
        Supplier existing = supplierRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fornecedor não encontrado."));
        existing.setName(payload.getName());
        existing.setCnpj(payload.getCnpj());
        existing.setContact(payload.getContact());
        existing.setEmail(payload.getEmail());
        if (payload.getActive() != null) {
            existing.setActive(payload.getActive());
        }
        return supplierRepository.save(existing);
    }
}
