package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.ImportMetadataData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ImportMetadataRepository extends JpaRepository<ImportMetadataData, Long> {
    List<ImportMetadataData> findAllByOrderByImportedAtDesc();

    Optional<ImportMetadataData> findFirstByOrderByImportedAtDesc();
}
