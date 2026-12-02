package ru.charityfund.web;

import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.charityfund.model.Account;
import ru.charityfund.model.Donation;
import ru.charityfund.model.FundProject;
import ru.charityfund.model.UserRole;
import ru.charityfund.repository.AccountRepository;
import ru.charityfund.repository.DonationRepository;
import ru.charityfund.repository.FundProjectRepository;
import ru.charityfund.service.DonationService;
import ru.charityfund.web.form.DonationForm;

import java.time.LocalDate;
import java.util.Set;

@Controller
public class DonationController {
    private final DonationRepository donations;
    private final DonationService donationService;
    private final AccountRepository accounts;
    private final FundProjectRepository projects;

    public DonationController(
            DonationRepository donations,
            DonationService donationService,
            AccountRepository accounts,
            FundProjectRepository projects) {
        this.donations = donations;
        this.donationService = donationService;
        this.accounts = accounts;
        this.projects = projects;
    }

    @GetMapping("/donations")
    public String list(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Long projectId,
            @RequestParam(defaultValue = "donatedAt") String sort,
            @RequestParam(defaultValue = "desc") String direction,
            Authentication authentication,
            Model model) {
        Sort ordering = SortSupport.of(sort, direction, Set.of("amount", "donatedAt", "method"), "donatedAt");
        boolean donor = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_DONOR"));
        model.addAttribute("donations", donations.search(
                q, projectId, donor ? authentication.getName() : "", ordering));
        model.addAttribute("projects", projects.findAll(Sort.by("name")));
        model.addAttribute("projectId", projectId);
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        return "donations/list";
    }

    @GetMapping("/donations/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String createForm(Model model) {
        DonationForm form = new DonationForm();
        form.setDonatedAt(LocalDate.now());
        addDonationFormData(model, form);
        return "donations/form";
    }

    @GetMapping("/donations/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String editForm(@PathVariable Long id, Model model) {
        Donation donation = donations.findById(id).orElseThrow();
        DonationForm form = new DonationForm();
        form.setId(donation.getId());
        form.setAmount(donation.getAmount());
        form.setDonatedAt(donation.getDonatedAt());
        form.setMethod(donation.getMethod());
        form.setDonorId(donation.getDonor().getId());
        form.setProjectId(donation.getProject() == null ? null : donation.getProject().getId());
        addDonationFormData(model, form);
        return "donations/form";
    }

    @PostMapping("/donations/save")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String save(
            @RequestParam(required = false) Long id,
            @Valid @ModelAttribute("donation") DonationForm form,
            BindingResult bindingResult,
            Model model) {
        Account donor = form.getDonorId() == null ? null : accounts.findById(form.getDonorId()).orElse(null);
        if (donor != null && donor.getRole() != UserRole.DONOR) {
            bindingResult.rejectValue("donorId", "invalid", "Выберите учётную запись с ролью «Жертвователь».");
        }
        if (bindingResult.hasErrors()) {
            addDonationFormData(model, form);
            return "donations/form";
        }
        Donation donation = id == null ? new Donation() : donations.findById(id).orElseThrow();
        Long previousProjectId = donation.getProject() == null ? null : donation.getProject().getId();
        donation.setAmount(form.getAmount());
        donation.setDonatedAt(form.getDonatedAt());
        donation.setMethod(form.getMethod());
        donation.setDonor(donor);
        FundProject project = form.getProjectId() == null ? null : projects.findById(form.getProjectId()).orElseThrow();
        donation.setProject(project);
        donationService.save(donation, previousProjectId);
        return "redirect:/donations";
    }

    @PostMapping("/donations/{id}/delete")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String delete(@PathVariable Long id) {
        donationService.delete(donations.findById(id).orElseThrow());
        return "redirect:/donations";
    }

    private void addDonationFormData(Model model, DonationForm form) {
        model.addAttribute("donation", form);
        model.addAttribute("donors", accounts.findByRoleOrderByFullNameAsc(UserRole.DONOR));
        model.addAttribute("projects", projects.findAll(Sort.by("name")));
    }
}
