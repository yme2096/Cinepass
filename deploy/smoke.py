import urllib.request as http, json, secrets,datetime,urllib.error
import sys
url=sys.argv[1].rstrip('/')
def req(path,data=None,token=None,method=None,expected=200):
    headers={'Content-Type':'application/json'}
    if token: headers['Authorization']='Bearer '+token
    r=http.Request(url+path,None if data is None else json.dumps(data).encode(),headers,method=method)
    try:
        with http.urlopen(r,timeout=60) as response:
            print(path,response.status)
            assert response.status in ([200,201] if expected==200 else [expected])
            b=response.read()
            return json.loads(b) if b else None
    except urllib.error.HTTPError as e:
        print(path,e.code)
        if e.code!=expected: raise
def account():
    a={'email':secrets.token_hex(8)+'@example.com','password':secrets.token_hex(12)}
    req('/api/auth/register',dict(a,name='Demo QA'))
    return req('/api/auth/login',a)['token']
movies=req('/api/movies')
assert len(movies)>0
t=account()
uid=req('/api/users/me',token=t)['id']
day=datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=5.5))).date()
shows=req('/api/shows?movieId=1&date='+str(day))
show=shows[-1]['id']
path='/api/shows/%s/seats'%show
seat=next(x['seatNumber'] for x in req(path) if x['status']=='AVAILABLE')
booking={'movieId':1,'userId':uid,'showId':show,'seatNumbers':[seat],'paymentMethod':'UPI'}
b=req('/api/bookings',booking,t)
assert b['status']=='CONFIRMED' and b['userId']==uid
assert req('/api/bookings',token=t)[0]['id']==b['id']
req('/api/bookings',booking,t,expected=409)
other=account()
assert req('/api/bookings',token=other)==[]
cancel='/api/bookings/%s/cancel'%b['id']
req(cancel,token=other,method='PUT',expected=404)
assert req(cancel,token=t,method='PUT')['status']=='CANCELLED'
assert any(x['seatNumber']==seat and x['status']=='AVAILABLE' for x in req(path))
print('PASS')
