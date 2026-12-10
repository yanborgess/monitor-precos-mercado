package br.edu.uniesp.devops.smp.controller;

import br.edu.uniesp.devops.smp.model.ImportLog;
import br.edu.uniesp.devops.smp.model.PdfImport;
import br.edu.uniesp.devops.smp.repository.ImportLogRepository;
import br.edu.uniesp.devops.smp.service.PdfImportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/imports")
@CrossOrigin(origins = "*")
public class ImportController {

    public record AssociateItemRequest(
            Long productId,
            BigDecimal correctedPrice,
            Boolean saveMapping
    ) {}

    private final PdfImportService importService;
    private final ImportLogRepository logRepository;

    public ImportController(PdfImportService importService, ImportLogRepository logRepository) {
        this.importService = importService;
        this.logRepository = logRepository;
    }

    @GetMapping
    public List<PdfImport> listImports() {
        return importService.listAll();
    }

    @GetMapping("/{id}")
    public PdfImport getImport(@PathVariable Long id) {
        return importService.getById(id);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PdfImport uploadPdf(@RequestParam("supplierId") Long supplierId,
                               @RequestParam("file") MultipartFile file) {
        return importService.uploadAndExtract(supplierId, file);
    }

    @PutMapping("/{importId}/items/{itemId}/associate")
    public PdfImport associateItem(@PathVariable Long importId,
                                   @PathVariable Long itemId,
                                   @RequestBody AssociateItemRequest req) {
        boolean save = req.saveMapping() == null || req.saveMapping();
        return importService.associateItemManually(importId, itemId, req.productId(), req.correctedPrice(), save);
    }

    @PostMapping("/{importId}/confirm")
    public PdfImport confirmImport(@PathVariable Long importId) {
        return importService.confirmImport(importId);
    }

    @GetMapping("/{importId}/logs")
    public List<ImportLog> getImportLogs(@PathVariable Long importId) {
        return logRepository.findByImportIdOrderByTimestampAscIdAsc(importId);
    }

    @GetMapping("/logs")
    public List<ImportLog> getAllLogs() {
        return logRepository.findAllByOrderByTimestampDescIdDesc();
    }
}
