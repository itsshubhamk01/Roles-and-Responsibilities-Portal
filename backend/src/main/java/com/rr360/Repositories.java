package com.rr360;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
interface AccountRepository extends JpaRepository<Account,Long>{Optional<Account> findByEmail(String email);}
interface RoleRepository extends JpaRepository<RoleRecord,Long>{boolean existsByCode(String code);}
interface AuditRepository extends JpaRepository<AuditEvent,Long>{List<AuditEvent> findByRecordIdOrderByOccurredAtDesc(Long id);}
interface DocumentRepository extends JpaRepository<DocumentVersion,Long>{List<DocumentVersion> findByRecordIdOrderByUploadedAtDesc(Long id);}
interface SnapshotRepository extends JpaRepository<ComplianceSnapshot,Long>{List<ComplianceSnapshot> findTop30ByOrderByCapturedAtDesc();}
