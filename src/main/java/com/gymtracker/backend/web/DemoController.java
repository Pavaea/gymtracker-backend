package com.gymtracker.backend.web;

import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.service.DemoAccountService;
import com.gymtracker.backend.service.JwtService;
import com.gymtracker.backend.web.dto.DemoResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoController {

    private final DemoAccountService demoAccountService;
    private final JwtService jwtService;

    public DemoController(DemoAccountService demoAccountService, JwtService jwtService) {
        this.demoAccountService = demoAccountService;
        this.jwtService = jwtService;
    }

    @PostMapping("/demo")
    @ResponseStatus(HttpStatus.CREATED)
    public DemoResponse createDemo(HttpServletRequest request) {
        AppUser user = demoAccountService.createDemoUser(request.getRemoteAddr());
        String token = jwtService.generateToken(new UsernamePasswordAuthenticationToken(
                user.getUsername(), null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))));
        return new DemoResponse(token, user.getUsername());
    }
}
