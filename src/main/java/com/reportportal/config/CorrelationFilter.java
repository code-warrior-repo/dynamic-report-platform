package com.reportportal.config;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

@Component @Order(-200)
public class CorrelationFilter extends OncePerRequestFilter {
    private static final String KEY="portal.correlationId";
    public static String id(HttpServletRequest request){return java.util.Objects.toString(request.getAttribute(KEY),"unknown");}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        String id=UUID.randomUUID().toString();
        request.setAttribute(KEY,id);response.setHeader("X-Correlation-ID",id);
        MDC.put("correlationId",id);
        try{chain.doFilter(request,response);}finally{MDC.remove("correlationId");}
    }
}
