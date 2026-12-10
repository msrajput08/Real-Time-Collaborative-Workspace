package com.workspace;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import com.workspace.Model.Account;
public interface AccountRepository extends JpaRepository<Account,Long> {
 Optional<Account> findByEmail(String email);
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select a from Account a where a.id=:id")
 Optional<Account> findLockedById(@org.springframework.data.repository.query.Param("id") long id);
}
