package com.esprit.formations.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Apprenant extends Personne {

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^([A-Za-z0-9-]{3,20})?$", message = "{validation.numero}")
    private String numero;

    @PastOrPresent(message = "{validation.pastOrPresent}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate datePremiereInscription;

    @OneToMany(mappedBy = "apprenant")
    private List<Inscription> inscriptions = new ArrayList<>();

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public LocalDate getDatePremiereInscription() { return datePremiereInscription; }
    public void setDatePremiereInscription(LocalDate d) { this.datePremiereInscription = d; }
    public List<Inscription> getInscriptions() { return inscriptions; }
    public void setInscriptions(List<Inscription> inscriptions) { this.inscriptions = inscriptions; }
}
