package tn.iteam.iam.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tn.iteam.iam.dto.request.RegisterRequest;

import java.util.HashMap;
import java.util.Map;

/**
 * Synchronise les nouveaux utilisateurs créés dans IAM vers le backend HR.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class HrSyncService {

    private final RestTemplate restTemplate;

    @Value("${hr.backend.url:http://localhost:8080}")
    private String hrBackendUrl;

    @Value("${hr.backend.enabled:true}")
    private boolean hrSyncEnabled;

    /**
     * Mappe le rôle IAM vers le rôle HR backend (enum: EMPLOYEE, MANAGER, HR)
     */
    public String mapToHrRole(String iamRole) {
        if (iamRole == null) return "EMPLOYEE";
        return switch (iamRole.toUpperCase().replace("ROLE_", "")) {
            case "ADMIN", "HR_MANAGER", "HR", "RH" -> "HR";
            case "MANAGER" -> "MANAGER";
            default -> "EMPLOYEE";
        };
    }

    /**
     * Envoie une requête de création d'utilisateur au backend HR.
     */
    public void syncUserToHr(RegisterRequest request, String resolvedIamRole) {
        if (!hrSyncEnabled) {
            log.info("Synchronisation HR désactivée, skipping.");
            return;
        }
        try {
            String hrRole = mapToHrRole(resolvedIamRole);

            Map<String, Object> hrUser = new HashMap<>();
            hrUser.put("username", request.getUsername());
            hrUser.put("email", request.getEmail());
            hrUser.put("password", request.getPassword()); // envoi du mot de passe en clair pour le backend HR
            hrUser.put("nom", request.getNom() != null ? request.getNom() : "");
            hrUser.put("prenom", request.getPrenom() != null ? request.getPrenom() : "");
            hrUser.put("matricule", request.getMatricule());
            hrUser.put("poste", request.getPoste());
            hrUser.put("departement", request.getDepartement());
            hrUser.put("role", hrRole);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(hrUser, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    hrBackendUrl + "/api/users",
                    HttpMethod.POST,
                    entity,
                    String.class
            );
            log.info("✅ Utilisateur synchronisé avec le backend HR: {} (status: {})",
                    request.getUsername(), response.getStatusCode());
        } catch (Exception e) {
            // On ne bloque pas l'inscription IAM si le HR backend est indisponible
            log.warn("⚠️ Impossible de synchroniser avec le backend HR: {}", e.getMessage());
        }
    }
}
