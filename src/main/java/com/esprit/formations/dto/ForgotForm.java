package com.esprit.formations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ForgotForm {

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^([^@\\s]+@[^@\\s]+\\.[^@\\s]{2,})?$", message = "{validation.email}")
    private String email;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
