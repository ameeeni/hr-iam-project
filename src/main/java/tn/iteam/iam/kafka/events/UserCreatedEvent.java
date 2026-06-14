package tn.iteam.iam.kafka.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCreatedEvent {
    private Long userId;
    private String username;
    private String email;
    private String matricule;
    private String nom;
    private String prenom;
    private String poste;
    private String departement;
    private LocalDate dateEmbauche;
    private String role;
    private LocalDateTime createdAt;
}
