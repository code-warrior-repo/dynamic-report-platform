package com.reportportal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.file.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
@SpringBootTest @AutoConfigureMockMvc
class PortalIntegrationTest {
 static final Path DATA=create();
 static Path create(){try{return Files.createTempDirectory("portal-test-");}catch(Exception e){throw new IllegalStateException(e);}}
 @DynamicPropertySource static void props(DynamicPropertyRegistry r){r.add("portal.data-dir",()->DATA.toString());}
 @Autowired MockMvc mvc;
 @Test @WithMockUser(roles="USER") void reportUserCannotAdminister()throws Exception{mvc.perform(get("/api/admin/reports")).andExpect(status().isForbidden());mvc.perform(get("/api/reports")).andExpect(status().isOk());}
 @Test @WithMockUser(roles="ADMIN") void explicitParameterBindingAndCsrf()throws Exception{mvc.perform(post("/api/admin/refresh").param("id","missing").with(csrf())).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Unknown source"));mvc.perform(post("/api/admin/refresh").param("id","missing")).andExpect(status().isForbidden());}
}
