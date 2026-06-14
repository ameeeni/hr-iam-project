package tn.iteam.iam.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iteam.iam.dto.request.CreatePermissionRequest;
import tn.iteam.iam.dto.request.CreateRoleRequest;
import tn.iteam.iam.dto.response.RoleResponse;
import tn.iteam.iam.entity.Permission;
import tn.iteam.iam.entity.Role;
import tn.iteam.iam.exception.DuplicateResourceException;
import tn.iteam.iam.exception.ResourceNotFoundException;
import tn.iteam.iam.repository.PermissionRepository;
import tn.iteam.iam.repository.RoleRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public List<RoleResponse> getAllRoles() {
        return roleRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public RoleResponse getRoleById(Long id) {
        return roleRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + id));
    }

    @Transactional
    public RoleResponse createRole(CreateRoleRequest request) {
        if (roleRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Role already exists: " + request.getName());
        }

        Set<Permission> permissions = new HashSet<>();
        if (request.getPermissions() != null) {
            request.getPermissions().forEach(permName -> {
                Permission perm = permissionRepository.findByName(permName)
                        .orElseThrow(() -> new ResourceNotFoundException("Permission not found: " + permName));
                permissions.add(perm);
            });
        }

        Role role = Role.builder()
                .name(request.getName())
                .description(request.getDescription())
                .permissions(permissions)
                .build();

        return toResponse(roleRepository.save(role));
    }

    @Transactional
    public void deleteRole(Long id) {
        if (!roleRepository.existsById(id)) {
            throw new ResourceNotFoundException("Role not found: " + id);
        }
        roleRepository.deleteById(id);
    }

    @Transactional
    public Permission createPermission(CreatePermissionRequest request) {
        if (permissionRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Permission already exists: " + request.getName());
        }
        return permissionRepository.save(
                Permission.builder()
                        .name(request.getName())
                        .description(request.getDescription())
                        .build()
        );
    }

    public List<Permission> getAllPermissions() {
        return permissionRepository.findAll();
    }

    private RoleResponse toResponse(Role role) {
        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .permissions(role.getPermissions().stream()
                        .map(Permission::getName)
                        .collect(Collectors.toSet()))
                .build();
    }
}
