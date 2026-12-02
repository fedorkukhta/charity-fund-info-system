package ru.charityfund.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "donations")
public class Donation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @NotNull
    @Column(nullable = false)
    private LocalDate donatedAt = LocalDate.now();

    @NotBlank
    @Size(max = 60)
    @Column(nullable = false, length = 60)
    private String method;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donor_id", nullable = false)
    private Account donor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private FundProject project;

    public Donation() {
    }

    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public LocalDate getDonatedAt() { return donatedAt; }
    public void setDonatedAt(LocalDate donatedAt) { this.donatedAt = donatedAt; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public Account getDonor() { return donor; }
    public void setDonor(Account donor) { this.donor = donor; }
    public FundProject getProject() { return project; }
    public void setProject(FundProject project) { this.project = project; }
}
