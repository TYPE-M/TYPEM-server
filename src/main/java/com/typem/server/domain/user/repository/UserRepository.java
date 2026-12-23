package com.typem.server.domain.user.repository;

import com.typem.server.domain.user.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByDatagsmAccountId(Long datagsmAccountId);
}
