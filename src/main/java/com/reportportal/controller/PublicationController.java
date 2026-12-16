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
public class PublicationController {
 private final Registry registry;
 public PublicationController(Registry registry){this.registry=registry;}
 @GetMapping("/api/admin/status") @ResponseBody Status status(@RequestParam("id") String id){return registry.status(id);}
 @PostMapping("/api/admin/publish") @ResponseBody void publish(@RequestParam("id") String id)throws Exception{registry.publish(id);}
 @PostMapping("/api/admin/disable") @ResponseBody void disable(@RequestParam("id") String id)throws Exception{registry.disable(id);}
 @GetMapping("/api/admin/history") @ResponseBody List<Revision> history(@RequestParam("id") String id){return registry.history(id);}
 @PostMapping("/api/admin/rollback") @ResponseBody void rollback(@RequestParam("id") String id,@RequestParam("version") long version)throws Exception{registry.rollback(id,version);}

}
