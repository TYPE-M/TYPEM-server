package com.typem.server.domain.test.repository;

import com.typem.server.domain.test.entity.AptitudeTest;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AptitudeTestRepository extends JpaRepository<AptitudeTest, String> {

    /**
     * 검사를 잠그고 가져온다. 같은 검사의 답 저장과 완료가 한 번에 하나씩 처리된다.
     *
     * <p>먼저 끝난 요청의 변경을 볼 수 있도록 트랜잭션의 첫 조회로 써야 한다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM AptitudeTest t WHERE t.id = :id")
    Optional<AptitudeTest> findByIdForUpdate(@Param("id") String id);
}
