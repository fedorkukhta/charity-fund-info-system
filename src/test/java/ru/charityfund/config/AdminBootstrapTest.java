package ru.charityfund.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import ru.charityfund.model.Account;
import ru.charityfund.model.UserRole;
import ru.charityfund.repository.AccountRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminBootstrapTest {
    private static final String ADMIN_EMAIL = "admin@example.test";
    private static final String STAFF_EMAIL = "staff@example.test";
    private static final String VOLUNTEER_EMAIL = "volunteer@example.test";
    private static final String DONOR_EMAIL = "donor@example.test";
    private static final String ADMIN_PASSWORD = "admin-demo-pass";
    private static final String STAFF_PASSWORD = "staff-demo-pass";
    private static final String VOLUNTEER_PASSWORD = "volunteer-demo-pass";
    private static final String DONOR_PASSWORD = "donor-demo-pass";

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void createsAllConfiguredRolesWithBcryptPasswords() throws Exception {
        AccountRepository accounts = mock(AccountRepository.class);
        when(accounts.findByEmailIgnoreCase(any())).thenReturn(Optional.empty());
        when(accounts.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        runner(accounts,
                ADMIN_EMAIL, ADMIN_PASSWORD,
                STAFF_EMAIL, STAFF_PASSWORD,
                VOLUNTEER_EMAIL, VOLUNTEER_PASSWORD,
                DONOR_EMAIL, DONOR_PASSWORD).run();

        var savedAccounts = org.mockito.ArgumentCaptor.forClass(Account.class);
        verify(accounts, times(4)).save(savedAccounts.capture());
        Map<UserRole, Account> byRole = savedAccounts.getAllValues().stream()
                .collect(Collectors.toMap(Account::getRole, Function.identity()));

        assertThat(byRole).containsKeys(UserRole.ADMIN, UserRole.STAFF, UserRole.VOLUNTEER, UserRole.DONOR);
        assertEncodedPassword(byRole.get(UserRole.ADMIN), ADMIN_EMAIL, ADMIN_PASSWORD);
        assertEncodedPassword(byRole.get(UserRole.STAFF), STAFF_EMAIL, STAFF_PASSWORD);
        assertEncodedPassword(byRole.get(UserRole.VOLUNTEER), VOLUNTEER_EMAIL, VOLUNTEER_PASSWORD);
        assertEncodedPassword(byRole.get(UserRole.DONOR), DONOR_EMAIL, DONOR_PASSWORD);
    }

    @Test
    void leavesExistingSameRoleAccountsAndPasswordsUnchanged() throws Exception {
        AccountRepository accounts = mock(AccountRepository.class);
        List<Account> existingAccounts = List.of(
                new Account("Администратор", ADMIN_EMAIL, "admin-existing-hash", UserRole.ADMIN),
                new Account("Сотрудник", STAFF_EMAIL, "staff-existing-hash", UserRole.STAFF),
                new Account("Волонтёр", VOLUNTEER_EMAIL, "volunteer-existing-hash", UserRole.VOLUNTEER),
                new Account("Жертвователь", DONOR_EMAIL, "donor-existing-hash", UserRole.DONOR));
        existingAccounts.forEach(account -> when(accounts.findByEmailIgnoreCase(account.getEmail()))
                .thenReturn(Optional.of(account)));

        runner(accounts,
                ADMIN_EMAIL, "new-admin-pass",
                STAFF_EMAIL, "new-staff-pass",
                VOLUNTEER_EMAIL, "new-volunteer-pass",
                DONOR_EMAIL, "new-donor-pass").run();

        verify(accounts, never()).save(any(Account.class));
        assertThat(existingAccounts).extracting(Account::getPassword)
                .containsExactly("admin-existing-hash", "staff-existing-hash", "volunteer-existing-hash",
                        "donor-existing-hash");
    }

    @Test
    void rejectsIncompleteOptionalAccountPair() {
        AccountRepository accounts = mock(AccountRepository.class);
        when(accounts.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.empty());
        when(accounts.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatThrownBy(() -> runner(accounts,
                ADMIN_EMAIL, ADMIN_PASSWORD,
                STAFF_EMAIL, "",
                "", "",
                "", "").run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BOOTSTRAP_STAFF_EMAIL")
                .hasMessageContaining("BOOTSTRAP_STAFF_PASSWORD");
    }

    @Test
    void allowsOptionalRoleAccountsToRemainUnconfiguredWhenAdminExists() throws Exception {
        AccountRepository accounts = mock(AccountRepository.class);
        when(accounts.existsByRole(UserRole.ADMIN)).thenReturn(true);

        runner(accounts,
                "", "",
                "", "",
                "", "",
                "", "").run();

        verify(accounts, never()).save(any(Account.class));
    }

    @Test
    void stillRequiresAnAdministratorWhenNoAdministratorExists() {
        AccountRepository accounts = mock(AccountRepository.class);
        when(accounts.existsByRole(UserRole.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> runner(accounts,
                "", "",
                "", "",
                "", "",
                "", "").run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BOOTSTRAP_ADMIN_EMAIL")
                .hasMessageContaining("BOOTSTRAP_ADMIN_PASSWORD");
    }

    @Test
    void rejectsEmailAlreadyOwnedByAnotherRole() {
        AccountRepository accounts = mock(AccountRepository.class);
        when(accounts.findByEmailIgnoreCase(ADMIN_EMAIL))
                .thenReturn(Optional.of(new Account("Администратор", ADMIN_EMAIL, "hash", UserRole.ADMIN)));
        when(accounts.findByEmailIgnoreCase(STAFF_EMAIL))
                .thenReturn(Optional.of(new Account("Существующий", STAFF_EMAIL, "hash", UserRole.DONOR)));

        assertThatThrownBy(() -> runner(accounts,
                ADMIN_EMAIL, ADMIN_PASSWORD,
                STAFF_EMAIL, STAFF_PASSWORD,
                "", "",
                "", "").run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BOOTSTRAP_STAFF_EMAIL")
                .hasMessageContaining("another role");

        verify(accounts, never()).save(any(Account.class));
    }

    @Test
    void enforcesExistingPasswordLengthRange() {
        AccountRepository accounts = mock(AccountRepository.class);
        when(accounts.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> runner(accounts,
                ADMIN_EMAIL, "short",
                "", "",
                "", "",
                "", "").run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BOOTSTRAP_ADMIN_PASSWORD")
                .hasMessageContaining("8 to 72");
    }

    private CommandLineRunner runner(
            AccountRepository accounts,
            String adminEmail,
            String adminPassword,
            String staffEmail,
            String staffPassword,
            String volunteerEmail,
            String volunteerPassword,
            String donorEmail,
            String donorPassword) {
        return new AdminBootstrap().createConfiguredAccounts(
                accounts,
                passwordEncoder,
                adminEmail,
                adminPassword,
                staffEmail,
                staffPassword,
                volunteerEmail,
                volunteerPassword,
                donorEmail,
                donorPassword);
    }

    private void assertEncodedPassword(Account account, String expectedEmail, String rawPassword) {
        assertThat(account.getEmail()).isEqualTo(expectedEmail);
        assertThat(account.getPassword()).isNotEqualTo(rawPassword);
        assertThat(passwordEncoder.matches(rawPassword, account.getPassword())).isTrue();
    }
}
