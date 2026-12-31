package com.rr360;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.apache.poi.ss.usermodel.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api")
public class PortalController {
 @org.springframework.beans.factory.annotation.Value("${app.public-access}") boolean publicAccess;
 private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
 private final AccountRepository users; private final RoleRepository roles; private final AuditRepository audit; private final DocumentRepository docs; private final SnapshotRepository snapshots;
 private static final Set<String> GROUPS=Set.of("B2C","B2B","Technical","Enabling Functions");
 PortalController(AccountRepository u,RoleRepository r,AuditRepository a,DocumentRepository d,SnapshotRepository s,org.springframework.security.crypto.password.PasswordEncoder p){passwordEncoder=p;users=u;roles=r;audit=a;docs=d;snapshots=s;}
 private static ResponseStatusException bad(String msg){return new ResponseStatusException(HttpStatus.BAD_REQUEST,msg);}
 private static ResponseStatusException forbidden(){return new ResponseStatusException(HttpStatus.FORBIDDEN,"This action is outside your permissions.");}
 private Account user(Authentication auth){return users.findByEmail(auth.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}
 private boolean admin(Account a){return a.accessRole.equals("ADMIN");}
 private boolean global(Account a){return admin(a)||a.accessRole.equals("MANAGEMENT");}
 private boolean scope(Account a,RoleRecord r){return global(a)||(a.division.equals(r.division)&&(!a.accessRole.equals("VIEWER")||a.assignedRoleCode.equals(r.code)));}
 private List<RoleRecord> visible(Account a){return roles.findAll().stream().filter(r->scope(a,r)).sorted(Comparator.comparing(r->r.code)).toList();}
 private RoleRecord get(Account a,long id){var r=roles.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Role not found"));if(!scope(a,r))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Role not found");return r;}
 private void requirePrivate(){if(publicAccess)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This operation is available in the private workspace.");}
 private void requireAdmin(Account a){if(!admin(a))throw forbidden();}
 private void requireEditor(Account a){if(!admin(a)&&!a.accessRole.equals("EDITOR"))throw forbidden();}
 private void log(Account a,RoleRecord r,String action,String detail){audit.save(new AuditEvent(r.id,a.email,action,detail));}
 private void snapshot(){var list=roles.findAll();var s=new ComplianceSnapshot();s.totalRoles=list.size();for(var r:list){switch(r.getStatus()){case "CURRENT"->s.currentRoles++;case "PENDING"->s.pendingRoles++;case "OVERDUE"->s.overdueRoles++;case "NOT_CREATED"->s.missingRoles++;default->s.unknownRoles++;}}snapshots.save(s);}
 public record RoleInput(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{2,30}") String code,@NotBlank @Size(max=150) String title,@NotBlank @Size(max=100) String division,@NotBlank @Size(max=40) String businessGroup,@NotBlank @Size(max=100) String vertical,@NotBlank @Size(max=100) String owner,@Size(max=2500) String summary,@Size(max=500) String documentRef,@Size(max=500) String exceptionNote,LocalDate dueDate,Long revision){}
 public record Action(@NotBlank String action,@Size(max=500) String comment,Long revision){}
 private void apply(RoleInput x,RoleRecord r){
   if(!GROUPS.contains(x.businessGroup()))throw bad("Select a valid business group.");
   String link=Objects.toString(x.documentRef(),"").trim();if(publicAccess&&!link.isEmpty())throw bad("External document links are disabled in the public workspace.");
   if(!link.isEmpty()){try{var u=java.net.URI.create(link);if(!"https".equalsIgnoreCase(u.getScheme()) || u.getHost()==null || u.getUserInfo()!=null)throw new IllegalArgumentException();}catch(IllegalArgumentException e){throw bad("Document link must be an HTTPS URL.");}}
   r.code=x.code().trim().toUpperCase(Locale.ROOT);r.title=x.title().trim();r.division=x.division().trim();r.businessGroup=x.businessGroup();r.vertical=x.vertical().trim();r.owner=x.owner().trim();r.summary=Objects.toString(x.summary(),"").trim();r.documentRef=link;r.exceptionNote=Objects.toString(x.exceptionNote(),"").trim();r.dueDate=x.dueDate();
 }
 @GetMapping("/roles") List<RoleRecord> list(Authentication auth){return visible(user(auth));}
 @GetMapping("/roles/{id}") Map<String,Object> detail(Authentication auth,@PathVariable long id){var a=user(auth);var r=get(a,id);return Map.of("record",r,"history",a.accessRole.equals("VIEWER")?List.of():audit.findByRecordIdOrderByOccurredAtDesc(id),"documents",a.accessRole.equals("VIEWER")&&!r.lifecycle.equals("APPROVED")?List.of():docs.findByRecordIdOrderByUploadedAtDesc(id));}
 @PostMapping("/roles") @Transactional RoleRecord add(Authentication auth,@Valid @RequestBody RoleInput x){var a=user(auth);requireAdmin(a);if(publicAccess&&roles.count()>=100)throw bad("Public workspace role limit reached.");var r=new RoleRecord();apply(x,r);if(roles.existsByCode(r.code))throw bad("Role code already exists");roles.saveAndFlush(r);log(a,r,"CREATED","Role registered");snapshot();return r;}
 @PutMapping("/roles/{id}") @Transactional RoleRecord edit(Authentication auth,@PathVariable long id,@Valid @RequestBody RoleInput x){
   var a=user(auth);requireEditor(a);var r=get(a,id);if(x.revision()==null||x.revision()!=r.revision)throw new ResponseStatusException(HttpStatus.CONFLICT,"Record changed; refresh and try again.");
   if(!admin(a)&&(!a.division.equals(x.division())||!r.code.equalsIgnoreCase(x.code())))throw forbidden();
   if(!admin(a)&&!Set.of("NOT_CREATED","DRAFT","REJECTED").contains(r.lifecycle))throw bad("Request a draft revision before editing.");
   if(!r.code.equalsIgnoreCase(x.code())&&roles.existsByCode(x.code().toUpperCase(Locale.ROOT)))throw bad("Role code already exists");
   boolean wasApproved=r.lifecycle.equals("APPROVED");apply(x,r);if(wasApproved){r.lifecycle="DRAFT";r.validationDate=null;}roles.saveAndFlush(r);log(a,r,"UPDATED",wasApproved?"Role details changed; revalidation required":"Role details updated");snapshot();return r;
 }
 @PostMapping("/roles/{id}/actions") @Transactional RoleRecord transition(Authentication auth,@PathVariable long id,@Valid @RequestBody Action x){
   var a=user(auth);var r=get(a,id);String action=x.action().toUpperCase(Locale.ROOT);String comment=Objects.toString(x.comment(),"").trim();
   if(x.revision()==null||x.revision()!=r.revision)throw new ResponseStatusException(HttpStatus.CONFLICT,"Record changed; refresh and try again.");
   switch(action){
    case "DRAFT" -> {requireEditor(a);if(!Set.of("NOT_CREATED","REJECTED","APPROVED").contains(r.lifecycle))throw bad("Cannot start a draft in this state.");r.lifecycle="DRAFT";r.validationDate=null;}
    case "SUBMIT" -> {requireEditor(a);if(!Set.of("DRAFT","REJECTED").contains(r.lifecycle))throw bad("Only draft or rejected documents can be submitted.");if(r.summary.isBlank()||(!publicAccess&&r.documentRef.isBlank()&&docs.findByRecordIdOrderByUploadedAtDesc(id).isEmpty()))throw bad("Add responsibilities and an uploaded document or HTTPS reference first.");r.lifecycle="PENDING_VALIDATION";}
    case "APPROVE" -> {if(!admin(a)&&!a.accessRole.equals("HEAD"))throw forbidden();if(!r.lifecycle.equals("PENDING_VALIDATION"))throw bad("Only submitted documents can be validated.");r.lifecycle="APPROVED";r.validationDate=LocalDate.now();}
    case "REJECT" -> {if(!admin(a)&&!a.accessRole.equals("HEAD"))throw forbidden();if(!r.lifecycle.equals("PENDING_VALIDATION")||comment.isBlank())throw bad("A pending document and rejection reason are required.");r.lifecycle="REJECTED";r.validationDate=null;}
    default -> throw bad("Unsupported action");
   }
   roles.saveAndFlush(r);log(a,r,action,comment.isBlank()?action+" by "+a.name:comment);snapshot();return r;
 }
 @PostMapping("/roles/{id}/documents") @Transactional Map<String,Object> upload(Authentication auth,@PathVariable long id,@RequestParam("file") MultipartFile f) throws IOException {
   var a=user(auth);requirePrivate();requireEditor(a);var r=get(a,id);if(!Set.of("DRAFT","REJECTED","NOT_CREATED").contains(r.lifecycle))throw bad("Start a draft before uploading a revision.");
   String name=Objects.toString(f.getOriginalFilename(),"document").replaceAll("[^a-zA-Z0-9._ -]","_");if(name.length()>180||f.isEmpty()||f.getSize()>10*1024*1024)throw bad("Choose a nonempty file up to 10 MB.");
   byte[] bytes=f.getBytes();String type;
   if(name.toLowerCase().endsWith(".pdf")&&bytes.length>=5&&new String(bytes,0,5,StandardCharsets.US_ASCII).equals("%PDF-"))type="application/pdf";
   else if(name.toLowerCase().endsWith(".docx")&&bytes.length>4&&bytes[0]==80&&bytes[1]==75)type="application/vnd.openxmlformats-officedocument.wordprocessingml.document";
   else throw bad("Only PDF and DOCX files with matching signatures are accepted.");
   var d=new DocumentVersion();d.recordId=id;d.filename=name;d.contentType=type;d.fileData=bytes;d.uploadedBy=a.email;docs.save(d);if(r.lifecycle.equals("NOT_CREATED"))r.lifecycle="DRAFT";roles.saveAndFlush(r);log(a,r,"UPLOADED",name);snapshot();return Map.of("id",d.id,"filename",name);
 }
 @GetMapping("/roles/{id}/documents/{docId}") ResponseEntity<byte[]> download(Authentication auth,@PathVariable long id,@PathVariable long docId){
   var a=user(auth);var r=get(a,id);if(a.accessRole.equals("VIEWER")&&!r.lifecycle.equals("APPROVED"))throw forbidden();var d=docs.findById(docId).filter(v->v.recordId.equals(id)).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(d.filename,StandardCharsets.UTF_8).build().toString()).header("X-Content-Type-Options","nosniff").contentType(MediaType.parseMediaType(d.contentType)).body(d.fileData);
 }
 @GetMapping("/audit") List<AuditEvent> events(Authentication auth){var a=user(auth);if(a.accessRole.equals("VIEWER"))throw forbidden();Set<Long> ids=visible(a).stream().map(r->r.id).collect(Collectors.toSet());return audit.findAll().stream().filter(e->ids.contains(e.recordId)).sorted(Comparator.comparing((AuditEvent e)->e.occurredAt).reversed()).limit(500).toList();}
 @GetMapping("/snapshots") List<ComplianceSnapshot> history(Authentication auth){if(!global(user(auth)))throw forbidden();return snapshots.findTop30ByOrderByCapturedAtDesc().reversed();}
 @PostMapping("/snapshots") @Transactional Map<String,String> takeSnapshot(Authentication auth){requireAdmin(user(auth));snapshot();return Map.of("message","Snapshot saved");}
 @GetMapping("/users") List<AuthController.User> directory(Authentication auth){requireAdmin(user(auth));return users.findAll().stream().map(AuthController::view).toList();}
 public record AccountInput(@NotBlank @Email @Size(max=160) String email,@NotBlank @Size(max=100) String name,@NotBlank @Size(min=12,max=72) String password,@NotBlank String role,@NotBlank @Size(max=100) String division,@Size(max=30) String assignedRoleCode){}
 @PostMapping("/users") @Transactional AuthController.User createAccount(Authentication auth,@Valid @RequestBody AccountInput x){
   requireAdmin(user(auth));requirePrivate();
   String email=x.email().trim().toLowerCase(Locale.ROOT);
   if(users.findByEmail(email).isPresent())throw bad("Account already exists.");
   if(!Set.of("ADMIN","HEAD","EDITOR","MANAGEMENT","VIEWER").contains(x.role()))throw bad("Unsupported access role.");
   String division=Set.of("ADMIN","MANAGEMENT").contains(x.role())?"ALL":x.division().trim();
   String assigned=Objects.toString(x.assignedRoleCode(),"").trim().toUpperCase(Locale.ROOT);
   if(!Set.of("ADMIN","MANAGEMENT").contains(x.role())&&roles.findAll().stream().noneMatch(r->r.division.equals(division)))throw bad("Choose a registered division.");
   if(x.role().equals("VIEWER")&&roles.findAll().stream().noneMatch(r->r.code.equals(assigned)&&r.division.equals(division)))throw bad("Employee requires an assigned role in the selected division.");
   var a=new Account(email,x.name().trim(),passwordEncoder.encode(x.password()),x.role(),division);
   a.assignedRoleCode=x.role().equals("VIEWER")?assigned:"";users.save(a);return AuthController.view(a);
 }
 @PostMapping("/imports") @Transactional Map<String,Object> importWorkbook(Authentication auth,@RequestParam("file") MultipartFile file) throws IOException {
   var a=user(auth);requirePrivate();requireAdmin(a);if(file.isEmpty()||!Objects.toString(file.getOriginalFilename(),"").toLowerCase().endsWith(".xlsx"))throw bad("Upload an XLSX workbook using the provided template.");
   int inserted=0;Set<String> codes=new HashSet<>();
   try(Workbook wb=WorkbookFactory.create(file.getInputStream())){
    var sheet=wb.getSheetAt(0);var fmt=new DataFormatter();String[] header={"code","title","division","businessGroup","vertical","owner","summary"};
    if(sheet.getRow(0)==null)throw bad("Workbook is empty.");
    for(int c=0;c<header.length;c++)if(!header[c].equals(fmt.formatCellValue(sheet.getRow(0).getCell(c)).trim()))throw bad("Expected column "+header[c]+" at position "+(c+1));
    if(sheet.getLastRowNum()>2000)throw bad("Maximum 2,000 rows per import.");
    for(int i=1;i<=sheet.getLastRowNum();i++){Row row=sheet.getRow(i);if(row==null)continue;String[] v=new String[7];for(int c=0;c<7;c++)v[c]=fmt.formatCellValue(row.getCell(c)).trim();
      if(Arrays.stream(v).allMatch(String::isBlank))continue;
      if(!v[0].matches("[A-Za-z0-9_-]{2,30}")||v[1].isBlank()||v[1].length()>150||v[2].isBlank()||v[2].length()>100||v[4].isBlank()||v[4].length()>100||v[5].isBlank()||v[5].length()>100||v[6].length()>2500)throw bad("Invalid values at row "+(i+1));
      String code=v[0].toUpperCase(Locale.ROOT);if(!codes.add(code)||roles.existsByCode(code))throw bad("Duplicate role code at row "+(i+1)+": "+code);
      var r=new RoleRecord();apply(new RoleInput(code,v[1],v[2],v[3],v[4],v[5],v[6],"","",null,null),r);roles.saveAndFlush(r);log(a,r,"IMPORTED","Imported via role master workbook");inserted++;
    }
   }catch(ResponseStatusException e){throw e;}catch(Exception e){throw bad("Invalid Excel workbook; no rows imported.");}
   snapshot();return Map.of("inserted",inserted);
 }
 private String csvCell(String s){s=Objects.toString(s,"");if(!s.isEmpty()&&"=+-@\t\r".indexOf(s.charAt(0))>=0)s="'"+s;return "\""+s.replace("\"","\"\"")+"\"";}
 @GetMapping(value="/reports/export",produces="text/csv") ResponseEntity<byte[]> csv(Authentication auth){
   var a=user(auth);if(a.accessRole.equals("VIEWER"))throw forbidden();var out=new StringBuilder("Code,Role,Division,Group,Vertical,Owner,Lifecycle,Compliance,Validation Date,Refresh Deadline,Exception\r\n");
   for(var r:visible(a))out.append(Stream.of(r.code,r.title,r.division,r.businessGroup,r.vertical,r.owner,r.lifecycle,r.getStatus(),Objects.toString(r.validationDate,""),Objects.toString(r.getRefreshDeadline(),""),r.exceptionNote).map(this::csvCell).collect(Collectors.joining(","))).append("\r\n");
   return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=rr-portal-report.csv").contentType(MediaType.parseMediaType("text/csv;charset=UTF-8")).body(out.toString().getBytes(StandardCharsets.UTF_8));
 }
}
