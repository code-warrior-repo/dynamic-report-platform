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
public class ReportGroupController {
 private final Registry registry;
 public ReportGroupController(Registry registry){this.registry=registry;}
 @GetMapping("/api/admin/groups") @ResponseBody Collection<CatalogGroup> groups(){return registry.groups();}
 @PutMapping("/api/admin/groups") @ResponseBody void groupSave(@RequestBody CatalogGroup group)throws Exception{registry.saveGroup(group);}
 @DeleteMapping("/api/admin/groups") @ResponseBody void groupDelete(@RequestParam("id") String id)throws Exception{registry.deleteGroup(id);}

}
