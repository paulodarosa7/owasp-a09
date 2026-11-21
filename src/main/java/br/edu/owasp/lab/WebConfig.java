package br.edu.owasp.lab;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.*;

@Configuration
class WebConfig {
 @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception { return http.csrf(c->c.disable()).authorizeHttpRequests(a->a.anyRequest().permitAll()).build(); }
}
@RestController
class ApiController {
 private final AuthService auth;
 ApiController(AuthService auth){this.auth=auth;}
 record LoginRequest(String email,String password){}
 @PostMapping("/api/login/{scenario}") ResponseEntity<Map<String,Object>> login(@PathVariable String scenario,@RequestBody LoginRequest r) {
  if(!scenario.equals("vulneravel")&&!scenario.equals("protegido")) return ResponseEntity.badRequest().body(Map.of("message","Cenário inválido"));
  return auth.login(scenario,r.email(),r.password());
 }
 @GetMapping("/api/stats") Map<String,Object> stats(){return auth.stats();}
 @PostMapping("/api/reset") Map<String,String> reset(){auth.reset();return Map.of("message","Demonstração reiniciada");}
}
@org.springframework.stereotype.Controller
class PageController { @org.springframework.web.bind.annotation.GetMapping("/") String index(){return "index";} }
