package br.edu.uniesp.devops.smp.repository;

import br.edu.uniesp.devops.smp.model.ImportedItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportedItemRepository extends JpaRepository<ImportedItem, Long> {
}
