package ie.civiclens.repository;

import ie.civiclens.model.Council;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CouncilRepository extends JpaRepository<Council, Long> {
    Optional<Council> findBySlug(String slug);
}
