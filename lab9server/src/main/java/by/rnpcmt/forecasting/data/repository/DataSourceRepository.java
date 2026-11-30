package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.DataSourceData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DataSourceRepository extends JpaRepository<DataSourceData, Long> {
    @Query(value = "SELECT * FROM data_source WHERE type = CAST(:type AS source_type)", nativeQuery = true)
    List<DataSourceData> findByType(@Param("type") String type);
}