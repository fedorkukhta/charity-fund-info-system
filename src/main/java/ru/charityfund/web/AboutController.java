package ru.charityfund.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AboutController {
    private final String authorName;
    private final String group;
    private final String institution;
    private final String contact;
    private final String experience;
    private final String startedAt;
    private final String completedAt;

    public AboutController(
            @Value("${app.author.name}") String authorName,
            @Value("${app.author.group}") String group,
            @Value("${app.author.institution}") String institution,
            @Value("${app.author.contact}") String contact,
            @Value("${app.author.experience}") String experience,
            @Value("${app.project.started-at}") String startedAt,
            @Value("${app.project.completed-at}") String completedAt) {
        this.authorName = authorName;
        this.group = group;
        this.institution = institution;
        this.contact = contact;
        this.experience = experience;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("authorName", authorName);
        model.addAttribute("group", group);
        model.addAttribute("institution", institution);
        model.addAttribute("contact", contact);
        model.addAttribute("experience", experience);
        model.addAttribute("startedAt", startedAt);
        model.addAttribute("completedAt", completedAt);
        return "about";
    }
}
