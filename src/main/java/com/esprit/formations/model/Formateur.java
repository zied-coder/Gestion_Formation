package com.esprit.formations.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Formateur extends Personne {

    @Size(max = 60, message = "{validation.max}")
    private String grade;

    @Size(max = 60, message = "{validation.max}")
    private String fonction;

    @PastOrPresent(message = "{validation.pastOrPresent}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate datePremiereFormation;

    @OneToMany(mappedBy = "formateur")
    private List<SessionFormation> sessions = new ArrayList<>();

    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public String getFonction() { return fonction; }
    public void setFonction(String fonction) { this.fonction = fonction; }
    public LocalDate getDatePremiereFormation() { return datePremiereFormation; }
    public void setDatePremiereFormation(LocalDate d) { this.datePremiereFormation = d; }
    public List<SessionFormation> getSessions() { return sessions; }
    public void setSessions(List<SessionFormation> sessions) { this.sessions = sessions; }
}
