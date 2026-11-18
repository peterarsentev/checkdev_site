package ru.checkdev.site.dto;

import lombok.Data;
import lombok.ToString;

@Data
public class CredentialDTO {
    private String email;
    @ToString.Exclude
    private String password;
}
