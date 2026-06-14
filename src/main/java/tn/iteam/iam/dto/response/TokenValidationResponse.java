package tn.iteam.iam.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TokenValidationResponse {
    private boolean valid;
    private String username;
    private String email;
    private Set<String> roles;
    private Set<String> permissions;
    private Long userId;
}
