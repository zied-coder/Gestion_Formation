package com.esprit.formations.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Personne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^(\\d{8})?$", message = "{validation.cin}")
    @Column(unique = true, length = 20)
    private String cin;

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^([\\p{L}][\\p{L} '’\\-]{1,49})?$", message = "{validation.name}")
    private String prenom;

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^([\\p{L}][\\p{L} '’\\-]{1,49})?$", message = "{validation.name}")
    private String nom;

    @NotNull(message = "{validation.required}")
    @Past(message = "{validation.past}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateNaissance;

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^([^@\\s]+@[^@\\s]+\\.[^@\\s]{2,})?$", message = "{validation.email}")
    @jakarta.validation.constraints.Size(max = 120, message = "{validation.max}")
    @Column(unique = true, length = 120)
    private String email;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCin() { return cin; }
    public void setCin(String cin) { this.cin = cin; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    @Transient
    public String getNomComplet() { return prenom + " " + nom; }
}
