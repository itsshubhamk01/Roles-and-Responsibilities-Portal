package com.rr360;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component
class SeedData implements CommandLineRunner {
 final AccountRepository users; final RoleRepository roles; final AuditRepository audit; final SnapshotRepository snaps; final PasswordEncoder pw;
 @Value("${app.sample-accounts}") boolean sampleAccounts;
 @Value("${app.admin-email}") String adminEmail;
 @Value("${app.admin-password}") String adminPassword;
 SeedData(AccountRepository u,RoleRepository r,AuditRepository a,SnapshotRepository s,PasswordEncoder p){users=u;roles=r;audit=a;snaps=s;pw=p;}
 private void user(String e,String n,String p,String r,String d){if(users.findByEmail(e).isEmpty())users.save(new Account(e,n,pw.encode(p),r,d));}
 @Override @Transactional public void run(String... args){
   if(!sampleAccounts){if(users.findByEmail("admin@example.com").isPresent())throw new IllegalStateException("Use a fresh private database without shared accounts.");if(users.count()==0){if(adminEmail.isBlank()||adminPassword.length()<16)throw new IllegalStateException("Set BOOTSTRAP_ADMIN_EMAIL and a 16+ character BOOTSTRAP_ADMIN_PASSWORD.");user(adminEmail.toLowerCase(),"Administrator",adminPassword,"ADMIN","ALL");}return;}
   String p="ChangeMe123!";
   user("admin@example.com","Portal Administrator",p,"ADMIN","ALL");
   user("head@example.com","Sales Division Head",p,"HEAD","Sales");user("editor@example.com","R&R Coordinator",p,"EDITOR","Sales");user("management@example.com","Management",p,"MANAGEMENT","ALL");user("viewer@example.com","Employee",p,"VIEWER","Sales");
   var viewer=users.findByEmail("viewer@example.com").orElseThrow();viewer.assignedRoleCode="RR-002";users.save(viewer);
   String[] divisions={"Sales","Marketing","Manufacturing","Research & Development","Finance","Information Technology"};
   String[] groups={"B2C","B2B","Technical","Technical","Enabling Functions","Enabling Functions"};
   String[][] titles={{"Area Sales Manager","Regional Sales Executive","Channel Development Lead","Retail Operations Specialist","Key Account Coordinator","Sales Analyst"},{"Brand Manager","Marketing Analyst","Digital Campaign Lead","Consumer Insights Specialist","Trade Marketing Executive","Product Communications Lead"},{"Plant Manager","Production Supervisor","Quality Assurance Engineer","Maintenance Planner","Safety Officer","Supply Chain Coordinator"},{"Research Scientist","Formulation Engineer","Laboratory Analyst","Product Development Lead","Technical Services Engineer","Innovation Coordinator"},{"Financial Analyst","Accounts Executive","Internal Audit Associate","Credit Controller","Tax Analyst","Budgeting Specialist"},{"Application Developer","SharePoint Coordinator","Infrastructure Engineer","IT Support Analyst","Security Analyst","Data Engineer"}};
   int k=0;
   for(int d=0;d<divisions.length;d++)for(int i=0;i<6;i++){
    k++;String code=String.format("RR-%03d",k);if(roles.existsByCode(code))continue;
    var r=new RoleRecord();r.code=code;r.title=titles[d][i];r.division=divisions[d];r.businessGroup=groups[d];r.vertical=divisions[d]+" Operations";r.owner=divisions[d]+" Head";r.summary="Coordinate "+r.title.toLowerCase()+" responsibilities, maintain process documentation, report agreed KPIs and follow approved governance procedures.";
    int status=(k*7)%12;
    if(status<7){r.lifecycle="APPROVED";r.validationDate=LocalDate.now().minusMonths(4+k);}
    else if(status<9){r.lifecycle="PENDING_VALIDATION";r.dueDate=LocalDate.now().plusDays(k%9-3);}
    else if(status==9){r.lifecycle="APPROVED";r.validationDate=LocalDate.now().minusYears(6).minusDays(k);}
    else if(status==10){r.lifecycle="NOT_CREATED";r.summary="";r.dueDate=LocalDate.now().plusDays(7);}
    else {r.lifecycle="APPROVED";r.exceptionNote="Validation date missing; requires administrator review.";}
    if(!r.lifecycle.equals("NOT_CREATED")){r.documentRef="";} // no fabricated corporate URL
    if(k%11==0)r.exceptionNote="Possible duplicate role mapping; review required.";
    roles.saveAndFlush(r);audit.save(new AuditEvent(r.id,"system","SEEDED","Initial sample role registered"));
   }
   if(snaps.count()==0){var records=roles.findAll();var s=new ComplianceSnapshot();s.totalRoles=records.size();for(var r:records)switch(r.getStatus()){case "CURRENT"->s.currentRoles++;case "PENDING"->s.pendingRoles++;case "OVERDUE"->s.overdueRoles++;case "NOT_CREATED"->s.missingRoles++;default->s.unknownRoles++;}snaps.save(s);}
 }
}
