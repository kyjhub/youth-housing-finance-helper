package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.ApplicantEmploymentStatus;
import com.example.youth_housing_finance.domain.loan.model.ApplicantMarriageStatus;
import com.example.youth_housing_finance.domain.loan.model.ExistingLoanType;
import com.example.youth_housing_finance.domain.loan.model.HouseholdRole;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "applicant_profile")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ApplicantProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicantMarriageStatus maritalStatus;      // 결혼, 결혼예정, 미혼

    private Integer marriageDurationMonths; //null값 때문에 wrapper 클래스 사용

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HouseholdRole householdRole;

    private Boolean singleHouseholdHead;    // 세대주, 예비 세대주 모두 이것으로 단독세대주인지 판단

    private Boolean allHouseholdMembersHomeless;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal annualIncome;

    private Boolean dualIncomeHousehold;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ApplicantEmploymentStatus employmentStatus;

    private Integer employmentDurationMonths;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAsset;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal netAsset;

    @Column(nullable = false)
    private Integer childCount;

    private LocalDate youngestChildBirthDate;

    @OneToMany(mappedBy = "applicantProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OwnedHomeEntity> ownedHomes = new ArrayList<>();

    @OneToMany(mappedBy = "applicantProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<LoanApplicationScenarioEntity> loanApplicationScenarios = new ArrayList<>();

    private Boolean hasExistingLoan;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "applicant_existing_loan_type",
            joinColumns = @JoinColumn(name = "applicant_profile_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "loan_type", nullable = false, length = 40)
    @Builder.Default
    private Set<ExistingLoanType> existingLoanTypes = new HashSet<>();

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private Instant createdAt;
}
