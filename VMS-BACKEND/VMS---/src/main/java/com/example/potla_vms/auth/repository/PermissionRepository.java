package com.example.potla_vms.auth.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.potla_vms.auth.entity.Permission;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    boolean existsByCodeIgnoreCase(String code);

    Optional<Permission> findByCodeIgnoreCase(String code);

    @Query("select p.code from Permission p")
    List<String> findAllCodes();

    @Query("select p.code from Role r join r.permissions p where r.id = :roleId")
    List<String> findCodesByRoleId(@Param("roleId") Long roleId);

    /** pattern must already be lower-case and wrapped with % (e.g. "%user%"). */
    @Query("select p from Permission p where lower(p.code) like :pattern "
            + "or lower(coalesce(p.description, '')) like :pattern or lower(p.module) like :pattern")
    Page<Permission> search(@Param("pattern") String pattern, Pageable pageable);

    @Modifying
    @Query(value = "DELETE FROM role_permissions WHERE permission_id = :permissionId", nativeQuery = true)
    void removeFromAllRoles(@Param("permissionId") Long permissionId);
}
