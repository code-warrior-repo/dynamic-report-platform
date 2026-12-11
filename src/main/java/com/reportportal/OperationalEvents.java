package com.reportportal;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportportal.oracle.OracleDocuments;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import java.nio.file.*;
import java.time.Instant;
import java.util.UUID;

/** Operational records do not mutate report configuration or its cache version. */
@Service
public class OperationalEvents {
 private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(OperationalEvents.class);
 private final OracleDocuments database;
 private final Path dir;
 private final ObjectMapper json;
 public OperationalEvents(ObjectMapper json,ObjectProvider<OracleDocuments> provider,Environment env,@Value("${portal.data-dir:./data}") String directory){
  this.json=json;this.database=provider.getIfAvailable();boolean oracle=env.acceptsProfiles(Profiles.of("oracle"));
  if(oracle&&database==null)throw new IllegalStateException("Oracle persistence unavailable");
  this.dir=oracle?null:Path.of(directory);
 }
 static String actor(){var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();return auth==null?"system":auth.getName();}
 /** No sensitive parameters, credentials, response contents, or raw exception messages. */
 public synchronized void record(boolean execution,String eventId,String target,String actor,String action,String status,String format,long started,long bytes){
  var event=json.createObjectNode().put("id",eventId).put("timestamp",Instant.now().toString()).put("target",target).put("actor",actor).put("action",action).put("status",status).put("durationMs",Math.max(0,(System.nanoTime()-started)/1_000_000L)).put("bytes",bytes);
  if(format!=null)event.put("format",format);
  try{
   if(database!=null){database.operationalEvent(execution,event);return;}
   Files.createDirectories(dir);Files.writeString(dir.resolve(execution?"execution-log.jsonl":"sync-log.jsonl"),event.toString()+System.lineSeparator(),StandardOpenOption.CREATE,StandardOpenOption.APPEND);
  }catch(Exception e){LOG.error("Operational event persistence failed: id={} action={} error={}",eventId,action,e.getClass().getSimpleName());}
 }
 public static String id(){return UUID.randomUUID().toString();}
}
