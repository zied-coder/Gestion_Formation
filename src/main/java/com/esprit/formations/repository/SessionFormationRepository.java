package com.esprit.formations.repository;

import com.esprit.formations.model.SessionFormation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SessionFormationRepository
        extends JpaRepository<SessionFormation, Long>, JpaSpecificationExecutor<SessionFormation> {

    boolean existsByThemeId(Long themeId);

    boolean existsByFormateurId(Long formateurId);

    java.util.List<SessionFormation> findTop5ByDateFinGreaterThanEqualOrderByDateDebutAsc(java.time.LocalDate date);
}
