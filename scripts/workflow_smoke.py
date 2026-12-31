"""Run against a disposable sample database: this creates a role, file and import record."""
import sys,uuid,json,urllib.request,urllib.error
class Response:
 def __init__(self,r):self.status_code=r.code;self.content=r.read();self.ok=200<=r.code<300;self.text=self.content.decode(errors='replace')
 def json(self):return json.loads(self.content)
 def raise_for_status(self):
  if not self.ok:raise RuntimeError((self.status_code,self.text))
class Requests:
 def request(self,method,url,headers=None,**kwargs):
  h=dict(headers or {});data=None
  if 'json' in kwargs:
   data=json.dumps(kwargs['json']).encode();h['Content-Type']='application/json'
  if 'files' in kwargs:
   boundary=uuid.uuid4().hex;parts=[]
   for field,v in kwargs['files'].items():
    name,content,*ctype=v;parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="{field}"; filename="{name}"\r\nContent-Type: {ctype[0] if ctype else "application/octet-stream"}\r\n\r\n'.encode()+content+b'\r\n')
   data=b''.join(parts)+f'--{boundary}--\r\n'.encode();h['Content-Type']='multipart/form-data; boundary='+boundary
  try:return Response(urllib.request.urlopen(urllib.request.Request(url,data=data,headers=h,method=method)))
  except urllib.error.HTTPError as e:return Response(e)
 def get(self,url,**kw):return self.request('GET',url,**kw)
 def post(self,url,**kw):return self.request('POST',url,**kw)
requests=Requests()
base=sys.argv[1] if len(sys.argv)>1 else 'http://localhost:8080'
def auth(email):
 r=requests.post(base+'/api/auth/login',json={'email':email,'password':'ChangeMe123!'});r.raise_for_status();return {'Authorization':'Bearer '+r.json()['token']}
admin=auth('admin@example.com');head=auth('head@example.com');editor=auth('editor@example.com');viewer=auth('viewer@example.com')
def get(p,h=admin):r=requests.get(base+'/api'+p,headers=h);r.raise_for_status();return r.json()
def post(p,h=admin,**kw):
 r=requests.post(base+'/api'+p,headers=h,**kw)
 assert r.ok,(r.status_code,r.text)
 return r.json()
code='TEST-'+uuid.uuid4().hex[:8].upper()
rec=post('/roles',json={'code':code,'title':'Workflow Verification','division':'Sales','businessGroup':'B2C','vertical':'Testing','owner':'Sales Head','summary':'Test responsibilities','documentRef':'','exceptionNote':''})
assert rec['status']=='NOT_CREATED'
id=rec['id']
def action(act,h,comment=''):
 r=get(f'/roles/{id}',h)['record']
 return post(f'/roles/{id}/actions',h,json={'action':act,'revision':r['revision'],'comment':comment})
assert action('DRAFT',editor)['status']=='PENDING'
pdf=b'%PDF-1.4\n% Fictional test signature only\n%%EOF'
doc=post(f'/roles/{id}/documents',editor,files={'file':('test.pdf',pdf,'application/pdf')})
r=requests.get(base+f'/api/roles/{id}/documents/{doc["id"]}',headers=editor);assert r.status_code==200 and r.content==pdf
r=requests.get(base+f'/api/roles/{id}/documents/{doc["id"]}',headers=viewer);assert r.status_code==404
assert action('SUBMIT',editor)['lifecycle']=='PENDING_VALIDATION'
r=requests.post(base+f'/api/roles/{id}/actions',headers=viewer,json={'action':'APPROVE','revision':get(f'/roles/{id}')['record']['revision']});assert r.status_code==404
assert action('REJECT',head,'Needs changes')['lifecycle']=='REJECTED'
assert action('SUBMIT',editor)['lifecycle']=='PENDING_VALIDATION'
assert action('APPROVE',head)['status']=='CURRENT'
assert get(f'/roles/{id}')['history'][0]['action']=='APPROVE'
print('PASS: role creation, draft, upload, authorized download, submit, viewer denial, reject, resubmit, approval, audit')
with open('../frontend/public/role-import-template.xlsx' if __import__('pathlib').Path('../frontend/public/role-import-template.xlsx').exists() else 'frontend/public/role-import-template.xlsx','rb') as f:template=f.read()
assert post('/imports',files={'file':('template.xlsx',template)})['inserted']==1
before=len(get('/roles'))
r=requests.post(base+'/api/imports',headers=admin,files={'file':('template.xlsx',template)})
assert r.status_code==400 and len(get('/roles'))==before
print('PASS: Excel import, duplicate rejection, no extra records')
