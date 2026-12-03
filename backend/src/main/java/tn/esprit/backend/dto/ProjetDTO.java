package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Projet;

public record ProjetDTO(Long id, String sujet) {
    public Projet toEntity() {
        return Projet.builder().id(id).sujet(sujet).build();
    }
}