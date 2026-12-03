package tn.esprit.backend.controller;

import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.service.IProjetService;
import tn.esprit.backend.dto.ProjetDTO;

import java.util.List;

@RestController
@RequestMapping("/projet")
@AllArgsConstructor
@CrossOrigin("http://localhost:4200")
public class ProjetController {

    private final IProjetService projetService;

    @PostMapping("/add")
    public Projet addProjet(@RequestBody ProjetDTO dto) {
        return projetService.addProjet(dto.toEntity());
    }

    @PutMapping("/update")
    public Projet updateProjet(@RequestBody ProjetDTO dto) {
        return projetService.updateProjet(dto.toEntity());
    }

    @DeleteMapping("/delete/{id}")
    public void deleteProjet(@PathVariable Long id) {
        projetService.deleteProjet(id);
    }

    @GetMapping("/get/{id}")
    public Projet getProjetById(@PathVariable Long id) {
        return projetService.getProjetById(id);
    }

    @GetMapping("/all")
    public List<Projet> getAllProjets() {
        return projetService.getAllProjets();
    }
}
