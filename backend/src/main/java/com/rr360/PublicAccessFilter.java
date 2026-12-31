package com.rr360;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component
class PublicAccessFilter extends OncePerRequestFilter {
 @Value("${app.public-access}") boolean publicAccess;
 private long window=0; private int count=0;
 private synchronized boolean permitted(){long now=System.currentTimeMillis()/60000;if(now!=window){window=now;count=0;}return ++count<=120;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  if(publicAccess && req.getRequestURI().startsWith("/api/") && !req.getMethod().equals("GET")&&!req.getMethod().equals("HEAD")&&!req.getMethod().equals("OPTIONS")&&!permitted()){
   res.setStatus(429);res.setContentType("application/json");res.getWriter().write("{\"message\":\"Please wait a minute before trying again.\"}");return;
  }chain.doFilter(req,res);
 }
}
