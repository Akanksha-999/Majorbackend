package Major.Backend.repository;

import Major.Backend.model.AoiMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AoiRepository extends JpaRepository<AoiMetadata, Long> {
}