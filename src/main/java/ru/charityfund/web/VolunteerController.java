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
import ru.charityfund.model.Volunteer;
import ru.charityfund.repository.VolunteerRepository;

import java.util.Set;

@Controller
public class VolunteerController {
    private final VolunteerRepository volunteers;

    public VolunteerController(VolunteerRepository volunteers) {
        this.volunteers = volunteers;
    }

    @GetMapping("/volunteers")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'VOLUNTEER')")
    public String list(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "fullName") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            Model model) {
        Sort ordering = SortSupport.of(sort, direction, Set.of("fullName", "joinedAt", "status"), "fullName");
        model.addAttribute("volunteers", volunteers.search(q, status, ordering));
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        return "volunteers/list";
    }

    @GetMapping("/volunteers/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String createForm(Model model) {
        model.addAttribute("volunteer", new Volunteer());
        return "volunteers/form";
    }

    @GetMapping("/volunteers/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("volunteer", volunteers.findById(id).orElseThrow());
        return "volunteers/form";
    }

    @PostMapping("/volunteers/save")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String save(
            @RequestParam(required = false) Long id,
            @Valid @ModelAttribute("volunteer") Volunteer form,
            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "volunteers/form";
        }
        Volunteer volunteer = id == null ? form : volunteers.findById(id).orElseThrow();
        if (volunteer != form) {
            volunteer.setFullName(form.getFullName());
            volunteer.setPhone(form.getPhone());
            volunteer.setSkills(form.getSkills());
            volunteer.setJoinedAt(form.getJoinedAt());
            volunteer.setStatus(form.getStatus());
        }
        volunteers.save(volunteer);
        return "redirect:/volunteers";
    }

    @PostMapping("/volunteers/{id}/delete")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String delete(@PathVariable Long id) {
        volunteers.deleteById(id);
        return "redirect:/volunteers";
    }
}
