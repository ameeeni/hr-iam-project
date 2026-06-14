package tn.iteam.iam.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iteam.iam.entity.Permission;

import java.util.Optional;

public interface PermissionRepository extends JpaRepository<Permission, Long> {
    Optional<Permission> findByName(String name);
    boolean existsByName(String name);
}
