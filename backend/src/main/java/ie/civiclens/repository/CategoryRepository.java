package ie.civiclens.repository;

import ie.civiclens.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findBySlug(String slug);
    Optional<Category> findByNameContainingIgnoreCase(String name);
    Optional<Category> findByCpvPrefix(String cpvPrefix);
}
