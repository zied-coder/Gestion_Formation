package com.esprit.formations.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"apprenant_id", "session_id"}))
public class Inscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "{validation.required}")
    @PastOrPresent(message = "{validation.pastOrPresent}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateInscription;

    @ManyToOne(optional = false)
    @JoinColumn(name = "apprenant_id")
    private Apprenant apprenant;

    @ManyToOne(optional = false)
    @JoinColumn(name = "session_id")
    private SessionFormation session;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate dateInscription) { this.dateInscription = dateInscription; }
    public Apprenant getApprenant() { return apprenant; }
    public void setApprenant(Apprenant apprenant) { this.apprenant = apprenant; }
    public SessionFormation getSession() { return session; }
    public void setSession(SessionFormation session) { this.session = session; }
}
