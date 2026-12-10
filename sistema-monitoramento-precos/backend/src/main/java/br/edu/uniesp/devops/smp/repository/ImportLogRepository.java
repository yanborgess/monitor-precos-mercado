package br.edu.uniesp.devops.smp.repository;

import br.edu.uniesp.devops.smp.model.ImportLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ImportLogRepository extends JpaRepository<ImportLog, Long> {
    List<ImportLog> findByImportIdOrderByTimestampAscIdAsc(Long importId);
    List<ImportLog> findAllByOrderByTimestampDescIdDesc();
}
