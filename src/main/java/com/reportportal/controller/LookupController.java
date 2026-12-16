package com.reportportal.controller;
import com.reportportal.service.execution.ExecutionService;
import com.reportportal.service.report.Registry;
import com.reportportal.dto.request.PreviewLookup;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import static com.reportportal.domain.PublicationModels.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;import java.io.*;import static com.reportportal.domain.Models.*;
@Controller
public class LookupController {
 private final Registry registry;
 private final ExecutionService execution;
 public LookupController(Registry registry,ExecutionService execution){this.registry=registry;this.execution=execution;}
 @PostMapping("/api/admin/preview-options") @ResponseBody List<Option> previewOptions(@RequestParam("id") String id,@RequestParam("field") String field,@RequestBody PreviewLookup input)throws Exception{return execution.options(registry.previewSnapshot(id,field,input.lookup()),field,input.values());}
 @PostMapping("/api/options") @ResponseBody List<Option> dependentOptions(@RequestParam("id") String id,@RequestParam("field") String field,@RequestBody Map<String,JsonNode> values)throws Exception{return execution.options(id,field,values);}
 @GetMapping("/api/options") @ResponseBody List<Option> options(@RequestParam("id") String id,@RequestParam("field") String field)throws Exception{return execution.options(id,field);}

}
