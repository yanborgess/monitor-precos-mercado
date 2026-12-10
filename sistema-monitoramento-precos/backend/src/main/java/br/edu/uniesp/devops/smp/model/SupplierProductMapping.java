package br.edu.uniesp.devops.smp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * US-09 / US-10: Vínculo persistente considerando fornecedor + referência + unidade + embalagem.
 */
@Entity
@Table(name = "supplier_product_mappings",
       uniqueConstraints = @UniqueConstraint(columnNames = {"supplier_id", "supplier_ref", "unit", "packaging"}))
public class SupplierProductMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(name = "supplier_ref", nullable = false, length = 80)
    private String supplierRef;

    @Column(name = "unit", nullable = false, length = 30)
    private String unit;

    @Column(name = "packaging", nullable = false, length = 60)
    private String packaging;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Supplier getSupplier() { return supplier; }
    public void setSupplier(Supplier supplier) { this.supplier = supplier; }
    public String getSupplierRef() { return supplierRef; }
    public void setSupplierRef(String supplierRef) { this.supplierRef = supplierRef; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getPackaging() { return packaging; }
    public void setPackaging(String packaging) { this.packaging = packaging; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
