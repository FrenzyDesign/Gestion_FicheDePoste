package com.bhs.Gestion_FicheDePoste.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Component
public class JwtTokenUtil {

    //Clé secrète sécurisée utilisée pour signer et vérifier les JWT
    @Value("${jwt.secret}")
    private String jwtSecret;

    //Durée de validité du token (ex : 24h)
    @Value("${jwt.expiration}")
    private long jwtExpiration;

    //Injection des valeurs depuis application.properties
    private Key getSigningKey(){
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    
    // GÉNÉRATION DU TOKEN
    public String generateToken(String email) {

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpiration);

        return Jwts.builder()
                // Identifiant principal du token (email utilisateur)
                .setSubject(email)

                // Date de création du token
                .setIssuedAt(now)

                // Date d’expiration du token
                .setExpiration(expiryDate)

                // Signature du token avec clé sécurisée + algorithme HS512
                .signWith(getSigningKey())

                // Construction finale du JWT
                .compact();
    }

    // EXTRACTION DE L’EMAIL
    public String getEmailFromToken(String token) {
        Claims claims = Jwts.parserBuilder()
            .setSigningKey(getSigningKey())
            .build()
            .parseClaimsJws(token)
            .getBody();
            
            return claims.getSubject();
        }
        
        
        // VALIDATION DU TOKEN
        public boolean isTokenValid(String token) {
            try {
                
                Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
