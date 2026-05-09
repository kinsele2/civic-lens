package ie.civiclens.repository;

import ie.civiclens.model.AnnualFinancialStatement;
import ie.civiclens.model.Category;
import ie.civiclens.model.Council;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AnnualFinancialStatementRepository extends JpaRepository<AnnualFinancialStatement, Long> {
    Optional<AnnualFinancialStatement> findByCouncilAndCategoryAndYear(Council council, Category category, Short year);
    List<AnnualFinancialStatement> findByCouncilAndCategory(Council council, Category category);
    List<AnnualFinancialStatement> findByCouncil(Council council);
}
