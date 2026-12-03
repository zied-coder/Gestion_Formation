package com.esprit.formations.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

@Entity
public class ThemeFormation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^(.{3,100})?$", message = "{validation.theme}")
    private String theme;

    @Size(max = 255, message = "{validation.max}")
    private String motsCles;

    @OneToMany(mappedBy = "theme")
    private List<SessionFormation> sessions = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }
    public String getMotsCles() { return motsCles; }
    public void setMotsCles(String motsCles) { this.motsCles = motsCles; }
    public List<SessionFormation> getSessions() { return sessions; }
    public void setSessions(List<SessionFormation> sessions) { this.sessions = sessions; }
}
