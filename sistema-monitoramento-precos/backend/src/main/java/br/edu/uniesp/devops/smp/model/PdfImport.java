package br.edu.uniesp.devops.smp.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pdf_imports")
public class PdfImport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false, length = 64)
    private String fileHash;

    @Column(nullable = false)
    private LocalDateTime importDate = LocalDateTime.now();

    private LocalDateTime confirmedDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ImportStatus status;

    private Integer totalItems = 0;
    private Integer validItemsCount = 0;
    private Integer pendingItemsCount = 0;
    private Integer extractionErrorCount = 0;

    @Column(columnDefinition = "TEXT")
    private String extractionErrors;

    @OneToMany(mappedBy = "pdfImport", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<ImportedItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Supplier getSupplier() { return supplier; }
    public void setSupplier(Supplier supplier) { this.supplier = supplier; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }
    public LocalDateTime getImportDate() { return importDate; }
    public void setImportDate(LocalDateTime importDate) { this.importDate = importDate; }
    public LocalDateTime getConfirmedDate() { return confirmedDate; }
    public void setConfirmedDate(LocalDateTime confirmedDate) { this.confirmedDate = confirmedDate; }
    public ImportStatus getStatus() { return status; }
    public void setStatus(ImportStatus status) { this.status = status; }
    public Integer getTotalItems() { return totalItems; }
    public void setTotalItems(Integer totalItems) { this.totalItems = totalItems; }
    public Integer getValidItemsCount() { return validItemsCount; }
    public void setValidItemsCount(Integer validItemsCount) { this.validItemsCount = validItemsCount; }
    public Integer getPendingItemsCount() { return pendingItemsCount; }
    public void setPendingItemsCount(Integer pendingItemsCount) { this.pendingItemsCount = pendingItemsCount; }
    public Integer getExtractionErrorCount() { return extractionErrorCount; }
    public void setExtractionErrorCount(Integer extractionErrorCount) { this.extractionErrorCount = extractionErrorCount; }
    public String getExtractionErrors() { return extractionErrors; }
    public void setExtractionErrors(String extractionErrors) { this.extractionErrors = extractionErrors; }
    public List<ImportedItem> getItems() { return items; }
    public void setItems(List<ImportedItem> items) { this.items = items; }
}
