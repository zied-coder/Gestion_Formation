package com.esprit.formations.repository;

import com.esprit.formations.model.SessionFormation;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Criteres de recherche : theme + periode (sessions qui se deroulent entre "du" et "au"). */
public final class SessionSpecifications {

    private SessionSpecifications() {}

    public static Specification<SessionFormation> criteres(Long themeId, LocalDate du, LocalDate au) {
        return (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            if (themeId != null) {
                predicats.add(cb.equal(root.get("theme").get("id"), themeId));
            }
            if (du != null) {
                predicats.add(cb.greaterThanOrEqualTo(root.get("dateDebut"), du));
            }
            if (au != null) {
                predicats.add(cb.lessThanOrEqualTo(root.get("dateFin"), au));
            }
            return cb.and(predicats.toArray(new Predicate[0]));
        };
    }
}
