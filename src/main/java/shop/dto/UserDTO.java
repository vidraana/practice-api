package shop.dto;

import shop.model.UserRole;

import java.util.UUID;

public record UserDTO(
        UUID id,
        String firstName,
        String lastName,
        String username,
        String emailAddress,
        UserRole role
) {
}