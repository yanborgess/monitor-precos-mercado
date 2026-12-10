package br.edu.uniesp.devops.smp.config;

import br.edu.uniesp.devops.smp.model.Product;
import br.edu.uniesp.devops.smp.model.Supplier;
import br.edu.uniesp.devops.smp.repository.ProductRepository;
import br.edu.uniesp.devops.smp.repository.SupplierRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;

    @Value("${app.seed-enabled:true}")
    private boolean seedEnabled;

    public DataInitializer(ProductRepository productRepository, SupplierRepository supplierRepository) {
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled || productRepository.count() > 0) {
            return;
        }

        Supplier s1 = new Supplier();
        s1.setName("Distribuidora Alfa Ltda");
        s1.setCnpj("12.345.678/0001-90");
        s1.setContact("(83) 3222-1000");
        s1.setEmail("vendas@alfa.com.br");

        Supplier s2 = new Supplier();
        s2.setName("Atacado Nordeste S.A.");
        s2.setCnpj("98.765.432/0001-10");
        s2.setContact("(83) 3344-2000");
        s2.setEmail("comercial@atacadonordeste.com.br");

        supplierRepository.saveAll(List.of(s1, s2));

        productRepository.saveAll(List.of(
                createProduct("PRD-001", "Arroz Branco Tipo 1 5kg", "Mercearia", "PCT", "21.50", "28.90", 45, 20),
                createProduct("PRD-002", "Feijão Carioca 1kg", "Mercearia", "PCT", "6.80", "9.50", 12, 25),
                createProduct("PRD-003", "Óleo de Soja 900ml", "Mercearia", "UN", "5.90", "8.20", 60, 30),
                createProduct("PRD-004", "Café Torrado e Moído 500g", "Bebidas", "PCT", "14.20", "19.90", 8, 15),
                createProduct("PRD-005", "Açúcar Cristal 5kg", "Mercearia", "PCT", "16.00", "21.90", 30, 15),
                createProduct("PRD-006", "Leite Integral UHT 1L", "Laticínios", "UN", "4.30", "5.99", 90, 40)
        ));
    }

    private Product createProduct(String code, String name, String category, String unit,
                                  String purchase, String sale, int stock, int minStock) {
        Product p = new Product();
        p.setCode(code);
        p.setName(name);
        p.setCategory(category);
        p.setUnit(unit);
        p.setPurchasePrice(new BigDecimal(purchase));
        p.setSalePrice(new BigDecimal(sale));
        p.setCurrentStock(stock);
        p.setMinStock(minStock);
        p.setActive(true);
        return p;
    }
}
