package ru.charityfund.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.charityfund.model.Account;
import ru.charityfund.model.UserRole;
import ru.charityfund.repository.AccountRepository;

import java.util.Optional;

@Configuration
public class AdminBootstrap {
    @Bean
    CommandLineRunner createConfiguredAdmin(
            AccountRepository accounts,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-admin.email:}") String email,
            @Value("${app.bootstrap-admin.password:}") String password) {
        return args -> {
            if (email.isBlank() != password.isBlank()) {
                throw new IllegalStateException("Set both BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD.");
            }
            if (email.isBlank()) {
                if (!accounts.existsByRole(UserRole.ADMIN)) {
                    throw new IllegalStateException(
                            "No administrator exists. Set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD.");
                }
                return;
            }
            if (password.length() < 8 || password.length() > 72) {
                throw new IllegalStateException("Bootstrap administrator password must contain 8 to 72 characters.");
            }
            Optional<Account> existingAccount = accounts.findByEmailIgnoreCase(email);
            if (existingAccount.isPresent()) {
                if (existingAccount.get().getRole() != UserRole.ADMIN) {
                    throw new IllegalStateException("Bootstrap administrator email is already assigned another role.");
                }
            } else {
                accounts.save(new Account("Администратор", email, passwordEncoder.encode(password), UserRole.ADMIN));
            }
        };
    }
}
