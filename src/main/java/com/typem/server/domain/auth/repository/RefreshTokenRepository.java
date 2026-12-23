package com.typem.server.domain.auth.repository;

import com.typem.server.domain.auth.entity.RefreshToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** 지운 개수를 준다. 같은 토큰으로 동시에 요청하면 한 요청만 1을 받는다. */
    @Modifying
    @Query("DELETE FROM RefreshToken t WHERE t.tokenHash = :tokenHash")
    int deleteByTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("DELETE FROM RefreshToken t WHERE t.tokenHash = :tokenHash AND t.user.id = :userId")
    int deleteByTokenHashAndUserId(
            @Param("tokenHash") String tokenHash, @Param("userId") Long userId);
}
