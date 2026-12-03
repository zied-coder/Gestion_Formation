package com.esprit.formations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterForm {

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^([A-Za-z0-9._-]{3,30})?$", message = "{validation.username}")
    private String username;

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^([^@\\s]+@[^@\\s]+\\.[^@\\s]{2,})?$", message = "{validation.email}")
    @Size(max = 120, message = "{validation.max}")
    private String email;

    @NotBlank(message = "{validation.required}")
    @Pattern(regexp = "^((?=.*[a-z])(?=.*[A-Z])(?=.*\\d)\\S{8,64})?$", message = "{validation.password}")
    private String password;

    @NotBlank(message = "{validation.required}")
    private String confirmPassword;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
