package br.edu.owasp.lab;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

@Configuration
class WebConfig {
 @Bean SecurityFilterChain filterChain(HttpSecurity http)throws Exception{return http.csrf(csrf->csrf.disable()).authorizeHttpRequests(auth->auth.anyRequest().permitAll()).build();}
}
@RestController
class ApiController{
 private final AuthService auth;
 ApiController(AuthService auth){this.auth=auth;}
 record LoginRequest(String email,String password){}
 record HoneytokenRequest(String token){}
 @PostMapping("/api/login/{scenario}") ResponseEntity<Map<String,Object>> login(@PathVariable String scenario,@RequestBody LoginRequest request){
  if(!scenario.equals("vulneravel")&&!scenario.equals("protegido"))return ResponseEntity.badRequest().body(Map.of("message","Cenário inválido"));
  return auth.login(scenario,request.email(),request.password());
 }
 @PostMapping("/api/honeytoken/use") ResponseEntity<Map<String,Object>> useHoneytoken(@RequestBody HoneytokenRequest request){return auth.useHoneytoken(request.token());}
 @GetMapping("/api/dashboard") Map<String,Object> dashboard(){return auth.stats();}
 @PostMapping("/api/alerts/{id}/acknowledge") Map<String,Object> acknowledge(@PathVariable long id){return auth.acknowledge(id);}
 @PostMapping("/api/reset") Map<String,String> reset(){auth.reset();return Map.of("message","Laboratório reiniciado");}
}
@Controller
class PageController{@GetMapping("/")String index(){return "index";}}
