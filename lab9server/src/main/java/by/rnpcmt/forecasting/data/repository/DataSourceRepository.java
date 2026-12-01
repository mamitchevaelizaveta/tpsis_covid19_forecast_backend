package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.DataSourceData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DataSourceRepository extends JpaRepository<DataSourceData, Long> {
    @Query("SELECT d FROM DataSourceData d WHERE d.type = :type")
    List<DataSourceData> findByType(@Param("type") String type);

    default Optional<DataSourceData> findFirstByType(String type) {
        return findByType(type).stream().findFirst();
    }
}
