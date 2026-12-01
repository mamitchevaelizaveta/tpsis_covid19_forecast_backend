package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.FactData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface FactDataRepository extends JpaRepository<FactData, Long> {

    @Query("SELECT f FROM FactData f WHERE f.region.id = :regionId " +
            "AND f.date BETWEEN :startDate AND :endDate ORDER BY f.date ASC")
    List<FactData> findByRegionAndDateRange(
            @Param("regionId") Long regionId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    List<FactData> findByRegionIdOrderByDateAsc(Long regionId);

    Optional<FactData> findFirstByRegionIdOrderByDateDesc(Long regionId);

    Optional<FactData> findFirstByOrderByDateDesc();

    boolean existsByRegionIdAndSourceIdAndDate(Long regionId, Long sourceId, LocalDate date);

    boolean existsByRegionId(Long regionId);
}
