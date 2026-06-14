package tn.iteam.iam.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iteam.iam.entity.Role;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(String name);
    boolean existsByName(String name);
}
