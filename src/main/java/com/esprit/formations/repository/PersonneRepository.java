package com.esprit.formations.repository;

import com.esprit.formations.model.Personne;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonneRepository extends JpaRepository<Personne, Long> {

    boolean existsByCin(String cin);

    boolean existsByCinAndIdNot(String cin, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
