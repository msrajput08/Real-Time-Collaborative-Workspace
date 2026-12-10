package com.workspace;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import com.workspace.Model.Account;
public interface AccountRepository extends JpaRepository<Account,Long> {
 Optional<Account> findByEmail(String email);
}
