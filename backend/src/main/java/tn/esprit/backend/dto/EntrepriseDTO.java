package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Entreprise;

public record EntrepriseDTO(Long id, String nom, String adresse) {
    public Entreprise toEntity() {
        return Entreprise.builder().id(id).nom(nom).adresse(adresse).build();
    }
}