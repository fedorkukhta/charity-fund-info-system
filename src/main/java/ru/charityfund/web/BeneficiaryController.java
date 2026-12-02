package ru.charityfund.web;

import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.charityfund.model.Beneficiary;
import ru.charityfund.repository.BeneficiaryRepository;

import java.util.Set;

@Controller
public class BeneficiaryController {
    private final BeneficiaryRepository beneficiaries;

    public BeneficiaryController(BeneficiaryRepository beneficiaries) {
        this.beneficiaries = beneficiaries;
    }

    @GetMapping("/beneficiaries")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'VOLUNTEER')")
    public String list(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "fullName") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            Model model) {
        Sort ordering = SortSupport.of(sort, direction, Set.of("fullName", "category", "status", "birthDate"), "fullName");
        model.addAttribute("beneficiaries", beneficiaries.search(q, status, ordering));
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        return "beneficiaries/list";
    }

    @GetMapping("/beneficiaries/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String createForm(Model model) {
        model.addAttribute("beneficiary", new Beneficiary());
        return "beneficiaries/form";
    }

    @GetMapping("/beneficiaries/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("beneficiary", beneficiaries.findById(id).orElseThrow());
        return "beneficiaries/form";
    }

    @PostMapping("/beneficiaries/save")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String save(
            @RequestParam(required = false) Long id,
            @Valid @ModelAttribute("beneficiary") Beneficiary form,
            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "beneficiaries/form";
        }
        Beneficiary beneficiary = id == null
                ? form
                : beneficiaries.findById(id).orElseThrow();
        if (beneficiary != form) {
            beneficiary.setFullName(form.getFullName());
            beneficiary.setCategory(form.getCategory());
            beneficiary.setDescription(form.getDescription());
            beneficiary.setStatus(form.getStatus());
            beneficiary.setBirthDate(form.getBirthDate());
        }
        beneficiaries.save(beneficiary);
        return "redirect:/beneficiaries";
    }

    @PostMapping("/beneficiaries/{id}/delete")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String delete(@PathVariable Long id) {
        beneficiaries.deleteById(id);
        return "redirect:/beneficiaries";
    }
}
