package br.edu.owasp.lab;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthServiceTest {
 @Autowired MockMvc mvc;
 @Autowired AuthService auth;
 private static final String BODY="{\"email\":\"aluno@demo.local\",\"password\":\"wrong\"}";
 @BeforeEach void reset(){auth.reset();}

 @Test void bothSystemsReturn401ForInvalidLogins()throws Exception{
  mvc.perform(post("/api/login/vulneravel").contentType("application/json").content(BODY)).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/login/protegido").contentType("application/json").content(BODY)).andExpect(status().isUnauthorized());
 }
 @Test void vulnerableLoginDoesNotCreateAuditEvents()throws Exception{
  for(int i=0;i<6;i++)mvc.perform(post("/api/login/vulneravel").contentType("application/json").content(BODY)).andExpect(status().isUnauthorized());
  assertEquals(0,((java.util.List<?>)auth.stats().get("events")).size());
  assertEquals(0,((java.util.List<?>)auth.stats().get("alerts")).size());
 }
 @Test void sixProtectedFailuresCreateSixEventsAndOnlyOneHighAlert()throws Exception{
  for(int i=0;i<6;i++)mvc.perform(post("/api/login/protegido").contentType("application/json").content(BODY)).andExpect(status().isUnauthorized());
  var stats=auth.stats();
  var events=(java.util.List<?>)stats.get("events");
  assertEquals(6,events.size());
  for(Object item:events){var event=(java.util.Map<?,?>)item;assertEquals("AUTH_FAILURE",event.get("type"));assertEquals(401,event.get("status"));}
  var alerts=(java.util.List<?>)stats.get("alerts");
  assertEquals(1,alerts.size());
  assertEquals("BRUTE_FORCE_SUSPECTED",((java.util.Map<?,?>)alerts.get(0)).get("type"));
  assertEquals("HIGH",((java.util.Map<?,?>)alerts.get(0)).get("severity"));
 }
 @Test void alertCanBeAcknowledged()throws Exception{
  for(int i=0;i<5;i++)mvc.perform(post("/api/login/protegido").contentType("application/json").content(BODY));
  long id=((Number)((java.util.Map<?,?>)((java.util.List<?>)auth.stats().get("alerts")).get(0)).get("id")).longValue();
  mvc.perform(post("/api/alerts/"+id+"/acknowledge")).andExpect(status().isOk()).andExpect(jsonPath("$.acknowledged").value(true));
  assertEquals(0L,((Number)auth.stats().get("activeAlerts")).longValue());
 }
 @Test void resetClearsEventsAlertsAndIndicators()throws Exception{
  mvc.perform(post("/api/login/protegido").contentType("application/json").content(BODY));
  mvc.perform(post("/api/reset")).andExpect(status().isOk());
  var stats=auth.stats();
  assertEquals(0L,((Number)stats.get("attempts")).longValue());
  assertEquals(0,((java.util.List<?>)stats.get("events")).size());
  assertEquals(0,((java.util.List<?>)stats.get("alerts")).size());
 }
}
