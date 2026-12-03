package com.esprit.formations.repository;

import com.esprit.formations.model.ThemeFormation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ThemeFormationRepository extends JpaRepository<ThemeFormation, Long> {
}
