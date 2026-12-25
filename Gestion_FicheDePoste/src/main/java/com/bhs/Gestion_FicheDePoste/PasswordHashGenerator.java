package com.bhs.Gestion_FicheDePoste;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashGenerator {
    public static void main(String[] args){
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String rawPassword = "Myheart50";
        String hash = encoder.encode(rawPassword);
        System.out.println("\nHash BCrypt généré : " + hash);
    }
}
