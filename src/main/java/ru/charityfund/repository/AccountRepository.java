package ru.charityfund.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.charityfund.model.Account;
import ru.charityfund.model.UserRole;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRole(UserRole role);
    List<Account> findByRoleOrderByFullNameAsc(UserRole role);
}
