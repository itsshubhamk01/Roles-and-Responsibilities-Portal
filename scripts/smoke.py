import json, urllib.request, urllib.error, sys
base=sys.argv[1] if len(sys.argv)>1 else 'http://localhost:8080'
def req(path, data=None, token=None):
    h={'Content-Type':'application/json'}
    if token:h['Authorization']='Bearer '+token
    return urllib.request.urlopen(urllib.request.Request(base+path,data=json.dumps(data).encode() if data is not None else None,headers=h))
def get(path, token=None):return json.load(req(path,token=token))
def login(email):return json.load(req('/api/auth/login',{'email':email,'password':'ChangeMe123!'}))['token']
def deny(path,token,status,data=None):
    try:req(path,data,token)
    except urllib.error.HTTPError as e:assert e.code==status,(path,e.code,status)
    else:raise AssertionError('Expected denied: '+path)
tokens={r:login(r+'@example.com') for r in ['admin','head','editor','management','viewer']}
a,h,c,m,e=[tokens[r] for r in ['admin','head','editor','management','viewer']]
all_roles=get('/api/roles',a); own=get('/api/roles',h)
assert len(all_roles)>=36 and len(own)==6 and all(r['division']=='Sales' for r in own)
assert len(get('/api/roles',c))==6 and len(get('/api/roles',m))==len(all_roles)
employee=get('/api/roles',e);assert len(employee)==1 and employee[0]['code']=='RR-002'
id=employee[0]['id'];other=next(r['id'] for r in own if r['id']!=id)
assert get('/api/roles/'+str(id),e)['history']==[]
deny('/api/roles/'+str(other),e,404)
for r in [h,c,m,e]:deny('/api/users',r,403)
deny('/api/reports/export',e,403);deny('/api/audit',e,403)
deny('/api/roles/'+str(id)+'/actions',e,403,{'action':'DRAFT','revision':employee[0]['revision']})
deny('/api/roles',m,403,dict(code='TEST-01',title='Check',division='Sales',businessGroup='B2C',vertical='Test',owner='Test'))
assert len(req('/api/reports/export', token=a).read())>100
print('PASS: all five accounts; global, division and assigned-role scopes; denial of unauthorized access, CSV export and employee activity privacy')
