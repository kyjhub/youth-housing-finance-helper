package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.RegulationType;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "regulated_area",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_regulated_area_type_code",
                columnNames = {"regulation_type", "lawd_code"}))
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RegulatedAreaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "regulation_type", nullable = false, length = 50)
    private RegulationType regulationType;

    @Convert(converter = LawdCodeConverter.class)
    @Column(name = "lawd_code", nullable = false, length = 5)
    private LawdCode lawdCode;
}
