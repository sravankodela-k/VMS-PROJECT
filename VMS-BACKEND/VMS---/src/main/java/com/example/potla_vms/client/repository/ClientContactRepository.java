package com.example.potla_vms.client.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.client.entity.ClientContact;

public interface ClientContactRepository extends JpaRepository<ClientContact, Long> {

    List<ClientContact> findByClient_IdOrderByPrimaryContactDescNameAsc(Long clientId);

    Optional<ClientContact> findByIdAndClient_Id(Long id, Long clientId);

    Optional<ClientContact> findFirstByClient_IdAndPrimaryContactTrue(Long clientId);

    List<ClientContact> findByClient_IdInAndPrimaryContactTrue(Collection<Long> clientIds);
}
