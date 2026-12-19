package ru.university.procurement.dto;

import java.io.Serializable;
import java.util.Set;

public record UserDto(
                Long id,
                @com.fasterxml.jackson.annotation.JsonAlias("userName") String username,
                @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY) String password,
                Set<String> role,
                Set<String> permissions) implements Serializable {
}