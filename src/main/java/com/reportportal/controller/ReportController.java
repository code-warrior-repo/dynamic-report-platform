package com.reportportal.controller;
import com.reportportal.service.report.Registry;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import static com.reportportal.domain.PublicationModels.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;import java.io.*;import static com.reportportal.domain.Models.*;
@Controller
public class ReportController {
 private final Registry registry;
 public ReportController(Registry registry){this.registry=registry;}
 @GetMapping("/api/reports") @ResponseBody List<EffectiveReport> reports(){return registry.list(false);}
 @GetMapping("/api/admin/reports") @ResponseBody List<EffectiveReport> all(){return registry.list(true);}
 @GetMapping("/api/admin/config") @ResponseBody Config config(@RequestParam("id") String id){return registry.config(id);}
 @PutMapping("/api/admin/config") @ResponseBody void save(@RequestParam("id") String id,@RequestBody Config c)throws Exception{registry.save(id,c);}

}
