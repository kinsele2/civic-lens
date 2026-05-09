package ie.civiclens.repository;

import ie.civiclens.model.Category;
import ie.civiclens.model.ContractAward;
import ie.civiclens.model.Council;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContractAwardRepository extends JpaRepository<ContractAward, Long> {
    Optional<ContractAward> findByEtendersNoticeId(String etendersNoticeId);
    List<ContractAward> findByCouncilAndCategory(Council council, Category category);
    List<ContractAward> findByCouncil(Council council);
}
