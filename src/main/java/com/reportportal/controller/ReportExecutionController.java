package com.reportportal.controller;
import com.reportportal.service.execution.ExecutionService;
import com.reportportal.service.audit.OperationalEvents;
import com.reportportal.client.Remote;
import com.reportportal.exception.ExternalApiException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import static com.reportportal.domain.PublicationModels.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;import java.io.*;import static com.reportportal.domain.Models.*;
@Controller
public class ReportExecutionController {
 private final ExecutionService execution;
 private final com.fasterxml.jackson.databind.ObjectMapper json;
 private final OperationalEvents events;
 public ReportExecutionController(ExecutionService execution,com.fasterxml.jackson.databind.ObjectMapper json,OperationalEvents events){this.execution=execution;this.json=json;this.events=events;}
 @PostMapping(value="/api/download",consumes=MediaType.APPLICATION_FORM_URLENCODED_VALUE) ResponseEntity<StreamingResponseBody> download(@RequestParam("id") String id,@RequestParam("payload") String payload)throws Exception{return execute(id,json.readValue(payload,Execution.class));}
 @PostMapping("/api/execute") ResponseEntity<StreamingResponseBody> execute(@RequestParam("id") String id,@RequestBody Execution input)throws Exception{
  long started=System.nanoTime();String eventId=OperationalEvents.id();String actor=OperationalEvents.actor();String format=input==null?null:input.outputFormat();
  // Only record the requested media type if it is a short MIME-like string, never arbitrary input.
  String logFormat=format!=null&&format.length()<=150&&format.matches("[A-Za-z0-9.+_-]+/[A-Za-z0-9.+_-]+")?format:null;
  try{
   var r=execution.execute(id,input);String actual=r.headers().firstValue("Content-Type").orElse("application/octet-stream");
   try{
    if(r.statusCode()/100!=2||!MediaType.parseMediaType(format).isCompatibleWith(MediaType.parseMediaType(actual)))throw new ExternalApiException("Unexpected upstream status or content type");
    if(r.headers().firstValueAsLong("Content-Length").orElse(0)>268435456L)throw new ExternalApiException("Download size exceeds limit");
    String ext=switch(format){case "text/plain"->"txt";case "text/csv"->"csv";case "application/pdf"->"pdf";case "application/json"->"json";case "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"->"xlsx";case "application/xml","text/xml"->"xml";case "application/zip"->"zip";default->"bin";};
    StreamingResponseBody stream=out->{long total=0;String status="FAILED";try(var in=Remote.boundedTime(r.body())){byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1){if(total+n>268435456L)throw new IOException("Download size exceeds limit");out.write(buffer,0,n);total+=n;}out.flush();status="SUCCESS";}finally{if(events!=null)events.record(true,eventId,id,actor,"DOWNLOAD",status,logFormat,started,total);}};
    return ResponseEntity.ok().contentType(MediaType.parseMediaType(actual)).header("Content-Disposition","attachment; filename=\"report."+ext+"\"").header("X-Content-Type-Options","nosniff").header("Cache-Control","no-store").body(stream);
   }catch(Exception e){r.body().close();throw e;}
  }catch(Exception e){if(events!=null)events.record(true,eventId,id,actor,"DOWNLOAD","FAILED",logFormat,started,0);throw e;}
 }

}
