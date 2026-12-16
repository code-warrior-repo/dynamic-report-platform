package com.reportportal.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import static com.reportportal.domain.PublicationModels.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;import java.io.*;import static com.reportportal.domain.Models.*;
@Controller
public class PageController {


 @GetMapping("/") String home(){return "forward:/index.html";}
 @GetMapping({"/admin","/admin/"}) String admin(){return "forward:/admin/index.html";}
 @GetMapping({"/login","/login/"}) String loginPage(){return "forward:/login/index.html";}
 @GetMapping({"/access-denied","/access-denied/"}) String deniedPage(){return "forward:/access-denied/index.html";}

}
