package ru.charityfund.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.charityfund.model.Account;
import ru.charityfund.model.UserRole;
import ru.charityfund.repository.AccountRepository;

@Controller
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AccountRepository accounts;

    public AdminController(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/admin/users")
    public String users(Model model) {
        model.addAttribute("accounts", accounts.findAll());
        model.addAttribute("roles", UserRole.values());
        return "users";
    }

    @PostMapping("/admin/users/{id}/role")
    public String updateRole(
            @PathVariable Long id,
            @RequestParam UserRole role,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        Account account = accounts.findById(id).orElseThrow();
        if (account.getEmail().equalsIgnoreCase(authentication.getName())) {
            redirectAttributes.addFlashAttribute("error", "Нельзя изменить роль своей учётной записи.");
        } else {
            account.setRole(role);
            accounts.save(account);
            redirectAttributes.addFlashAttribute("message", "Роль пользователя обновлена.");
        }
        return "redirect:/admin/users";
    }
}
