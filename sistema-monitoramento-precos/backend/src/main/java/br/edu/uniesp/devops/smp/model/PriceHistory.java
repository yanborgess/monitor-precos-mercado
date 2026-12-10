package br.edu.uniesp.devops.smp.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "price_history")
public class PriceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(optional = false)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @ManyToOne(optional = false)
    @JoinColumn(name = "pdf_import_id")
    private PdfImport pdfImport;

    @Column(length = 80)
    private String supplierRef;

    @Column(length = 30)
    private String unit;

    @Column(length = 60)
    private String packaging;

    @Column(precision = 12, scale = 2)
    private BigDecimal previousPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal currentPrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal priceDifference;

    @Column(precision = 10, scale = 2)
    private BigDecimal variationPercent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PriceClassification classification;

    @Column(nullable = false)
    private LocalDateTime recordedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public Supplier getSupplier() { return supplier; }
    public void setSupplier(Supplier supplier) { this.supplier = supplier; }
    public PdfImport getPdfImport() { return pdfImport; }
    public void setPdfImport(PdfImport pdfImport) { this.pdfImport = pdfImport; }
    public String getSupplierRef() { return supplierRef; }
    public void setSupplierRef(String supplierRef) { this.supplierRef = supplierRef; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getPackaging() { return packaging; }
    public void setPackaging(String packaging) { this.packaging = packaging; }
    public BigDecimal getPreviousPrice() { return previousPrice; }
    public void setPreviousPrice(BigDecimal previousPrice) { this.previousPrice = previousPrice; }
    public BigDecimal getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(BigDecimal currentPrice) { this.currentPrice = currentPrice; }
    public BigDecimal getPriceDifference() { return priceDifference; }
    public void setPriceDifference(BigDecimal priceDifference) { this.priceDifference = priceDifference; }
    public BigDecimal getVariationPercent() { return variationPercent; }
    public void setVariationPercent(BigDecimal variationPercent) { this.variationPercent = variationPercent; }
    public PriceClassification getClassification() { return classification; }
    public void setClassification(PriceClassification classification) { this.classification = classification; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
}
