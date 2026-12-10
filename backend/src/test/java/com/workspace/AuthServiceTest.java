package com.workspace;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.workspace.Model.*;
class AuthServiceTest {
 final AccountRepository repo=mock(AccountRepository.class);
 final PasswordEncoder encoder=mock(PasswordEncoder.class);
 final AuthService service=new AuthService(repo,encoder,mock(JwtEncoder.class));
 @Test void duplicateRegistrationRejected(){when(repo.findByEmail("a@example.test")).thenReturn(Optional.of(new Account()));assertEquals(409,assertThrows(ApiError.class,()->service.register("A","A@example.test","password123")).status.value());verify(repo,never()).saveAndFlush(any());}
 @Test void invalidPasswordRejected(){var a=new Account();a.passwordHash="hash";when(repo.findByEmail("a@example.test")).thenReturn(Optional.of(a));when(encoder.matches("bad", "hash")).thenReturn(false);assertEquals(401,assertThrows(ApiError.class,()->service.login("a@example.test","bad")).status.value());}
 @Test void missingUserRejected(){when(repo.findByEmail("a@example.test")).thenReturn(Optional.empty());assertEquals(401,assertThrows(ApiError.class,()->service.login("a@example.test","password123")).status.value());}
}
