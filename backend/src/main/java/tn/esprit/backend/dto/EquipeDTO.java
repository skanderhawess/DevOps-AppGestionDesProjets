package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Equipe;

public record EquipeDTO(Long id, String nom, String specialite) {
    public Equipe toEntity() {
        return Equipe.builder().id(id).nom(nom).specialite(specialite).build();
    }
}