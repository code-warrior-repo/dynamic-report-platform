package com.reportportal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import static com.reportportal.PublicationModels.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;import java.io.*;import static com.reportportal.Models.*;
@Controller
class PortalController {
 @org.springframework.beans.factory.annotation.Autowired private OperationalEvents events;
 private final Registry registry;private final ExecutionService execution;private final ParameterTypes parameterTypes;private final com.fasterxml.jackson.databind.ObjectMapper json;
 PortalController(Registry registry,ExecutionService execution,ParameterTypes parameterTypes,com.fasterxml.jackson.databind.ObjectMapper json){this.registry=registry;this.execution=execution;this.parameterTypes=parameterTypes;this.json=json;}
 @org.springframework.beans.factory.annotation.Value("${portal.business-zone:America/New_York}") private String businessZone="America/New_York";
 @ModelAttribute("businessZone") String businessZone(){return java.time.ZoneId.of(businessZone).getId();}
 @GetMapping("/") String home(){return "forward:/index.html";}
 @GetMapping({"/admin","/admin/"}) String admin(){return "forward:/admin/index.html";}
 @GetMapping("/api/session") @ResponseBody Map<String,Object> session(org.springframework.security.web.csrf.CsrfToken csrf,org.springframework.security.core.Authentication auth){return Map.of("csrf",csrf.getToken(),"header",csrf.getHeaderName(),"username",auth.getName(),"admin",auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN")),"businessZone",businessZone());}
 @GetMapping("/api/reports") @ResponseBody List<EffectiveReport> reports(){return registry.list(false);}
 @GetMapping("/api/admin/reports") @ResponseBody List<EffectiveReport> all(){return registry.list(true);}
 @GetMapping("/api/admin/sources") @ResponseBody List<Source> sources(){return registry.sources();}
 @PostMapping("/api/admin/refresh") @ResponseBody List<Change> refresh(@RequestParam("id") String id)throws Exception{return syncEvent(id,"REFRESH",()->registry.refresh(id));}
 @GetMapping("/api/admin/config") @ResponseBody Config config(@RequestParam("id") String id){return registry.config(id);}
 @PutMapping("/api/admin/config") @ResponseBody void save(@RequestParam("id") String id,@RequestBody Config c)throws Exception{registry.save(id,c);}
 @PutMapping("/api/admin/sources") @ResponseBody void sourceSave(@RequestBody Source source)throws Exception{registry.saveSource(source);}
 @DeleteMapping("/api/admin/sources") @ResponseBody void sourceDelete(@RequestParam("id") String id)throws Exception{registry.deleteSource(id);}
 @PostMapping("/api/admin/test-source") @ResponseBody void testSource(@RequestParam("id") String id)throws Exception{registry.testSource(id);}
 @PostMapping("/api/admin/import") @ResponseBody List<Change> importSpec(@RequestParam("id") String id,@RequestBody JsonNode spec)throws Exception{return syncEvent(id,"IMPORT",()->registry.importSpec(id,spec));}
 @FunctionalInterface private interface SyncWork { List<Change> run() throws Exception; }
 private List<Change> syncEvent(String id,String action,SyncWork work)throws Exception{long started=System.nanoTime();String eventId=OperationalEvents.id();String actor=OperationalEvents.actor();String status="FAILED";try{var result=work.run();status="SUCCESS";return result;}finally{if(events!=null)events.record(false,eventId,id,actor,action,status,null,started,0);}}
 @GetMapping("/api/admin/groups") @ResponseBody Collection<CatalogGroup> groups(){return registry.groups();}
 @PutMapping("/api/admin/groups") @ResponseBody void groupSave(@RequestBody CatalogGroup group)throws Exception{registry.saveGroup(group);}
 @DeleteMapping("/api/admin/groups") @ResponseBody void groupDelete(@RequestParam("id") String id)throws Exception{registry.deleteGroup(id);}
 @GetMapping("/api/admin/status") @ResponseBody Status status(@RequestParam("id") String id){return registry.status(id);}
 @PostMapping("/api/admin/publish") @ResponseBody void publish(@RequestParam("id") String id)throws Exception{registry.publish(id);}
 @PostMapping("/api/admin/disable") @ResponseBody void disable(@RequestParam("id") String id)throws Exception{registry.disable(id);}
 @GetMapping("/api/admin/history") @ResponseBody List<Revision> history(@RequestParam("id") String id){return registry.history(id);}
 @PostMapping("/api/admin/rollback") @ResponseBody void rollback(@RequestParam("id") String id,@RequestParam("version") long version)throws Exception{registry.rollback(id,version);}
 @GetMapping("/api/admin/audit") @ResponseBody List<Audit> audit(){return registry.audit();}
 @GetMapping("/api/admin/types") @ResponseBody Set<String> types(){return parameterTypes.names();}
 @GetMapping("/api/admin/type-definitions") @ResponseBody Collection<ParameterTypes.Definition> typeDefinitions(){return parameterTypes.definitions();}
 @PutMapping("/api/admin/type-definitions") @ResponseBody void typeSave(@RequestBody ParameterTypes.Definition d)throws Exception{registry.saveType(d);}
 @DeleteMapping("/api/admin/type-definitions") @ResponseBody void typeDelete(@RequestParam("id") String id)throws Exception{registry.deleteType(id);}
 record PreviewLookup(Lookup lookup,Map<String,JsonNode> values){}
 @PostMapping("/api/admin/preview-options") @ResponseBody List<Option> previewOptions(@RequestParam("id") String id,@RequestParam("field") String field,@RequestBody PreviewLookup input)throws Exception{return execution.options(registry.previewSnapshot(id,field,input.lookup()),field,input.values());}
 @PostMapping("/api/options") @ResponseBody List<Option> dependentOptions(@RequestParam("id") String id,@RequestParam("field") String field,@RequestBody Map<String,JsonNode> values)throws Exception{return execution.options(id,field,values);}
 @GetMapping("/api/options") @ResponseBody List<Option> options(@RequestParam("id") String id,@RequestParam("field") String field)throws Exception{return execution.options(id,field);}
 @PostMapping(value="/api/download",consumes=MediaType.APPLICATION_FORM_URLENCODED_VALUE) ResponseEntity<StreamingResponseBody> download(@RequestParam("id") String id,@RequestParam("payload") String payload)throws Exception{return execute(id,json.readValue(payload,Execution.class));}
 @PostMapping("/api/execute") ResponseEntity<StreamingResponseBody> execute(@RequestParam("id") String id,@RequestBody Execution input)throws Exception{
  long started=System.nanoTime();String eventId=OperationalEvents.id();String actor=OperationalEvents.actor();String format=input==null?null:input.outputFormat();
  // Only record the requested media type if it is a short MIME-like string, never arbitrary input.
  String logFormat=format!=null&&format.length()<=150&&format.matches("[A-Za-z0-9.+_-]+/[A-Za-z0-9.+_-]+")?format:null;
  try{
   var r=execution.execute(id,input);String actual=r.headers().firstValue("Content-Type").orElse("application/octet-stream");
   try{
    if(r.statusCode()/100!=2||!MediaType.parseMediaType(format).isCompatibleWith(MediaType.parseMediaType(actual)))throw new IllegalArgumentException("Unexpected upstream status or content type");
    if(r.headers().firstValueAsLong("Content-Length").orElse(0)>268435456L)throw new IllegalArgumentException("Download size exceeds limit");
    String ext=switch(format){case "text/plain"->"txt";case "text/csv"->"csv";case "application/pdf"->"pdf";case "application/json"->"json";case "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"->"xlsx";case "application/xml","text/xml"->"xml";case "application/zip"->"zip";default->"bin";};
    StreamingResponseBody stream=out->{long total=0;String status="FAILED";try(var in=Remote.boundedTime(r.body())){byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1){if(total+n>268435456L)throw new IOException("Download size exceeds limit");out.write(buffer,0,n);total+=n;}out.flush();status="SUCCESS";}finally{if(events!=null)events.record(true,eventId,id,actor,"DOWNLOAD",status,logFormat,started,total);}};
    return ResponseEntity.ok().contentType(MediaType.parseMediaType(actual)).header("Content-Disposition","attachment; filename=\"report."+ext+"\"").header("X-Content-Type-Options","nosniff").header("Cache-Control","no-store").body(stream);
   }catch(Exception e){r.body().close();throw e;}
  }catch(Exception e){if(events!=null)events.record(true,eventId,id,actor,"DOWNLOAD","FAILED",logFormat,started,0);throw e;}
 }
 @ExceptionHandler(IllegalArgumentException.class) @ResponseBody ResponseEntity<Map<String,String>> bad(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("error",Objects.toString(e.getMessage(),"Invalid request")));}
 @ExceptionHandler(Exception.class) @ResponseBody ResponseEntity<Map<String,String>> failed(Exception e){org.slf4j.LoggerFactory.getLogger(PortalController.class).warn("Request failed: {}",e.getClass().getSimpleName());return ResponseEntity.status(502).body(Map.of("error","Operation failed; check source configuration and connectivity"));}
}
