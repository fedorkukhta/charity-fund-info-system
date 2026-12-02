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
import ru.charityfund.model.FundProject;
import ru.charityfund.model.Volunteer;
import ru.charityfund.repository.BeneficiaryRepository;
import ru.charityfund.repository.FundProjectRepository;
import ru.charityfund.repository.VolunteerRepository;
import ru.charityfund.web.form.ProjectForm;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Controller
public class ProjectController {
    private final FundProjectRepository projects;
    private final BeneficiaryRepository beneficiaries;
    private final VolunteerRepository volunteers;

    public ProjectController(
            FundProjectRepository projects,
            BeneficiaryRepository beneficiaries,
            VolunteerRepository volunteers) {
        this.projects = projects;
        this.beneficiaries = beneficiaries;
        this.volunteers = volunteers;
    }

    @GetMapping("/projects")
    public String list(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            Model model) {
        Sort ordering = SortSupport.of(sort, direction,
                Set.of("name", "targetAmount", "collectedAmount", "startDate", "status"), "name");
        model.addAttribute("projects", projects.search(q, status, ordering));
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        return "projects/list";
    }

    @GetMapping("/projects/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String createForm(Model model) {
        ProjectForm form = new ProjectForm();
        form.setStartDate(java.time.LocalDate.now());
        addProjectFormData(model, form);
        return "projects/form";
    }

    @GetMapping("/projects/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String editForm(@PathVariable Long id, Model model) {
        FundProject project = projects.findById(id).orElseThrow();
        ProjectForm form = toForm(project);
        addProjectFormData(model, form);
        return "projects/form";
    }

    @PostMapping("/projects/save")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String save(
            @RequestParam(required = false) Long id,
            @Valid @ModelAttribute("project") ProjectForm form,
            BindingResult bindingResult,
            Model model) {
        if (form.getStartDate() != null && form.getEndDate() != null
                && form.getEndDate().isBefore(form.getStartDate())) {
            bindingResult.rejectValue("endDate", "invalid", "Дата окончания должна быть не раньше даты начала.");
        }
        List<Volunteer> selectedVolunteers = volunteers.findAllById(
                form.getVolunteerIds() == null ? List.of() : form.getVolunteerIds());
        if (form.getVolunteerIds() != null
                && new LinkedHashSet<>(form.getVolunteerIds()).size() != selectedVolunteers.size()) {
            bindingResult.rejectValue("volunteerIds", "invalid", "Выбранный волонтёр не найден.");
        }
        if (bindingResult.hasErrors()) {
            addProjectFormData(model, form);
            return "projects/form";
        }

        FundProject project = id == null ? new FundProject() : projects.findById(id).orElseThrow();
        project.setName(form.getName());
        project.setDescription(form.getDescription());
        project.setTargetAmount(form.getTargetAmount());
        if (id == null) {
            project.setCollectedAmount(java.math.BigDecimal.ZERO);
        }
        project.setStartDate(form.getStartDate());
        project.setEndDate(form.getEndDate());
        project.setStatus(form.getStatus());
        project.setBeneficiary(form.getBeneficiaryId() == null
                ? null
                : beneficiaries.findById(form.getBeneficiaryId()).orElseThrow());
        project.setVolunteers(new LinkedHashSet<>(selectedVolunteers));
        projects.save(project);
        return "redirect:/projects";
    }

    @PostMapping("/projects/{id}/delete")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public String delete(@PathVariable Long id) {
        projects.deleteById(id);
        return "redirect:/projects";
    }

    private ProjectForm toForm(FundProject project) {
        ProjectForm form = new ProjectForm();
        form.setId(project.getId());
        form.setName(project.getName());
        form.setDescription(project.getDescription());
        form.setTargetAmount(project.getTargetAmount());
        form.setCollectedAmount(project.getCollectedAmount());
        form.setStartDate(project.getStartDate());
        form.setEndDate(project.getEndDate());
        form.setStatus(project.getStatus());
        form.setBeneficiaryId(project.getBeneficiary() == null ? null : project.getBeneficiary().getId());
        form.setVolunteerIds(project.getVolunteers().stream().map(Volunteer::getId).toList());
        return form;
    }

    private void addProjectFormData(Model model, ProjectForm form) {
        model.addAttribute("project", form);
        model.addAttribute("beneficiaries", beneficiaries.findAll(Sort.by("fullName")));
        model.addAttribute("volunteers", volunteers.findAll(Sort.by("fullName")));
    }
}
