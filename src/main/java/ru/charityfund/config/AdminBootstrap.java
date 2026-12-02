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
    CommandLineRunner createConfiguredAccounts(
            AccountRepository accounts,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-admin.email:}") String adminEmail,
            @Value("${app.bootstrap-admin.password:}") String adminPassword,
            @Value("${app.bootstrap-staff.email:}") String staffEmail,
            @Value("${app.bootstrap-staff.password:}") String staffPassword,
            @Value("${app.bootstrap-volunteer.email:}") String volunteerEmail,
            @Value("${app.bootstrap-volunteer.password:}") String volunteerPassword,
            @Value("${app.bootstrap-donor.email:}") String donorEmail,
            @Value("${app.bootstrap-donor.password:}") String donorPassword) {
        return args -> {
            bootstrapAccount(accounts, passwordEncoder,
                    adminEmail, adminPassword, UserRole.ADMIN, "Администратор",
                    "BOOTSTRAP_ADMIN_EMAIL", "BOOTSTRAP_ADMIN_PASSWORD");
            if (adminEmail.isBlank()) {
                if (!accounts.existsByRole(UserRole.ADMIN)) {
                    throw new IllegalStateException(
                            "No administrator exists. Set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD.");
                }
            }
            bootstrapAccount(accounts, passwordEncoder,
                    staffEmail, staffPassword, UserRole.STAFF, "Сотрудник",
                    "BOOTSTRAP_STAFF_EMAIL", "BOOTSTRAP_STAFF_PASSWORD");
            bootstrapAccount(accounts, passwordEncoder,
                    volunteerEmail, volunteerPassword, UserRole.VOLUNTEER, "Волонтёр",
                    "BOOTSTRAP_VOLUNTEER_EMAIL", "BOOTSTRAP_VOLUNTEER_PASSWORD");
            bootstrapAccount(accounts, passwordEncoder,
                    donorEmail, donorPassword, UserRole.DONOR, "Жертвователь",
                    "BOOTSTRAP_DONOR_EMAIL", "BOOTSTRAP_DONOR_PASSWORD");
        };
    }

    private void bootstrapAccount(
            AccountRepository accounts,
            PasswordEncoder passwordEncoder,
            String email,
            String password,
            UserRole role,
            String fullName,
            String emailVariable,
            String passwordVariable) {
        if (email.isBlank() != password.isBlank()) {
            throw new IllegalStateException("Set both " + emailVariable + " and " + passwordVariable + ".");
        }
        if (email.isBlank()) {
            return;
        }
        if (password.length() < 8 || password.length() > 72) {
            throw new IllegalStateException(
                    passwordVariable + " must contain 8 to 72 characters.");
        }

        Optional<Account> existingAccount = accounts.findByEmailIgnoreCase(email);
        if (existingAccount.isPresent()) {
            if (existingAccount.get().getRole() != role) {
                throw new IllegalStateException(emailVariable + " is already assigned another role.");
            }
            return;
        }
        accounts.save(new Account(fullName, email, passwordEncoder.encode(password), role));
    }
}
