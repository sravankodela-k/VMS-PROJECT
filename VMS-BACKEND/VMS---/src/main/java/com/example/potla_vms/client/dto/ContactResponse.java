package com.example.potla_vms.client.dto;

public record ContactResponse(Long id, String contactType, String name, String designation, String email,
                              String phone, boolean primaryContact) {
}
