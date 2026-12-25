package com.bhs.Gestion_FicheDePoste.dto;

import java.util.List;

public class AuthResponse {
    private Integer id;
    private String username;
    private String email;
    private List<String> roles;
    private String token;
    
    public AuthResponse(Integer id,String username,String email,List<String> roles,String token){
        this.id = id;
        this.username = username;
        this.email = email;
        this.roles = roles;
        this.token =token;
    }
    public Integer getId() {
        return id;
    }
    public String getUsername() {
        return username;
    }
    public String getEmail() {
        return email;
    }
    public List<String> getRoles() {
        return roles;
    }
    public String getToken() {
        return token;
    }
    
    
}
