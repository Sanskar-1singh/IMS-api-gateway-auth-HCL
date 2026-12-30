package com.ims.gatewayauth.role.repository;

import com.ims.gatewayauth.role.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByRoleName(String roleName);
}

/**
 * feature to ship here is
 * we can add manager change manager
 * admin login flow will require approval
 */