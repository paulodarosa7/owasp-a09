package br.edu.owasp.lab;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
@SpringBootApplication(exclude=UserDetailsServiceAutoConfiguration.class)
public class AuthLabApplication {
 public static void main(String[] args) { SpringApplication.run(AuthLabApplication.class,args); }
}
