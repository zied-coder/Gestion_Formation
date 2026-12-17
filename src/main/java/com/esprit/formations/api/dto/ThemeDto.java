package com.esprit.formations.api.dto;

import com.esprit.formations.model.ThemeFormation;

public record ThemeDto(Long id, String theme, String motsCles, int nbSessions) {

    public static ThemeDto from(ThemeFormation t) {
        return new ThemeDto(t.getId(), t.getTheme(), t.getMotsCles(), t.getSessions().size());
    }
}
