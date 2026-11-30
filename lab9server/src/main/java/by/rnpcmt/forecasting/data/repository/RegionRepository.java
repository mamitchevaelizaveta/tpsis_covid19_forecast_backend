package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.RegionData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RegionRepository extends JpaRepository<RegionData, Long> {
    Optional<RegionData> findByName(String name);
}