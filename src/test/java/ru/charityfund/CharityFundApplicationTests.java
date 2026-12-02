package ru.charityfund;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.charityfund.model.Account;
import ru.charityfund.model.Beneficiary;
import ru.charityfund.model.Donation;
import ru.charityfund.model.FundProject;
import ru.charityfund.model.UserRole;
import ru.charityfund.model.Volunteer;
import ru.charityfund.repository.AccountRepository;
import ru.charityfund.repository.BeneficiaryRepository;
import ru.charityfund.repository.DonationRepository;
import ru.charityfund.repository.FundProjectRepository;
import ru.charityfund.repository.VolunteerRepository;
import ru.charityfund.service.DonationService;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CharityFundApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private BeneficiaryRepository beneficiaries;

    @Autowired
    private FundProjectRepository projects;

    @Autowired
    private DonationRepository donations;

    @Autowired
    private VolunteerRepository volunteerRepository;

    @Autowired
    private DonationService donationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registrationCreatesDonorAndEncodesPassword() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Тестовый жертвователь")
                        .param("email", "donor@test.local")
                        .param("password", "donor-password-123"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));

        Account account = accounts.findByEmailIgnoreCase("donor@test.local").orElseThrow();
        assertThat(account.getRole()).isEqualTo(UserRole.DONOR);
        assertThat(account.getPassword()).isNotEqualTo("donor-password-123");
        assertThat(passwordEncoder.matches("donor-password-123", account.getPassword())).isTrue();
    }

    @Test
    void invalidRegistrationIsRejected() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "")
                        .param("email", "not-an-email")
                        .param("password", "short"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"));
        assertThat(accounts.findByEmailIgnoreCase("not-an-email")).isEmpty();
    }

    @Test
    void donorCannotCreateBeneficiary() throws Exception {
        mockMvc.perform(post("/beneficiaries/save")
                        .with(user("donor@test.local").roles("DONOR"))
                        .with(csrf())
                        .param("fullName", "Новый получатель")
                        .param("category", "Помощь"))
                .andExpect(status().isForbidden());
        assertThat(beneficiaries.count()).isZero();
        mockMvc.perform(get("/beneficiaries").with(user("donor@test.local").roles("DONOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void beneficiarySearchUsesLiteralInputAndEscapesHtml() throws Exception {
        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setFullName("<script>alert(1)</script>");
        beneficiary.setCategory("Тестовая");
        beneficiary.setStatus("Активен");
        beneficiaries.save(beneficiary);

        mockMvc.perform(get("/beneficiaries")
                        .with(user("volunteer@test.local").roles("VOLUNTEER"))
                        .param("q", "<script>alert(1)</script>"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "&lt;script&gt;alert(1)&lt;/script&gt;")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("<script>"))));

        mockMvc.perform(get("/beneficiaries")
                        .with(user("volunteer@test.local").roles("VOLUNTEER"))
                        .param("q", "' OR 1=1 --"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Записи не найдены.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("<script>"))));
        mockMvc.perform(get("/beneficiaries")
                        .with(user("volunteer@test.local").roles("VOLUNTEER"))
                        .param("status", "Завершён"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Записи не найдены.")));
    }

    @Test
    void donationUpdatesProjectCollectedTotal() {
        Account donor = accounts.save(new Account(
                "Тестовый донор", "donor-project@test.local", "encoded", UserRole.DONOR));
        FundProject project = new FundProject();
        project.setName("Тестовый проект");
        project.setTargetAmount(new BigDecimal("1000.00"));
        project.setCollectedAmount(BigDecimal.ZERO);
        project.setStartDate(LocalDate.now());
        project.setStatus("Активен");
        project = projects.save(project);

        Donation donation = new Donation();
        donation.setAmount(new BigDecimal("125.50"));
        donation.setDonatedAt(LocalDate.now());
        donation.setMethod("Перевод");
        donation.setDonor(donor);
        donation.setProject(project);
        donation = donationService.save(donation, null);

        assertThat(projects.findById(project.getId()).orElseThrow().getCollectedAmount())
                .isEqualByComparingTo("125.50");
        donation.setAmount(new BigDecimal("200.00"));
        donationService.save(donation, project.getId());
        assertThat(projects.findById(project.getId()).orElseThrow().getCollectedAmount())
                .isEqualByComparingTo("200.00");
        donationService.delete(donation);
        assertThat(projects.findById(project.getId()).orElseThrow().getCollectedAmount())
                .isEqualByComparingTo("0.00");
    }

    @Test
    void applicationPagesRenderForAuthorizedRoles() throws Exception {
        var admin = user("admin@test.local").roles("ADMIN");
        mockMvc.perform(get("/")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/dashboard").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/about").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/projects").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/projects/new").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/beneficiaries").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/beneficiaries/new").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/volunteers").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/volunteers/new").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/donations").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/donations/new").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/users").with(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/donations").with(user("donor@test.local").roles("DONOR")))
                .andExpect(status().isOk());
    }

    @Test
    void projectAndDonationTablesRenderRelatedRecords() throws Exception {
        Account donor = accounts.save(new Account(
                "Жертвователь страницы", "donor-page@test.local", "encoded", UserRole.DONOR));
        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setFullName("Подопечный страницы");
        beneficiary.setCategory("Помощь");
        beneficiary.setStatus("Активен");
        beneficiary = beneficiaries.save(beneficiary);

        Volunteer volunteer = new Volunteer();
        volunteer.setFullName("Волонтёр страницы");
        volunteer.setStatus("Активен");
        volunteer = volunteerRepository.save(volunteer);

        FundProject project = new FundProject();
        project.setName("Проект страницы");
        project.setTargetAmount(new BigDecimal("800.00"));
        project.setCollectedAmount(BigDecimal.ZERO);
        project.setStartDate(LocalDate.now());
        project.setStatus("Активен");
        project.setBeneficiary(beneficiary);
        project.setVolunteers(java.util.Set.of(volunteer));
        project = projects.save(project);

        Donation donation = new Donation();
        donation.setAmount(new BigDecimal("50.00"));
        donation.setDonatedAt(LocalDate.now());
        donation.setMethod("Перевод");
        donation.setDonor(donor);
        donation.setProject(project);
        donations.save(donation);

        mockMvc.perform(get("/projects").with(user("staff@test.local").roles("STAFF")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Подопечный страницы")));
        mockMvc.perform(get("/projects")
                        .with(user("staff@test.local").roles("STAFF"))
                        .param("status", "Завершён"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Записи не найдены.")));
        mockMvc.perform(get("/projects/{id}/edit", project.getId())
                        .with(user("staff@test.local").roles("STAFF")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/donations").with(user("staff@test.local").roles("STAFF")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Жертвователь страницы")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Проект страницы")));
        mockMvc.perform(get("/donations/{id}/edit", donation.getId())
                        .with(user("staff@test.local").roles("STAFF")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/donations")
                        .with(user("staff@test.local").roles("STAFF"))
                        .param("projectId", project.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Жертвователь страницы")));

        Account anotherDonor = accounts.save(new Account(
                "Другой жертвователь", "another-donor@test.local", "encoded", UserRole.DONOR));
        Donation privateDonation = new Donation();
        privateDonation.setAmount(new BigDecimal("25.00"));
        privateDonation.setDonatedAt(LocalDate.now());
        privateDonation.setMethod("Перевод");
        privateDonation.setDonor(anotherDonor);
        donations.save(privateDonation);
        mockMvc.perform(get("/donations").with(user("donor-page@test.local").roles("DONOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Жертвователь страницы")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Другой жертвователь"))));
    }

    @Test
    void staffCanCreateCoreRecords() throws Exception {
        mockMvc.perform(post("/beneficiaries/save")
                        .with(user("staff@test.local").roles("STAFF"))
                        .with(csrf())
                        .param("fullName", "Получатель тест")
                        .param("category", "Социальная помощь")
                        .param("status", "Активен"))
                .andExpect(status().is3xxRedirection());

        assertThat(beneficiaries.search("Получатель тест", "", Sort.by("fullName"))).hasSize(1);
    }

    @Test
    void staffCanCreateVolunteerProjectAndDonation() throws Exception {
        mockMvc.perform(post("/volunteers/save")
                        .with(user("staff@test.local").roles("STAFF"))
                        .with(csrf())
                        .param("fullName", "Волонтёр из формы")
                        .param("joinedAt", "2026-01-01")
                        .param("status", "Активен"))
                .andExpect(status().is3xxRedirection());
        Volunteer volunteer = volunteerRepository.search(
                "Волонтёр из формы", "", Sort.by("fullName")).getFirst();

        mockMvc.perform(post("/projects/save")
                        .with(user("staff@test.local").roles("STAFF"))
                        .with(csrf())
                        .param("name", "Проект из формы")
                        .param("targetAmount", "500.00")
                        .param("startDate", "2026-01-01")
                        .param("status", "Активен")
                        .param("volunteerIds", volunteer.getId().toString()))
                .andExpect(status().is3xxRedirection());
        FundProject project = projects.search("Проект из формы", "", Sort.by("name")).getFirst();

        Account donor = accounts.save(new Account(
                "Жертвователь формы", "donor-form@test.local", "encoded", UserRole.DONOR));
        mockMvc.perform(post("/donations/save")
                        .with(user("staff@test.local").roles("STAFF"))
                        .with(csrf())
                        .param("amount", "42.50")
                        .param("donatedAt", "2026-01-02")
                        .param("method", "Перевод")
                        .param("donorId", donor.getId().toString())
                        .param("projectId", project.getId().toString()))
                .andExpect(status().is3xxRedirection());

        assertThat(projects.findById(project.getId()).orElseThrow().getCollectedAmount())
                .isEqualByComparingTo("42.50");
    }

    @Test
    void staffCanUpdateAndDeleteCoreRecordsThroughForms() throws Exception {
        var staff = user("staff@test.local").roles("STAFF");

        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setFullName("До изменения");
        beneficiary.setCategory("Помощь");
        beneficiary.setStatus("Активен");
        beneficiary = beneficiaries.save(beneficiary);
        mockMvc.perform(post("/beneficiaries/save")
                        .with(staff)
                        .with(csrf())
                        .param("id", beneficiary.getId().toString())
                        .param("fullName", "После изменения")
                        .param("category", "Лечение")
                        .param("status", "Активен"))
                .andExpect(status().is3xxRedirection());
        assertThat(beneficiaries.findById(beneficiary.getId()).orElseThrow().getFullName())
                .isEqualTo("После изменения");
        mockMvc.perform(post("/beneficiaries/{id}/delete", beneficiary.getId())
                        .with(staff)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(beneficiaries.findById(beneficiary.getId())).isEmpty();

        Volunteer volunteer = new Volunteer();
        volunteer.setFullName("Волонтёр до изменения");
        volunteer.setJoinedAt(LocalDate.of(2026, 1, 1));
        volunteer.setStatus("Активен");
        volunteer = volunteerRepository.save(volunteer);
        mockMvc.perform(post("/volunteers/save")
                        .with(staff)
                        .with(csrf())
                        .param("id", volunteer.getId().toString())
                        .param("fullName", "Волонтёр после изменения")
                        .param("joinedAt", "2026-01-02")
                        .param("status", "Активен"))
                .andExpect(status().is3xxRedirection());
        assertThat(volunteerRepository.findById(volunteer.getId()).orElseThrow().getFullName())
                .isEqualTo("Волонтёр после изменения");
        mockMvc.perform(post("/volunteers/{id}/delete", volunteer.getId())
                        .with(staff)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(volunteerRepository.findById(volunteer.getId())).isEmpty();

        FundProject project = new FundProject();
        project.setName("Проект до изменения");
        project.setTargetAmount(new BigDecimal("100.00"));
        project.setCollectedAmount(BigDecimal.ZERO);
        project.setStartDate(LocalDate.of(2026, 1, 1));
        project.setStatus("Активен");
        project = projects.save(project);
        mockMvc.perform(post("/projects/save")
                        .with(staff)
                        .with(csrf())
                        .param("id", project.getId().toString())
                        .param("name", "Проект после изменения")
                        .param("targetAmount", "200.00")
                        .param("startDate", "2026-01-02")
                        .param("status", "Активен"))
                .andExpect(status().is3xxRedirection());
        assertThat(projects.findById(project.getId()).orElseThrow().getName())
                .isEqualTo("Проект после изменения");
        mockMvc.perform(post("/projects/{id}/delete", project.getId())
                        .with(staff)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(projects.findById(project.getId())).isEmpty();

        Account donor = accounts.save(new Account(
                "Жертвователь", "crud-donor@test.local", "encoded", UserRole.DONOR));
        Donation donation = new Donation();
        donation.setAmount(new BigDecimal("10.00"));
        donation.setDonatedAt(LocalDate.of(2026, 1, 1));
        donation.setMethod("Перевод");
        donation.setDonor(donor);
        donation = donations.save(donation);
        mockMvc.perform(post("/donations/save")
                        .with(staff)
                        .with(csrf())
                        .param("id", donation.getId().toString())
                        .param("amount", "20.00")
                        .param("donatedAt", "2026-01-02")
                        .param("method", "Наличные")
                        .param("donorId", donor.getId().toString()))
                .andExpect(status().is3xxRedirection());
        assertThat(donations.findById(donation.getId()).orElseThrow().getAmount())
                .isEqualByComparingTo("20.00");
        mockMvc.perform(post("/donations/{id}/delete", donation.getId())
                        .with(staff)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(donations.findById(donation.getId())).isEmpty();
    }

    @Test
    void beneficiaryListSortsByRequestedDirection() throws Exception {
        Beneficiary zulu = new Beneficiary();
        zulu.setFullName("Янтарь");
        zulu.setCategory("Помощь");
        zulu.setStatus("Активен");
        beneficiaries.save(zulu);

        Beneficiary alpha = new Beneficiary();
        alpha.setFullName("Альфа");
        alpha.setCategory("Помощь");
        alpha.setStatus("Активен");
        beneficiaries.save(alpha);

        String ascending = mockMvc.perform(get("/beneficiaries")
                        .with(user("staff@test.local").roles("STAFF"))
                        .param("sort", "fullName")
                        .param("direction", "asc"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(ascending.indexOf("Альфа")).isLessThan(ascending.indexOf("Янтарь"));

        String descending = mockMvc.perform(get("/beneficiaries")
                        .with(user("staff@test.local").roles("STAFF"))
                        .param("sort", "fullName")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(descending.indexOf("Янтарь")).isLessThan(descending.indexOf("Альфа"));
    }
}
