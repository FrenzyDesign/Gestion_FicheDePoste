package com.bhs.Gestion_FicheDePoste.security;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.bhs.Gestion_FicheDePoste.repository.UtilisateurRepository;
import com.bhs.Gestion_FicheDePoste.service.UtilisateurService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthentificationFilter extends OncePerRequestFilter {
    
    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private UtilisateurService utilisateurService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
            String header = request.getHeader("Authorization"); //Récupère le header Authorization
            if (header != null && header.startsWith("Bearer ")) { //Vérifie que c'est un JWT
                String token = header.substring(7); //Supprime "Bearer "
                if (jwtTokenUtil.isTokenValid(token)) {//Vérifie que le token est valide
                    String email = jwtTokenUtil.getEmailFromToken(token); //Récupère email
                    UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                    Utilisateur user = utilisateurRepository.findByEmail(email).orElse(null);
                    if (user == null || !user.isActif()) {
                        chain.doFilter(request, response); //Compte inconnu ou désactivé : requête non authentifiée (401)
                        return;
                    }
                    List<String> permissions = utilisateurService.getUserPermissions(user);
                    List<GrantedAuthority> authorities = permissions.stream()
                                            .map(SimpleGrantedAuthority::new)
                                            .collect(Collectors.toList());

                    //Crée un objet d'authentification Spring
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, authorities);
                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authToken); //Stocke auth dans le contexte
                } else {
                    System.out.println("Token invalide");
                }
            } else {
                System.out.println("Aucun header Authorization ou pas de Bearer");
            }
            chain.doFilter(request, response); //Continue la chaîne de filtres
        }
}
