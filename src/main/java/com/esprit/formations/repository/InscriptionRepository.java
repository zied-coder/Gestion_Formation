package com.esprit.formations.repository;

import com.esprit.formations.model.Inscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {

    boolean existsByApprenantIdAndSessionId(Long apprenantId, Long sessionId);

    @Transactional
    void deleteByApprenantId(Long apprenantId);

    @Transactional
    void deleteBySessionId(Long sessionId);
}
