package br.edu.uniesp.devops.smp.controller;

import br.edu.uniesp.devops.smp.model.Product;
import br.edu.uniesp.devops.smp.repository.PdfImportRepository;
import br.edu.uniesp.devops.smp.repository.PriceHistoryRepository;
import br.edu.uniesp.devops.smp.repository.ProductRepository;
import br.edu.uniesp.devops.smp.repository.SupplierRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "*")
public class DashboardController {

    public record ReplenishmentAlert(
            Long productId,
            String code,
            String name,
            String unit,
            Integer currentStock,
            Integer minStock,
            Integer deficit
    ) {}

    public record PriceRevisionSuggestion(
            Long productId,
            String code,
            String name,
            BigDecimal purchasePrice,
            BigDecimal currentSalePrice,
            BigDecimal currentMarginPercent,
            BigDecimal suggestedSalePrice,
            String reason
    ) {}

    public record DashboardSummary(
            long totalProducts,
            long totalSuppliers,
            long totalImports,
            long totalPriceRecords,
            List<ReplenishmentAlert> replenishmentAlerts,
            List<PriceRevisionSuggestion> priceRevisionSuggestions
    ) {}

    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final PdfImportRepository importRepository;
    private final PriceHistoryRepository historyRepository;

    @Value("${app.target-margin-percent:30.0}")
    private BigDecimal targetMarginPercent;

    public DashboardController(ProductRepository productRepository,
                               SupplierRepository supplierRepository,
                               PdfImportRepository importRepository,
                               PriceHistoryRepository historyRepository) {
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.importRepository = importRepository;
        this.historyRepository = historyRepository;
    }

    @GetMapping
    public DashboardSummary getSummary() {
        List<Product> products = productRepository.findAllByOrderByNameAsc();
        List<ReplenishmentAlert> alerts = new ArrayList<>();
        List<PriceRevisionSuggestion> suggestions = new ArrayList<>();

        for (Product p : products) {
            if (Boolean.FALSE.equals(p.getActive())) continue;

            // US-18: Sinalizar necessidade de reposição
            int stock = p.getCurrentStock() != null ? p.getCurrentStock() : 0;
            int min = p.getMinStock() != null ? p.getMinStock() : 0;
            if (stock <= min && min > 0) {
                alerts.add(new ReplenishmentAlert(
                        p.getId(), p.getCode(), p.getName(), p.getUnit(),
                        stock, min, Math.max(0, min - stock)
                ));
            }

            // US-19: Sugerir revisão do preço de venda
            if (p.getPurchasePrice() != null && p.getPurchasePrice().compareTo(BigDecimal.ZERO) > 0
                    && p.getSalePrice() != null) {
                BigDecimal cost = p.getPurchasePrice();
                BigDecimal sale = p.getSalePrice();
                BigDecimal margin = sale.compareTo(BigDecimal.ZERO) > 0
                        ? sale.subtract(cost).multiply(BigDecimal.valueOf(100)).divide(sale, 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

                BigDecimal divisor = BigDecimal.ONE.subtract(
                        targetMarginPercent.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
                BigDecimal suggested = divisor.compareTo(BigDecimal.ZERO) > 0
                        ? cost.divide(divisor, 2, RoundingMode.HALF_UP)
                        : cost.multiply(BigDecimal.valueOf(1.30)).setScale(2, RoundingMode.HALF_UP);

                if (sale.compareTo(cost) <= 0) {
                    suggestions.add(new PriceRevisionSuggestion(
                            p.getId(), p.getCode(), p.getName(), cost, sale, margin, suggested,
                            "Prejuízo: preço de compra igual ou superior ao preço de venda"
                    ));
                } else if (margin.compareTo(targetMarginPercent) < 0) {
                    suggestions.add(new PriceRevisionSuggestion(
                            p.getId(), p.getCode(), p.getName(), cost, sale, margin, suggested,
                            "Margem (" + margin + "%) abaixo da meta (" + targetMarginPercent + "%)"
                    ));
                }
            }
        }

        return new DashboardSummary(
                productRepository.count(),
                supplierRepository.count(),
                importRepository.count(),
                historyRepository.count(),
                alerts,
                suggestions
        );
    }
}
