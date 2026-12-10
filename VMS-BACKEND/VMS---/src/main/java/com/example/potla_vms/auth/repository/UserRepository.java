package com.example.potla_vms.auth.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole_Id(Long roleId);

    boolean existsByRole_Name(String roleName);

    long countByRole_NameAndStatus(String roleName, UserStatus status);

    List<User> findByClientIdOrderByFullNameAsc(Long clientId);

    Optional<User> findByIdAndClientId(Long id, Long clientId);

    long countByClientIdAndClientAdminTrueAndStatus(Long clientId, UserStatus status);

    List<User> findByClientIdAndClientAdminTrueAndStatus(Long clientId, UserStatus status);

    List<User> findByRole_IdInAndStatus(Collection<Long> roleIds, UserStatus status);
}
