package ie.civiclens.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "annual_financial_statements",
       uniqueConstraints = @UniqueConstraint(columnNames = {"council_id", "category_id", "year"}))
@Data
@NoArgsConstructor
public class AnnualFinancialStatement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "council_id")
    private Council council;

    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private Short year;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal budgetedAmount;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmount;

    private String sourceRef;
}
