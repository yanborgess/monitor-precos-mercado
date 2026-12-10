package br.edu.uniesp.devops.smp.repository;

import br.edu.uniesp.devops.smp.model.PdfImport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PdfImportRepository extends JpaRepository<PdfImport, Long> {
    Optional<PdfImport> findFirstBySupplierIdAndFileHash(Long supplierId, String fileHash);
    List<PdfImport> findAllByOrderByImportDateDesc();
}
