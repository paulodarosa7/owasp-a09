package br.edu.owasp.lab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.NONE)
class AuthServiceTest {
 @Autowired AuthService auth;
 @Test void vulneravelAceitaQuatroTentativasEAutenticaNaQuarta(){
  auth.reset(); String[] senhas={"123456","senha123","admin123","Demo@2026"}; ResponseEntity<Map<String,Object>> resposta=null;
  for(String senha:senhas) resposta=auth.login("vulneravel","aluno@demo.local",senha);
  assertEquals(200,resposta.getStatusCode().value()); assertEquals(4,auth.stats().get("attempts"));
 }
 @Test void protegidoBloqueiaQuartaTentativaMesmoComSenhaCorreta(){
  auth.reset(); String[] senhas={"123456","senha123","admin123","Demo@2026"}; ResponseEntity<Map<String,Object>> resposta=null;
  for(String senha:senhas) resposta=auth.login("protegido","aluno@demo.local",senha);
  assertEquals(429,resposta.getStatusCode().value()); assertTrue(resposta.getHeaders().containsKey("Retry-After")); assertEquals(4,auth.stats().get("attempts"));
 }
}
