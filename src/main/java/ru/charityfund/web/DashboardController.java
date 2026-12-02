package ru.charityfund.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.charityfund.repository.AccountRepository;
import ru.charityfund.repository.BeneficiaryRepository;
import ru.charityfund.repository.DonationRepository;
import ru.charityfund.repository.FundProjectRepository;

@Controller
public class DashboardController {
    private final AccountRepository accounts;
    private final BeneficiaryRepository beneficiaries;
    private final FundProjectRepository projects;
    private final DonationRepository donations;

    public DashboardController(
            AccountRepository accounts,
            BeneficiaryRepository beneficiaries,
            FundProjectRepository projects,
            DonationRepository donations) {
        this.accounts = accounts;
        this.beneficiaries = beneficiaries;
        this.projects = projects;
        this.donations = donations;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("accountCount", accounts.count());
        model.addAttribute("beneficiaryCount", beneficiaries.count());
        model.addAttribute("activeProjectCount", projects.countByStatusIgnoreCase("Активен"));
        model.addAttribute("donationTotal", donations.sumAmounts());
        return "dashboard";
    }
}
