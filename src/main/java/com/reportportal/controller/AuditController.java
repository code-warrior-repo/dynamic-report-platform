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
public class AuditController {
 private final Registry registry;
 public AuditController(Registry registry){this.registry=registry;}
 @GetMapping("/api/admin/audit") @ResponseBody List<Audit> audit(){return registry.audit();}

}
