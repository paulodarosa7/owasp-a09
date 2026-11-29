package br.edu.owasp.lab;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
 private static final Logger audit=LoggerFactory.getLogger("SECURITY_AUDIT");
 private static final String DEMO_USER="aluno@demo.local";
 private static final String HONEYTOKEN="honeytoken-demo-a09-2026";
 private static final long WINDOW_MS=60_000L;
 private final JdbcTemplate jdbc;
 private final PasswordEncoder passwordEncoder=Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
 private final String passwordHash=passwordEncoder.encode("Demo@2026");
 private final AtomicLong attempts=new AtomicLong(), failures=new AtomicLong(), alertsCreated=new AtomicLong();
 private final Map<String,Deque<Long>> failureWindows=new HashMap<>();
 private final Map<String,Long> lastAlertAt=new HashMap<>();

 public AuthService(JdbcTemplate jdbc){this.jdbc=jdbc;}
 public synchronized ResponseEntity<Map<String,Object>> login(String scenario,String email,String password){
  attempts.incrementAndGet();
  String normalized=email==null?"":email.trim().toLowerCase(Locale.ROOT);
  boolean valid=DEMO_USER.equals(normalized)&&password!=null&&passwordEncoder.matches(password,passwordHash);
  int status=valid?200:401;
  if(!valid){failures.incrementAndGet(); if("protegido".equals(scenario)) recordFailure(normalized);}
  else if("protegido".equals(scenario)) recordEvent("AUTH_SUCCESS","LOW",200);
  return ResponseEntity.status(status).body(Map.of("status",status,"message",valid?"Autenticação demonstrativa bem-sucedida":"Credenciais inválidas"));
 }
 public synchronized ResponseEntity<Map<String,Object>> useHoneytoken(String token){
  attempts.incrementAndGet();
  if(HONEYTOKEN.equals(token)){
   Instant now=Instant.now();
   recordEvent("HONEYTOKEN_ACCESSED","HIGH",403,"honeytoken-tripwire");
   persistAlert("HONEYTOKEN_TRIGGERED","A identidade-isca de demonstração foi acessada.",now,"honeytoken-tripwire",false);
  }
  return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("status",403,"message","Acesso negado"));
 }
 private void recordFailure(String accountKey){
  long now=System.currentTimeMillis();
  recordEvent("AUTH_FAILURE","MEDIUM",401);
  Deque<Long> window=failureWindows.computeIfAbsent(accountKey,k->new ArrayDeque<>());
  while(!window.isEmpty()&&now-window.peekFirst()>WINDOW_MS)window.removeFirst();
  window.addLast(now);
  Long last=lastAlertAt.get(accountKey);
  if(window.size()>=5&&(last==null||now-last>=WINDOW_MS)){
   recordAlert(now); lastAlertAt.put(accountKey,now);
  }
 }
 private void recordEvent(String type,String severity,int status){
  recordEvent(type,severity,status,"demo-account");
 }
 private void recordEvent(String type,String severity,int status,String subject){
  Instant now=Instant.now();
  jdbc.update("INSERT INTO security_events(scenario,event_type,severity,http_status,occurred_at,subject) VALUES(?,?,?,?,?,?)","protegido",type,severity,status,Timestamp.from(now),subject);
  audit.atInfo().addKeyValue("event_type",type).addKeyValue("scenario","protegido").addKeyValue("severity",severity).addKeyValue("http_status",status).addKeyValue("subject",subject).log("security_event");
 }
 private void recordAlert(long now){
  persistAlert("BRUTE_FORCE_SUSPECTED","Cinco ou mais falhas de autenticação em uma janela de 60 segundos.",Instant.ofEpochMilli(now),"demo-account",true);
 }
 private void persistAlert(String type,String message,Instant timestamp,String subject,boolean bruteForce){
  jdbc.update("INSERT INTO security_alerts(alert_type,severity,message,created_at,acknowledged) VALUES(?,?,?,?,FALSE)",type,"HIGH",message,Timestamp.from(timestamp));
  alertsCreated.incrementAndGet();
  var alert=audit.atWarn().addKeyValue("event_type",type).addKeyValue("severity","HIGH").addKeyValue("subject",subject);
  if(bruteForce)alert.addKeyValue("threshold",5).addKeyValue("window_seconds",60);
  alert.log("security_alert");
 }
 public synchronized Map<String,Object> acknowledge(long id){
  int changed=jdbc.update("UPDATE security_alerts SET acknowledged=TRUE,acknowledged_at=? WHERE id=? AND acknowledged=FALSE",Timestamp.from(Instant.now()),id);
  if(changed>0)audit.atInfo().addKeyValue("event_type","ALERT_ACKNOWLEDGED").addKeyValue("alert_id",id).log("security_response");
  return Map.of("acknowledged",changed>0,"id",id);
 }
 public synchronized Map<String,Object> stats(){
  List<Map<String,Object>> events=jdbc.query("SELECT id,event_type,severity,http_status,occurred_at,subject FROM security_events ORDER BY id DESC LIMIT 100",(rs,n)->Map.of("id",rs.getLong("id"),"type",rs.getString("event_type"),"severity",rs.getString("severity"),"status",rs.getInt("http_status"),"time",rs.getTimestamp("occurred_at").toInstant().toString(),"subject",rs.getString("subject")));
  List<Map<String,Object>> alerts=jdbc.query("SELECT id,alert_type,severity,message,created_at,acknowledged FROM security_alerts ORDER BY id DESC LIMIT 50",(rs,n)->Map.of("id",rs.getLong("id"),"type",rs.getString("alert_type"),"severity",rs.getString("severity"),"message",rs.getString("message"),"time",rs.getTimestamp("created_at").toInstant().toString(),"acknowledged",rs.getBoolean("acknowledged")));
  long active=jdbc.queryForObject("SELECT COUNT(*) FROM security_alerts WHERE acknowledged=FALSE",Long.class);
  return Map.of("attempts",attempts.get(),"failures",failures.get(),"events",events,"alerts",alerts,"alertsCreated",alertsCreated.get(),"activeAlerts",active);
 }
 public synchronized void reset(){
  failureWindows.clear();lastAlertAt.clear();attempts.set(0);failures.set(0);alertsCreated.set(0);
  jdbc.update("DELETE FROM security_events");jdbc.update("DELETE FROM security_alerts");
 }
}


