package com.suresh.payment_aggregator.security;

import java.security.Key;
import io.jsonwebtoken.security.Keys;

import java.util.Date;

import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class AuthTokenService {
    private final String SECRET = "strong-secret-key-for-jwt-002453";
    private final Key key = Keys.hmacShaKeyFor(SECRET.getBytes());

    private void addAccessTokenCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("ACCESS_TOKEN", token);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(7 * 24 * 60 * 60);
        response.addCookie(cookie);
    }
    public void destroyAccessTokenCookie(HttpServletResponse response){
        Cookie cookie=new Cookie("ACCESS_TOKEN", null);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setHttpOnly(true);
        response.addCookie(cookie);
    }

    public void generateAccessToken(HttpServletResponse response,Long userId, String role, String subRole) {
        JwtBuilder builder = Jwts.builder();
        builder.claim("userId", userId);
        builder.claim("role", role);
        builder.setIssuedAt(new Date());
        builder.setExpiration(new Date(System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000L));

        if (subRole != null)
            builder.claim("subRole", subRole);
        String token=builder.signWith(key, SignatureAlgorithm.HS256).compact();
        addAccessTokenCookie(response, token);
    }

    public Claims getClaims(String token) {
        return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
    }

}
