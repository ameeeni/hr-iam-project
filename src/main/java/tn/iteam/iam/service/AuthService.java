package tn.iteam.iam.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iteam.iam.dto.request.LoginRequest;
import tn.iteam.iam.dto.request.RegisterRequest;
import tn.iteam.iam.dto.response.AuthResponse;
import tn.iteam.iam.dto.response.TokenValidationResponse;
import tn.iteam.iam.entity.Permission;
import tn.iteam.iam.entity.Role;
import tn.iteam.iam.entity.User;
import tn.iteam.iam.exception.DuplicateResourceException;
import tn.iteam.iam.exception.ResourceNotFoundException;
import tn.iteam.iam.kafka.events.UserCreatedEvent;
import tn.iteam.iam.kafka.producer.KafkaProducerService;
import tn.iteam.iam.repository.RoleRepository;
import tn.iteam.iam.repository.UserRepository;
import tn.iteam.iam.util.JwtUtil;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final HrSyncService hrSyncService;
    private final KafkaProducerService kafkaProducerService;


    /**
     * Normalise un nom de rôle reçu depuis le frontend en nom de rôle IAM.
     * Ex: "RH" → "ROLE_RH", "EMPLOYEE" → "ROLE_EMPLOYEE", "ROLE_ADMIN" → "ROLE_ADMIN"
     */
    private String normalizeRoleName(String raw) {
        if (raw == null) return "ROLE_USER";
        String upper = raw.trim().toUpperCase();
        if (upper.startsWith("ROLE_")) return upper;
        return "ROLE_" + upper;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Vérifier les doublons AVANT de créer
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("Username already taken: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already in use: " + request.getEmail());
        }

        // Résoudre les rôles
        Set<Role> roles = new HashSet<>();
        String resolvedRoleName = "ROLE_USER";

        if (request.getRole() != null && !request.getRole().isBlank()) {
            // Champ role unique (ex: "HR", "EMPLOYEE", "MANAGER")
            resolvedRoleName = normalizeRoleName(request.getRole());
            String finalRoleName = resolvedRoleName;
            Role role = roleRepository.findByName(finalRoleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + finalRoleName));
            roles.add(role);
        } else if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            for (String roleName : request.getRoles()) {
                String normalized = normalizeRoleName(roleName);
                Role role = roleRepository.findByName(normalized)
                        .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + normalized));
                roles.add(role);
            }
            resolvedRoleName = normalizeRoleName(request.getRoles().iterator().next());
        } else {
            roleRepository.findByName("ROLE_USER").ifPresent(roles::add);
        }

        // Créer l'utilisateur UNE SEULE FOIS
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .matricule(request.getMatricule())
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .poste(request.getPoste())
                .departement(request.getDepartement())
                .roles(roles)
                .enabled(true)
                .build();

        User savedUser = userRepository.save(user);

        // Envoyer l'événement Kafka
        UserCreatedEvent event = UserCreatedEvent.builder()
                .userId(savedUser.getId())
                .username(savedUser.getUsername())
                .email(savedUser.getEmail())
                .matricule(savedUser.getMatricule())
                .nom(savedUser.getNom())
                .prenom(savedUser.getPrenom())
                .poste(savedUser.getPoste())
                .departement(savedUser.getDepartement())
                .role(resolvedRoleName)
                .createdAt(LocalDateTime.now())
                .build();

        kafkaProducerService.sendUserCreatedEvent(event);

        // Synchronisation avec le backend HR (non bloquant)
        hrSyncService.syncUserToHr(request, resolvedRoleName);

        String accessToken = jwtUtil.generateAccessToken(savedUser);
        String refreshToken = jwtUtil.generateRefreshToken(savedUser);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpiration())
                .username(savedUser.getUsername())
                .email(savedUser.getEmail())
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getUsername()));

        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpiration())
                .username(user.getUsername())
                .email(user.getEmail())
                .build();
    }

    public TokenValidationResponse validateToken(String token) {
        if (!jwtUtil.isTokenValid(token)) {
            return TokenValidationResponse.builder().valid(false).build();
        }

        String username = jwtUtil.extractUsername(token);
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null || !user.isEnabled()) {
            return TokenValidationResponse.builder().valid(false).build();
        }

        Set<String> roles = user.getRoles().stream()
                .map(Role::getName).collect(Collectors.toSet());

        Set<String> permissions = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(Permission::getName)
                .collect(Collectors.toSet());

        return TokenValidationResponse.builder()
                .valid(true)
                .username(user.getUsername())
                .email(user.getEmail())
                .userId(user.getId())
                .roles(roles)
                .permissions(permissions)
                .build();
    }

    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtUtil.isTokenValid(refreshToken)) {
            throw new RuntimeException("Invalid refresh token");
        }
        String username = jwtUtil.extractUsername(refreshToken);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String newAccessToken = jwtUtil.generateAccessToken(user);
        String newRefreshToken = jwtUtil.generateRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpiration())
                .username(user.getUsername())
                .email(user.getEmail())
                .build();
    }
}
