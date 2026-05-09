package ie.civiclens.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "contract_awards")
@Data
@NoArgsConstructor
public class ContractAward {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "council_id")
    private Council council;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, unique = true)
    private String etendersNoticeId;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String contractorName;
    private String companyReg;

    @Column(precision = 15, scale = 2)
    private BigDecimal awardedAmount;

    private LocalDate awardDate;
    private LocalDate startDate;
    private LocalDate plannedEndDate;
    private Short bidsReceived;

    @Column(precision = 15, scale = 2)
    private BigDecimal lowestBid;

    @Column(precision = 15, scale = 2)
    private BigDecimal highestBid;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "varchar(10)[]")
    private List<String> cpvCodes;

    private Boolean isSme;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ContractStatus status = ContractStatus.ACTIVE;

    public enum ContractStatus {
        ACTIVE, COMPLETE, OVERRUN, PLANNED, ABANDONED
    }
}
