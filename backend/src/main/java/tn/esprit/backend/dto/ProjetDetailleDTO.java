package tn.esprit.backend.dto;

import tn.esprit.backend.entity.ProjetDetaille;
import java.time.LocalDate;

public record ProjetDetailleDTO(Long id, String description, String technologie,
                                Double coutProvisoire, LocalDate dateDebut) {
    public ProjetDetaille toEntity() {
        return ProjetDetaille.builder().id(id).description(description)
                .technologie(technologie).coutProvisoire(coutProvisoire)
                .dateDebut(dateDebut).build();
    }
}