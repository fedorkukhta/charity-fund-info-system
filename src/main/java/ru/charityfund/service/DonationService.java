package ru.charityfund.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.charityfund.model.Donation;
import ru.charityfund.model.FundProject;
import ru.charityfund.repository.DonationRepository;
import ru.charityfund.repository.FundProjectRepository;

@Service
public class DonationService {
    private final DonationRepository donations;
    private final FundProjectRepository projects;

    public DonationService(DonationRepository donations, FundProjectRepository projects) {
        this.donations = donations;
        this.projects = projects;
    }

    @Transactional
    public Donation save(Donation donation, Long previousProjectId) {
        Donation saved = donations.save(donation);
        refreshProjectAmount(previousProjectId);
        Long currentProjectId = saved.getProject() == null ? null : saved.getProject().getId();
        if (currentProjectId != null && !currentProjectId.equals(previousProjectId)) {
            refreshProjectAmount(currentProjectId);
        }
        return saved;
    }

    @Transactional
    public void delete(Donation donation) {
        Long projectId = donation.getProject() == null ? null : donation.getProject().getId();
        donations.delete(donation);
        refreshProjectAmount(projectId);
    }

    private void refreshProjectAmount(Long projectId) {
        if (projectId != null) {
            FundProject project = projects.findById(projectId).orElseThrow();
            project.setCollectedAmount(donations.sumAmountsForProject(projectId));
        }
    }
}
