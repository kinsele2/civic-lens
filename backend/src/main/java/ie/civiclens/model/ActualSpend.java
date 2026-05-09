package ie.civiclens.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "actual_spend")
@Data
@NoArgsConstructor
public class ActualSpend {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "contract_award_id")
    private ContractAward contractAward;

    @Column(precision = 15, scale = 2)
    private BigDecimal actualAmount;

    private LocalDate actualEndDate;

    @Column(precision = 15, scale = 2)
    private BigDecimal varianceAmount;

    @Column(precision = 7, scale = 4)
    private BigDecimal variancePct;

    private String sourceRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "source_type")
    private SourceType sourceType;

    @Column(nullable = false, precision = 4, scale = 3)
    private BigDecimal matchConfidence = BigDecimal.ZERO;

    public enum SourceType {
        ETENDERS, AFS, CAG
    }
}
