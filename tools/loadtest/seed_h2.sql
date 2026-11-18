SET @H = '$2a$10$aFVgHKLXfhoaPOxM/xk/3O6GaEOM63mVwps9b1ZJqMuGXsz3XKWPy';
INSERT INTO users(name,email,password_hash,role,batch,created_at,consent_at,login_count,last_login_at,active_seconds)
  SELECT 'Mentor '||x, 'm'||x||'@load.local', @H, 'FACULTY', NULL, NOW(), NOW(), 5, NOW(), 3000 FROM SYSTEM_RANGE(1,200);
INSERT INTO users(name,email,password_hash,role,batch,created_at,consent_at,login_count,last_login_at,last_active_at,active_seconds,mentor_id)
  SELECT 'Student '||x, 's'||x||'@load.local', @H, 'STUDENT', 'BCA-'||(2022+MOD(x,3)), NOW(), NOW(), MOD(x,9), NOW(), NOW(), 600*MOD(x,7), 1+1+MOD(x,200) FROM SYSTEM_RANGE(1,5000);
INSERT INTO users(name,email,password_hash,role,batch,created_at,consent_at,is_approved,mentor_id)
  SELECT 'Pending '||x, 'p'||x||'@load.local', @H, 'STUDENT', 'BCA-2025', NOW(), NOW(), FALSE, 2 FROM SYSTEM_RANGE(1,10);
INSERT INTO attempts(user_id,topic_id,score,total,answers,taken_at,difficulty,scored)
  SELECT 202+MOD(r,5000), 1+MOD(r*7,12), MOD(r*13,11), 10, '0,1,2,3,0,1,2,3,0,1', NOW(),
         CASEWHEN(MOD(r,3)=0,'BEGINNER',CASEWHEN(MOD(r,3)=1,'INTERMEDIATE','ADVANCED')), TRUE
  FROM SYSTEM_RANGE(1,100000) t(r);
SELECT COUNT(*) FROM users; SELECT COUNT(*) FROM attempts;
