package com.reportportal.integration.auth;
import com.reportportal.auth.LocalAuth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=com.reportportal.PortalApplication.class) @AutoConfigureMockMvc
class AuthenticationRegressionTest {
    static final Path DATA=temporaryData();
    static Path temporaryData(){try{return Files.createTempDirectory("portal-auth-test-");}catch(Exception e){throw new IllegalStateException(e);}}
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r){r.add("portal.data-dir", DATA::toString);}
    @Autowired MockMvc mvc;

    @Test void documentRoutesRedirectBeforeAnyFrontendJavaScriptRuns() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login/?next=%2F"));
        for(String path:new String[]{"/admin","/admin/","/admin/index.html"})
            mvc.perform(get(path)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login/?next=%2Fadmin%2F"));
        mvc.perform(get("/login/")).andExpect(status().isOk()).andExpect(forwardedUrl("/login/index.html")).andExpect(header().string("Cache-Control","no-store"));
    }
    @Test void loginRequiresCsrfAndRejectsBadCredentials() throws Exception {
        var s=new MockHttpSession();String token=LocalAuth.csrf(s);
        mvc.perform(post("/api/auth/login").session(s).contentType("application/json").content("{\"username\":\"admin\",\"password\":\"admin-demo\"}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").session(s).header("X-CSRF-TOKEN",token).contentType("application/json").content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/session").session(s)).andExpect(status().isUnauthorized());
    }
    @Test void loginRotatesSessionAndCsrfAndLogoutInvalidatesSession() throws Exception {
        var initial=new MockHttpSession();String oldId=initial.getId(),oldToken=LocalAuth.csrf(initial);
        var s=login(initial,"admin","admin-demo");assertNotEquals(oldId,s.getId());assertNotEquals(oldToken,LocalAuth.csrf(s));
        mvc.perform(get("/api/session").session(s)).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("admin")).andExpect(jsonPath("$.admin").value(true));
        mvc.perform(post("/api/auth/logout").session(s).header("X-CSRF-TOKEN",oldToken)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").session(s).header("X-CSRF-TOKEN",LocalAuth.csrf(s))).andExpect(status().isOk());
        assertTrue(s.isInvalid());mvc.perform(get("/api/session")).andExpect(status().isUnauthorized());
    }
    @Test void reporterCannotAccessAdminPagesOrMutationApis() throws Exception {
        var s=login(new MockHttpSession(),"reporter","user-demo");
        mvc.perform(get("/admin/index.html").session(s)).andExpect(redirectedUrl("/access-denied/"));
        mvc.perform(get("/access-denied/").session(s)).andExpect(forwardedUrl("/access-denied/index.html"));
        mvc.perform(get("/api/admin/reports").session(s)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/publish").param("id","missing").session(s).header("X-CSRF-TOKEN",LocalAuth.csrf(s))).andExpect(status().isForbidden());
        mvc.perform(get("/api/reports").session(s)).andExpect(status().isOk());
        mvc.perform(get("/api/unknown").session(s)).andExpect(status().isForbidden());
    }
    private MockHttpSession login(MockHttpSession initial,String user,String password)throws Exception{
        var result=mvc.perform(post("/api/auth/login").session(initial).header("X-CSRF-TOKEN",LocalAuth.csrf(initial)).contentType("application/json").content("{\"username\":\""+user+"\",\"password\":\""+password+"\"}"))
            .andExpect(status().isOk()).andReturn();
        return (MockHttpSession)result.getRequest().getSession(false);
    }
}
