package br.edu.owasp.lab;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.*;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private static final String DEMO_EMAIL = "aluno@demo.local";
    private final PasswordEncoder bcrypt = new BCryptPasswordEncoder();
    private final PasswordEncoder argon2 = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private final String bcryptHash = bcrypt.encode("Demo@2026");
    private final String argonHash = argon2.encode("Demo@2026");
    private final JdbcTemplate jdbc;
    private final Map<String,Integer> failures = new ConcurrentHashMap<>();
    private final Map<String,Long> blockedUntil = new ConcurrentHashMap<>();
    private final AtomicLong attempts = new AtomicLong(), rejected = new AtomicLong(), blocked = new AtomicLong(), successes = new AtomicLong();

    public AuthService(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public synchronized ResponseEntity<Map<String,Object>> login(String scenario, String email, String password) {
        String user = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        attempts.incrementAndGet();
        if (scenario.equals("protegido")) {
            long now=System.currentTimeMillis(), until=blockedUntil.getOrDefault(user,0L);
            if (until>now) { blocked.incrementAndGet(); event(scenario,"BLOCKED",429); return response(429,"Bloqueado temporariamente",Map.of("Retry-After",String.valueOf(Math.max(1,(until-now+999)/1000)))); }
            if (until>0) { blockedUntil.remove(user); failures.remove(user); }
        }
        boolean valid = DEMO_EMAIL.equals(user) && password != null && (scenario.equals("vulneravel") ? bcrypt.matches(password,bcryptHash) : argon2.matches(password,argonHash));
        if (valid) { successes.incrementAndGet(); failures.remove(user); event(scenario,"SUCCESS",200); return response(200,"Autenticação bem-sucedida",Map.of()); }
        rejected.incrementAndGet(); event(scenario,"FAILURE",401);
        if (scenario.equals("protegido")) {
            int n=failures.merge(user,1,Integer::sum);
            if(n>=3) { blockedUntil.put(user,System.currentTimeMillis()+30_000); event(scenario,"LOCKOUT",423); }
        }
        return response(401,"Credenciais inválidas",Map.of());
    }
    private ResponseEntity<Map<String,Object>> response(int status,String message,Map<String,String> headers) {
        Map<String,Object> body=new LinkedHashMap<>(); body.put("status",status); body.put("message",message);
        HttpHeaders h=new HttpHeaders(); headers.forEach(h::set); h.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(body,h,HttpStatusCode.valueOf(status));
    }
    private void event(String scenario,String type,int status) { jdbc.update("INSERT INTO security_events(scenario,event_type,http_status,occurred_at) VALUES(?,?,?,?)",scenario,type,status,java.sql.Timestamp.from(Instant.now())); }
    public synchronized void reset() { failures.clear(); blockedUntil.clear(); attempts.set(0); rejected.set(0); blocked.set(0); successes.set(0); jdbc.update("DELETE FROM security_events"); }
    public Map<String,Object> stats() {
        List<Map<String,Object>> events=jdbc.query("SELECT scenario,event_type,http_status,occurred_at FROM security_events ORDER BY id DESC LIMIT 60",(rs,n)->Map.of("scenario",rs.getString(1),"type",rs.getString(2),"status",rs.getInt(3),"time",rs.getTimestamp(4).toInstant().toString()));
        return Map.of("attempts",attempts.get(),"rejected",rejected.get(),"blocked",blocked.get(),"successes",successes.get(),"events",events);
    }
}
