package br.edu.uniesp.devops.smp.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "imported_items")
public class ImportedItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "pdf_import_id")
    @JsonBackReference
    private PdfImport pdfImport;

    private Integer lineNumber;

    @Column(length = 80)
    private String supplierRef;

    @Column(nullable = false)
    private String description;

    @Column(length = 30)
    private String unit;

    @Column(length = 60)
    private String packaging;

    @Column(precision = 12, scale = 2)
    private BigDecimal quantity;

    @Column(precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    @Enumerated(EnumType.STRING)
    private AssociationStatus associationStatus;

    private Boolean validPrice = true;

    private String invalidReason;

    @Enumerated(EnumType.STRING)
    private PriceClassification classification;

    @Column(precision = 12, scale = 2)
    private BigDecimal previousPrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal priceDifference;

    @Column(precision = 10, scale = 2)
    private BigDecimal variationPercent;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public PdfImport getPdfImport() { return pdfImport; }
    public void setPdfImport(PdfImport pdfImport) { this.pdfImport = pdfImport; }
    public Integer getLineNumber() { return lineNumber; }
    public void setLineNumber(Integer lineNumber) { this.lineNumber = lineNumber; }
    public String getSupplierRef() { return supplierRef; }
    public void setSupplierRef(String supplierRef) { this.supplierRef = supplierRef; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getPackaging() { return packaging; }
    public void setPackaging(String packaging) { this.packaging = packaging; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public AssociationStatus getAssociationStatus() { return associationStatus; }
    public void setAssociationStatus(AssociationStatus associationStatus) { this.associationStatus = associationStatus; }
    public Boolean getValidPrice() { return validPrice; }
    public void setValidPrice(Boolean validPrice) { this.validPrice = validPrice; }
    public String getInvalidReason() { return invalidReason; }
    public void setInvalidReason(String invalidReason) { this.invalidReason = invalidReason; }
    public PriceClassification getClassification() { return classification; }
    public void setClassification(PriceClassification classification) { this.classification = classification; }
    public BigDecimal getPreviousPrice() { return previousPrice; }
    public void setPreviousPrice(BigDecimal previousPrice) { this.previousPrice = previousPrice; }
    public BigDecimal getPriceDifference() { return priceDifference; }
    public void setPriceDifference(BigDecimal priceDifference) { this.priceDifference = priceDifference; }
    public BigDecimal getVariationPercent() { return variationPercent; }
    public void setVariationPercent(BigDecimal variationPercent) { this.variationPercent = variationPercent; }
}
