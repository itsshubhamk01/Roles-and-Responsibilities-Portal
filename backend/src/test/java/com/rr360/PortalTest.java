package com.rr360;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:rrtest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","app.sample-accounts=true"}) @AutoConfigureMockMvc
class PortalTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json;
 String token(String email)throws Exception{return json.readTree(mvc.perform(post("/api/auth/login").contentType("application/json").content("{\"email\":\""+email+"\",\"password\":\"ChangeMe123!\"}")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("token").asText();}
 @Test void compliancePolicy(){RoleRecord r=new RoleRecord();var today=LocalDate.of(2026,12,31);assertEquals("NOT_CREATED",r.compliance(today));r.lifecycle="PENDING_VALIDATION";assertEquals("PENDING",r.compliance(today));r.lifecycle="APPROVED";assertEquals("UNKNOWN",r.compliance(today));r.validationDate=today.minusYears(5);assertEquals("CURRENT",r.compliance(today));r.validationDate=today.minusYears(5).minusDays(1);assertEquals("OVERDUE",r.compliance(today));}
 @Test void loginAndScope()throws Exception{
 mvc.perform(get("/api/roles")).andExpect(status().isUnauthorized());
 String admin=token("admin@example.com");String head=token("head@example.com");
 var all=json.readTree(mvc.perform(get("/api/roles").header("Authorization","Bearer "+admin)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());assertTrue(all.size()>=36);
 var scoped=json.readTree(mvc.perform(get("/api/roles").header("Authorization","Bearer "+head)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());assertEquals(6,scoped.size());for(var r:scoped)assertEquals("Sales",r.get("division").asText());
 var outsider=all.get(7).get("id").asLong();mvc.perform(get("/api/roles/"+outsider).header("Authorization","Bearer "+head)).andExpect(status().isNotFound());
 mvc.perform(get("/api/users").header("Authorization","Bearer "+head)).andExpect(status().isForbidden());
 mvc.perform(get("/api/reports/export").header("Authorization","Bearer "+admin)).andExpect(status().isOk());
 }
 @Test void approveAndAudit()throws Exception{
 String head=token("head@example.com");var list=json.readTree(mvc.perform(get("/api/roles").header("Authorization","Bearer "+head)).andReturn().getResponse().getContentAsString());
 for(var r:list)if(r.get("lifecycle").asText().equals("PENDING_VALIDATION")){
 String id=r.get("id").asText();mvc.perform(post("/api/roles/"+id+"/actions").header("Authorization","Bearer "+head).contentType("application/json").content("{\"action\":\"APPROVE\",\"revision\":"+r.get("revision").asLong()+"}")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CURRENT"));
 mvc.perform(get("/api/roles/"+id).header("Authorization","Bearer "+head)).andExpect(status().isOk()).andExpect(jsonPath("$.history[0].action").value("APPROVE"));return;
 }fail("Expected pending seeded role");
 }
}
