package ie.civiclens.repository;

import ie.civiclens.model.ActualSpend;
import ie.civiclens.model.ContractAward;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActualSpendRepository extends JpaRepository<ActualSpend, Long> {
    List<ActualSpend> findByContractAward(ContractAward contractAward);
}
