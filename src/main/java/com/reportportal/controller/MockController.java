package com.reportportal.controller;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;import org.springframework.http.*;import org.springframework.core.io.ClassPathResource;import java.util.*;
@RestController @ConditionalOnProperty(name="portal.mock-enabled",havingValue="true",matchIfMissing=true)
class MockController {
 @GetMapping(value="/openapi/orders.json",produces="application/json") ClassPathResource spec(){return new ClassPathResource("mock/orders.json");}
 @GetMapping(value="/openapi/customers.json",produces="application/json") ClassPathResource customers(){return new ClassPathResource("mock/customers.json");}
 @GetMapping("/mock/customer-options") List<Map<String,String>> customerOptions(){return List.of(Map.of("id","C1001","name","Acme Corporation"),Map.of("id","C1002","name","Global Industries"));}
 @GetMapping("/mock/statuses") List<Map<String,String>> statuses(){return List.of(Map.of("id","OPEN","name","Open"),Map.of("id","CLOSED","name","Closed"));}
 @GetMapping("/mock/regions") List<Map<String,String>> regions(){return List.of(Map.of("id","EAST","name","East"),Map.of("id","WEST","name","West"));}
 @GetMapping("/mock/cities") Map<String,Object> cities(@RequestParam("region") String region){return Map.of("data",region.equals("EAST")?List.of(Map.of("id","BOS","name","Boston"),Map.of("id","NYC","name","New York")):List.of(Map.of("id","SEA","name","Seattle"),Map.of("id","SFO","name","San Francisco")));}
 @GetMapping(value="/mock/orders",produces="text/csv") String orders(@RequestParam("startDate") String startDate,@RequestParam(name="status",required=false) List<String> status){return "orderId,status,amount\n1001,OPEN,125.50\n1002,CLOSED,250.00\n";}
 @GetMapping(value="/mock/orders",produces="application/json") List<Map<String,Object>> ordersJson(@RequestParam("startDate") String startDate){return List.of(Map.of("orderId",1001,"status","OPEN","amount",125.50));}
 @PostMapping(value="/mock/customers",produces="text/csv") String customers(@RequestBody Map<String,Object> body){return "customerId,region\nC100,EAST\nC200,WEST\n";}
}
