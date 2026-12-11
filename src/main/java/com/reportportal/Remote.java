package com.reportportal;
import java.net.*;import java.net.http.*;import java.time.Duration;import java.io.*;import java.util.*;import org.springframework.stereotype.Component;
import static com.reportportal.Models.*;
@Component
public class Remote {
 private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
 private static final java.util.concurrent.ScheduledExecutorService DEADLINES=java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"upstream-deadline");t.setDaemon(true);return t;});
 static InputStream boundedTime(InputStream in){var timeout=DEADLINES.schedule(()->{try{in.close();}catch(IOException ignored){}},60,java.util.concurrent.TimeUnit.SECONDS);return new FilterInputStream(in){@Override public void close()throws IOException{timeout.cancel(false);super.close();}};}
 static void checkPath(String path){if(path==null||!path.startsWith("/")||path.startsWith("//")||path.contains("\\")||path.contains("?")||path.contains("#")||path.contains("..")||path.toLowerCase(Locale.ROOT).contains("%2e")||path.toLowerCase(Locale.ROOT).contains("%2f")||path.toLowerCase(Locale.ROOT).contains("%5c"))throw new IllegalArgumentException("Invalid relative path");}
 static URI uri(String url){URI u=URI.create(url);if(!List.of("http","https").contains(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getFragment()!=null)throw new IllegalArgumentException("Invalid source URL");return u;}
 HttpRequest.Builder request(Source s,String url){URI target=uri(url);var b=HttpRequest.newBuilder(target).timeout(Duration.ofSeconds(60));String type=Objects.toString(s.authType(),"NONE");if(!type.equals("NONE")){String secret=System.getenv(s.credentialEnv());if(secret==null)throw new IllegalArgumentException("Missing credential environment variable");switch(type){case "BEARER"->b.header("Authorization","Bearer "+secret);case "BASIC"->b.header("Authorization","Basic "+Base64.getEncoder().encodeToString(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8)));case "API_KEY"->b.header(s.apiKeyHeader(),secret);default->throw new IllegalArgumentException("Unsupported auth type");}}return b;}
 byte[] spec(Source s)throws Exception{return read(request(s,s.specUrl()).GET().build(),5_000_000);}
 byte[] read(HttpRequest req,int limit)throws Exception{var res=client.send(req,HttpResponse.BodyHandlers.ofInputStream());try(var in=boundedTime(res.body())){if(res.statusCode()/100!=2)throw new IllegalArgumentException("Upstream status "+res.statusCode());byte[] bytes=in.readNBytes(limit+1);if(bytes.length>limit)throw new IllegalArgumentException("Response too large");return bytes;}}
 HttpResponse<InputStream> execute(HttpRequest req)throws Exception{return client.send(req,HttpResponse.BodyHandlers.ofInputStream());}
 static String base(Source s){URI u=uri(s.baseUrl());if(u.getRawQuery()!=null)throw new IllegalArgumentException("Base URL must not contain a query");return s.baseUrl().replaceAll("/+$","");}
}
