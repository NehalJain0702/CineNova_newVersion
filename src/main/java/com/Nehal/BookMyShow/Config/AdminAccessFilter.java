package com.Nehal.BookMyShow.Config;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
@Component @Order(1)
public class AdminAccessFilter implements Filter {
 @Value("${admin.username:}") private String username;
 @Value("${admin.password:}") private String password;
 @Override public void doFilter(ServletRequest req,ServletResponse res,FilterChain chain) throws IOException,ServletException {
  HttpServletRequest r=(HttpServletRequest)req; HttpServletResponse w=(HttpServletResponse)res;
  if(!r.getRequestURI().startsWith("/api/admin/") || "OPTIONS".equalsIgnoreCase(r.getMethod())){chain.doFilter(req,res);return;}
  String h=r.getHeader("Authorization"); boolean valid=false;
  if(!username.isBlank()&&!password.isBlank()&&h!=null&&h.startsWith("Basic ")){
   try {String raw=new String(Base64.getDecoder().decode(h.substring(6)),StandardCharsets.UTF_8);
    byte[] a=raw.getBytes(StandardCharsets.UTF_8);byte[] b=(username+":"+password).getBytes(StandardCharsets.UTF_8);
    valid=MessageDigest.isEqual(a,b);
   }catch(IllegalArgumentException ignored){}
  }
  if(!valid){w.setHeader("WWW-Authenticate","Basic realm=\"CineNova Admin\"");w.sendError(401,"Admin credentials required");return;}
  chain.doFilter(req,res);
 }
}
