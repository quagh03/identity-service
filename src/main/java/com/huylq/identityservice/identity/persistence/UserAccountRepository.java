package com.huylq.identityservice.identity.persistence;

import com.huylq.identityservice.identity.domain.UserAccount;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

  @EntityGraph(attributePaths = "roles")
  Optional<UserAccount> findByUsername(String username);

}
