package ru.charityfund.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.charityfund.model.Account;
import ru.charityfund.model.UserRole;
import ru.charityfund.repository.AccountRepository;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;

    public AccountService(AccountRepository accounts, PasswordEncoder passwordEncoder) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Account registerDonor(String fullName, String email, String rawPassword) {
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Пользователь с таким адресом уже зарегистрирован.");
        }
        return accounts.save(new Account(
                fullName.trim(),
                email.trim().toLowerCase(),
                passwordEncoder.encode(rawPassword),
                UserRole.DONOR));
    }
}
