package com.example.potla_vms.client.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.client.entity.ClientBillingConfig;

public interface ClientBillingConfigRepository extends JpaRepository<ClientBillingConfig, Long> {

    Optional<ClientBillingConfig> findByClient_Id(Long clientId);
}
