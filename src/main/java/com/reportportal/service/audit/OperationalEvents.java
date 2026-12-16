package com.reportportal.service.audit;
import com.reportportal.auth.LocalAuth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportportal.repository.OperationalEventRepository;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.UUID;

/** Operational records do not mutate report configuration or its cache version. */
@Service
public class OperationalEvents {
 private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(OperationalEvents.class);
 private final OperationalEventRepository repository;
 private final ObjectMapper json;
 public OperationalEvents(ObjectMapper json, OperationalEventRepository repository) {
  this.json = json;
  this.repository = repository;
 }
 public static String actor(){return LocalAuth.actor();}
 /** No sensitive parameters, credentials, response contents, or raw exception messages. */
 public synchronized void record(boolean execution,String eventId,String target,String actor,String action,String status,String format,long started,long bytes){
  var event=json.createObjectNode().put("id",eventId).put("timestamp",Instant.now().toString()).put("target",target).put("actor",actor).put("action",action).put("status",status).put("durationMs",Math.max(0,(System.nanoTime()-started)/1_000_000L)).put("bytes",bytes);
  if(format!=null)event.put("format",format);
  try{
   repository.append(execution,event);
  }catch(Exception e){LOG.error("Operational event persistence failed: id={} action={} error={}",eventId,action,e.getClass().getSimpleName());}
 }
 public static String id(){return UUID.randomUUID().toString();}
}
