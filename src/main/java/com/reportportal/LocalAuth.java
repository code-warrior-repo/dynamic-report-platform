package com.reportportal;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import com.reportportal.auth.PasswordHasher;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.context.request.*;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import java.io.IOException;

@Configuration
@EnableConfigurationProperties(AuthProperties.class)
class LocalAuth {
 static final String USER="portal.user", CSRF="portal.csrf";
 static final SecureRandom RNG=new SecureRandom();
 record Identity(String username,String displayName,List<String> roles,Set<String> permissions) {}
 static Identity identity(HttpServletRequest req){var s=req.getSession(false);return s==null?null:(Identity)s.getAttribute(USER);}
 static String actor(){var a=RequestContextHolder.getRequestAttributes();if(a instanceof ServletRequestAttributes r){var u=identity(r.getRequest());if(u!=null)return u.username();}return "system";}
 static String token(){byte[] b=new byte[32];RNG.nextBytes(b);return HexFormat.of().formatHex(b);}
 static String csrf(HttpSession s){synchronized(s){String t=(String)s.getAttribute(CSRF);if(t==null){t=token();s.setAttribute(CSRF,t);}return t;}}
 static boolean equal(String a,String b){return a!=null&&b!=null&&MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8),b.getBytes(StandardCharsets.UTF_8));}
 static boolean verify(String password,String encoded){if(password==null)return false;char[] chars=password.toCharArray();try{return PasswordHasher.verify(chars,encoded);}finally{Arrays.fill(chars,'\0');}}
 private final AuthProperties props;
 LocalAuth(AuthProperties props,@Value("${portal.production:false}") boolean prod){this.props=props;if(props.users()==null||props.users().isEmpty()||props.roles()==null)throw new IllegalStateException("Auth configuration required");Set<String> names=new HashSet<>();for(var u:props.users()){if(!names.add(u.username())||!props.roles().keySet().containsAll(u.roles())||!u.passwordHash().matches("600000:[0-9a-f]{32}:[0-9a-f]{64}"))throw new IllegalStateException("Invalid auth configuration");if(prod&&(verify("admin-demo",u.passwordHash())||verify("user-demo",u.passwordHash())))throw new IllegalStateException("Production requires external non-demo password hashes");}}
 private final Map<String,Attempt> attempts=new LinkedHashMap<>();
 private record Attempt(long start,int count){}
 synchronized boolean allowed(String ip){long now=System.currentTimeMillis();attempts.entrySet().removeIf(e->now-e.getValue().start()>60000);var a=attempts.get(ip);if(a==null&&attempts.size()>=10000)return false;if(a!=null&&a.count()>=10)return false;attempts.put(ip,new Attempt(a==null?now:a.start(),a==null?1:a.count()+1));return true;}
 Identity authenticate(String username,String password){if(username==null||password==null||username.length()>200||password.length()>1024)return null;var match=props.users().stream().filter(u->u.username().equals(username)).findFirst();var u=match.orElse(props.users().get(0));boolean ok=verify(password,u.passwordHash());if(!ok||match.isEmpty())return null;Set<String> permissions=new HashSet<>();u.roles().forEach(r->permissions.addAll(props.roles().get(r)));return new Identity(u.username(),u.displayName(),List.copyOf(u.roles()),Set.copyOf(permissions));}
 @Bean FilterRegistrationBean<OncePerRequestFilter> portalAuthFilter(@Value("${portal.mock-enabled:false}") boolean mock){var bean=new FilterRegistrationBean<OncePerRequestFilter>();bean.setOrder(-100);bean.setFilter(new OncePerRequestFilter(){
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
 String raw=req.getRequestURI().substring(req.getContextPath().length());String path=req.getServletPath();if(req.getPathInfo()!=null)path+=req.getPathInfo();if(raw.contains("%")||raw.contains(";")||raw.contains("//")||raw.contains("\\")||raw.contains("/../")||raw.contains("/./")||raw.endsWith("/..")||raw.endsWith("/.")||(!path.isEmpty()&&!raw.equals(path))){reject(res,400,"Invalid path");return;}path=raw;String method=req.getMethod();boolean safe=method.equals("GET")||method.equals("HEAD");
 res.setHeader("X-Content-Type-Options","nosniff");res.setHeader("Referrer-Policy","same-origin");res.setHeader("X-Frame-Options","DENY");res.setHeader("Content-Security-Policy","default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'");
 if(path.startsWith("/api/")||path.equals("/api")){res.setHeader("Cache-Control","no-store");boolean publicApi=path.equals("/api/auth/csrf")&&safe||path.equals("/api/auth/login")&&method.equals("POST");var user=identity(req);if(!publicApi&&user==null){reject(res,401,"Sign in required");return;}if(!safe){var session=req.getSession(false);String supplied=req.getHeader("X-CSRF-TOKEN");if(supplied==null&&path.equals("/api/download"))supplied=req.getParameter("_csrf");if(session==null||!equal((String)session.getAttribute(CSRF),supplied)){reject(res,403,"Invalid CSRF token");return;}}
 if(!publicApi){String permission=path.startsWith("/api/admin/")?"REPORT_MANAGE":path.equals("/api/download")||path.equals("/api/execute")?"REPORT_EXECUTE":path.equals("/api/reports")||path.equals("/api/options")?"REPORT_VIEW":null;if(permission!=null&&!user.permissions().contains(permission)){reject(res,403,"Access denied");return;}if(permission==null&&!Set.of("/api/session","/api/auth/me","/api/auth/logout").contains(path)){reject(res,403,"Access denied");return;}}
 }else if(path.startsWith("/mock/")||path.startsWith("/openapi/")){if(!mock){reject(res,404,"Not found");return;}}
 else if(!safe){reject(res,405,"Method not allowed");return;}
 else if(!Set.of("/","/index.html","/admin","/admin/","/admin/index.html","/404.html","/error","/favicon.ico","/index.txt","/admin/index.txt").contains(path)&&!path.startsWith("/_next/")){reject(res,404,"Not found");return;}
 chain.doFilter(req,res);
 }
 });return bean;}
 static void reject(HttpServletResponse res,int code,String message)throws IOException{res.setStatus(code);res.setContentType("application/json");res.getWriter().write("{\"error\":\""+message+"\"}");}
}
@RestController
class LocalAuthController {
 private final LocalAuth auth;private final String zone;
 LocalAuthController(LocalAuth auth,@Value("${portal.business-zone:America/New_York}") String zone){this.auth=auth;this.zone=zone;}
 record Credentials(String username,String password){}
 @GetMapping("/api/auth/csrf") Map<String,String> csrf(HttpServletRequest req){return Map.of("csrf",LocalAuth.csrf(req.getSession()),"header","X-CSRF-TOKEN");}
 @PostMapping("/api/auth/login") ResponseEntity<?> login(@RequestBody Credentials credentials,HttpServletRequest req){if(!auth.allowed(req.getRemoteAddr()))return ResponseEntity.status(429).body(Map.of("error","Too many attempts; try again later"));var user=auth.authenticate(credentials.username(),credentials.password());if(user==null)return ResponseEntity.status(401).body(Map.of("error","Invalid username or password"));req.changeSessionId();var s=req.getSession(true);s.removeAttribute(LocalAuth.CSRF);s.setAttribute(LocalAuth.USER,user);return ResponseEntity.ok(session(req));}
 @GetMapping({"/api/session","/api/auth/me"}) Map<String,Object> session(HttpServletRequest req){var u=LocalAuth.identity(req);return Map.of("username",u.username(),"displayName",u.displayName(),"roles",u.roles(),"permissions",u.permissions(),"admin",u.permissions().contains("REPORT_MANAGE"),"csrf",LocalAuth.csrf(req.getSession()),"header","X-CSRF-TOKEN","businessZone",zone);}
 @PostMapping("/api/auth/logout") void logout(HttpServletRequest req){req.getSession(false).invalidate();}
}
