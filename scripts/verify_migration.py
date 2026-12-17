#!/usr/bin/env python3
"""Static source/schema compatibility checks; live integration tests are separate."""
from pathlib import Path
import re, sys
ROOT=Path(__file__).resolve().parents[1]
BASE=ROOT/'app/src/main/java/com/example/ungdungbanthoitrang'
java=list(BASE.rglob('*.java'))
requirements=[
 'app/build.gradle.kts','app/src/main/AndroidManifest.xml',
 'app/src/main/java/com/example/ungdungbanthoitrang/repository/SupabaseStore.java',
 'app/src/main/java/com/example/ungdungbanthoitrang/supabase/SupaTables.java',
 'app/src/main/java/com/example/ungdungbanthoitrang/supabase/SupaQuery.java',
 'scripts/relational_backend.sql','scripts/relational_payments.sql',
 'scripts/storage_anh_thoi_trang.sql','scripts/bootstrap_admin.sql',
 'supabase/functions/store/index.ts','supabase/functions/vnpay-ipn/index.ts',
 'supabase/functions/vnpay-return/index.ts','supabase/seed_demo.sql',
 'README_SUPABASE.md','local.properties.example'
]
errors=[]
for rel in requirements:
 if not (ROOT/rel).is_file(): errors.append('Thiếu file '+rel)
for rel in ('firestore.rules','firebase.json','functions','app/google-services.json'):
 if (ROOT/rel).exists():errors.append('Firebase artifact remains: '+rel)
for f in java:
 s=f.read_text(encoding='utf8')
 for pat in (r'\bFirebaseFirestore\b',r'\bFirebaseAuth\b',r'\bFirebaseFunctions\b',r'import\s+com\.google\.firebase'):
  if re.search(pat,s):errors.append(f'{f.name} còn {pat}')
new=(BASE/'supabase/SupaTables.java').read_text(encoding='utf8')
view_names=re.findall(r'NAMES\.put\("([^"]+)","api_([^"]+)"\)',new)
if len(view_names)!=17:errors.append(f'Số view ánh xạ là {len(view_names)}, cần 17')
if (BASE/'supabase/SupaQuery.java').read_text().find('app_documents')>=0:errors.append('SupaQuery còn app_documents')
if (BASE/'supabase/SupaDocumentRef.java').read_text().find('app_documents')>=0:errors.append('SupaDocumentRef còn app_documents')
edge=(ROOT/'supabase/functions/store/index.ts').read_text(encoding='utf8')
for action in ['createPayment','manageUser','xu_ly_cua_hang']:
 if action not in edge:errors.append('Chức năng Edge thiếu '+action)
if 'app_documents' in edge:errors.append('Edge Function còn phụ thuộc app_documents')
print('Số file Java:',len(java),'| Ánh xạ collection:',len(view_names),'| Lỗi kiểm tra tĩnh:',len(errors))
for error in errors: print('ERROR:',error)
sys.exit(1 if errors else 0)
