package vn.iotstar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.iotstar.entity.UserToken;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserTokenRepository extends JpaRepository<UserToken, Long> {
    Optional<UserToken> findByJti(String jti);
    Optional<UserToken> findByToken(String token);
    List<UserToken> findByUserIdOrderByCreatedAtDesc(Integer userId);

    @Query("SELECT t FROM UserToken t WHERE t.user.id = :userId AND t.expired = false AND t.revoked = false")
    List<UserToken> findAllValidTokensByUser(@Param("userId") Integer userId);
}
