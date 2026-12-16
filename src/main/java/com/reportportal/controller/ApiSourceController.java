package com.reportportal.controller;
import com.reportportal.service.audit.OperationalEvents;
import com.reportportal.service.report.Registry;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import static com.reportportal.domain.PublicationModels.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;import java.io.*;import static com.reportportal.domain.Models.*;
@Controller
public class ApiSourceController {
 private final Registry registry;
 private final OperationalEvents events;
 public ApiSourceController(Registry registry,OperationalEvents events){this.registry=registry;this.events=events;}
 @GetMapping("/api/admin/sources") @ResponseBody List<Source> sources(){return registry.sources();}
 @PostMapping("/api/admin/refresh") @ResponseBody List<Change> refresh(@RequestParam("id") String id)throws Exception{return syncEvent(id,"REFRESH",()->registry.refresh(id));}
 @PutMapping("/api/admin/sources") @ResponseBody void sourceSave(@RequestBody Source source)throws Exception{registry.saveSource(source);}
 @DeleteMapping("/api/admin/sources") @ResponseBody void sourceDelete(@RequestParam("id") String id)throws Exception{registry.deleteSource(id);}
 @PostMapping("/api/admin/test-source") @ResponseBody void testSource(@RequestParam("id") String id)throws Exception{registry.testSource(id);}
 @PostMapping("/api/admin/import") @ResponseBody List<Change> importSpec(@RequestParam("id") String id,@RequestBody JsonNode spec)throws Exception{return syncEvent(id,"IMPORT",()->registry.importSpec(id,spec));}
 @FunctionalInterface private interface SyncWork { List<Change> run() throws Exception; }
 private List<Change> syncEvent(String id,String action,SyncWork work)throws Exception{long started=System.nanoTime();String eventId=OperationalEvents.id();String actor=OperationalEvents.actor();String status="FAILED";try{var result=work.run();status="SUCCESS";return result;}finally{if(events!=null)events.record(false,eventId,id,actor,action,status,null,started,0);}}

}
