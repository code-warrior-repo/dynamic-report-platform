package com.reportportal.integration.controller;
import com.reportportal.auth.LocalAuth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import java.nio.file.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(classes=com.reportportal.PortalApplication.class) @AutoConfigureMockMvc
class PortalIntegrationTest {
 static final Path DATA=create();
 static Path create(){try{return Files.createTempDirectory("portal-test-");}catch(Exception e){throw new IllegalStateException(e);}}
 @DynamicPropertySource static void props(DynamicPropertyRegistry r){r.add("portal.data-dir",()->DATA.toString());}
 @Autowired MockMvc mvc;
 MockHttpSession login(String user,String password)throws Exception{var s=new MockHttpSession();String csrf=LocalAuth.csrf(s);var result=mvc.perform(post("/api/auth/login").session(s).header("X-CSRF-TOKEN",csrf).contentType("application/json").content("{\"username\":\""+user+"\",\"password\":\""+password+"\"}")).andExpect(status().isOk()).andReturn();return (MockHttpSession)result.getRequest().getSession(false);}
 @Test void anonymousDenied()throws Exception{mvc.perform(get("/api/reports")).andExpect(status().isUnauthorized());}
 @Test void reportUserCannotAdminister()throws Exception{var s=login("reporter","user-demo");mvc.perform(get("/api/admin/reports").session(s)).andExpect(status().isForbidden());mvc.perform(get("/api/reports").session(s)).andExpect(status().isOk());}
 @Test void explicitParameterBindingAndCsrf()throws Exception{var s=login("admin","admin-demo");mvc.perform(post("/api/admin/refresh").session(s).param("id","missing").header("X-CSRF-TOKEN",LocalAuth.csrf(s))).andExpect(status().isBadRequest());mvc.perform(post("/api/admin/refresh").session(s).param("id","missing")).andExpect(status().isForbidden());}
}
