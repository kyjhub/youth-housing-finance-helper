package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanContractType;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.domain.loan.model.TargetHouseType;
import com.example.youth_housing_finance.domain.loan.model.UrbanAreaStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loan_application_scenario")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LoanApplicationScenarioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_profile_id", nullable = false)
    private ApplicantProfileEntity applicantProfile;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanContractType contractType;     // 갱신, 신규 = 시간 되면 구현하고, 안되면 포기

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanHousingType housingType;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TargetHouseType targetHouseType;

    @Column
    private Long referenceTransactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "desired_region_code", nullable = false)
    private LegalDongCodeEntity desiredRegion;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private UrbanAreaStatus targetHouseUrbanAreaStatus;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal deposit;

    @Column(precision = 19, scale = 2)
    private BigDecimal depositIncreaseAmount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal monthlyRent;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal maintenanceFee;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal exclusiveArea;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal requestedLoanAmount;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private Instant createdAt;
}
