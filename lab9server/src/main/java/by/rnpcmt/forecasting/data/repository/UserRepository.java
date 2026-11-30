package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.UserData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserData, Long> {
    Optional<UserData> findByLogin(String login);
    boolean existsByLogin(String login);
}