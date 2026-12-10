package br.edu.uniesp.devops.smp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "import_logs")
public class ImportLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long importId;

    private String fileName;

    private String supplierName;

    @Column(nullable = false, length = 20)
    private String level; // INFO, WARN, ERROR

    @Column(nullable = false, length = 40)
    private String eventType; // INICIO, EXTRACAO, FALHA_PARCIAL, CONCLUIDA, ERRO

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(nullable = false)
    private LocalDateTime timestamp = LocalDateTime.now();

    public ImportLog() {}

    public ImportLog(Long importId, String fileName, String supplierName, String level, String eventType, String message) {
        this.importId = importId;
        this.fileName = fileName;
        this.supplierName = supplierName;
        this.level = level;
        this.eventType = eventType;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getImportId() { return importId; }
    public void setImportId(Long importId) { this.importId = importId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
