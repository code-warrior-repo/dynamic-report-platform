package com.reportportal.controller;
import com.reportportal.service.parameter.ParameterTypes;
import com.reportportal.domain.parameter.ParameterTypeDefinition;
import com.reportportal.service.report.Registry;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import static com.reportportal.domain.PublicationModels.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;import java.io.*;import static com.reportportal.domain.Models.*;
@Controller
public class ParameterTypeController {
 private final Registry registry;
 private final ParameterTypes parameterTypes;
 public ParameterTypeController(Registry registry,ParameterTypes parameterTypes){this.registry=registry;this.parameterTypes=parameterTypes;}
 @GetMapping("/api/admin/types") @ResponseBody Set<String> types(){return parameterTypes.names();}
 @GetMapping("/api/admin/type-definitions") @ResponseBody Collection<ParameterTypeDefinition> typeDefinitions(){return parameterTypes.definitions();}
 @PutMapping("/api/admin/type-definitions") @ResponseBody void typeSave(@RequestBody ParameterTypeDefinition d)throws Exception{registry.saveType(d);}
 @DeleteMapping("/api/admin/type-definitions") @ResponseBody void typeDelete(@RequestParam("id") String id)throws Exception{registry.deleteType(id);}

}
