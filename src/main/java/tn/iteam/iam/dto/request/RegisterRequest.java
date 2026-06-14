package tn.iteam.iam.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

@Data
public class RegisterRequest {
    @NotBlank
    private String username;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(min = 6, message = "Le mot de passe doit contenir au moins 6 caractères")
    private String password;

    // Peut être un Set ("ROLE_ADMIN", ...) ou null
    private Set<String> roles;

    // Champ simple pour le rôle (ex: "RH", "EMPLOYEE", "MANAGER")
    private String role;

    // Champs supplémentaires pour synchronisation avec le backend HR
    private String nom;
    private String prenom;
    private String matricule;
    private String poste;
    private String departement;
}
