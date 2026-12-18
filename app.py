import json, mimetypes, os, re, secrets, sqlite3, time
from pathlib import Path
from wsgiref.simple_server import make_server

WEB = Path(__file__).parent / 'web'
CHIPS = [1000,5000,10000,50000,100000,500000,1000000,-1]
rng = secrets.SystemRandom()


def deal(g):
    deck = list(range(52))
    rng.shuffle(deck)
    g.update(order=deck,h=[sorted(deck[i:i+13]) for i in range(0,52,13)], turn=g['king'],
             trump=None, pile=[], tricks=[0,0], last=[], since=time.time())


def legal(g):
    hand = g['h'][g['turn']]
    if g['trump'] is None:
        return list(range(4))
    return (g['pile'] and [c for c in hand if c//13 == g['pile'][0][1]//13]) or hand


def play(g, c):
    if type(c) != int or c not in legal(g):
        raise ValueError
    i = g['turn']
    g.update(since=time.time(), last=[])
    if g['trump'] is None:
        g['trump'] = c
        return
    g['h'][i].remove(c)
    p = g['pile']
    p.append([i,c])
    g['turn'] = (i+1)%4
    if len(p)<4:
        return
    winner = max(p,key=lambda x:(x[1]//13==g['trump'], x[1]//13==p[0][1]//13,x[1]%13))[0]
    g.update(turn=winner,last=p,pile=[])
    t = winner%2
    g['tricks'][t]+=1
    if g['tricks'][t]==7:
        g['score'][t]+=1 if g['tricks'][1-t] else (2 if t==g['king']%2 else 3)
        if g['score'][t]>=7:
            g['win']=t
        else:
            g['king']=(g['king']+int(t!=g['king']%2))%4
            deal(g)


def api(d, db):
    key = d['key']
    if not isinstance(key,str) or not re.fullmatch('[a-f0-9]{32}',key):
        raise ValueError
    db.execute('BEGIN IMMEDIATE')
    db.execute('INSERT OR IGNORE INTO users VALUES (?,0,NULL)',(key,))
    points, room = db.execute('SELECT points,room FROM users WHERE id=?',(key,)).fetchone()
    action = d.get('action')
    if action=='daily':
        db.execute('CREATE TABLE IF NOT EXISTS daily(id TEXT PRIMARY KEY,day INTEGER)')
        day=int((time.time()+12600)//86400)
        row=db.execute('SELECT day FROM daily WHERE id=?',(key,)).fetchone()
        if row and row[0]>=day:
            return dict(points=points,reward=0)
        db.execute('INSERT OR REPLACE INTO daily VALUES (?,?)',(key,day))
        db.execute('UPDATE users SET points=points+5000 WHERE id=? AND points>=0',(key,))
        return dict(points=points+5000 if points>=0 else points,reward=5000)
    if action=='leave' and room:
        old=json.loads(db.execute('SELECT state FROM games WHERE id=?',(room,)).fetchone()[0])
        if 'win' not in old:
            old['ids'][old['ids'].index(key)]=None
            if any(old['ids']):
                db.execute('UPDATE games SET state=? WHERE id=?',(json.dumps(old),room))
            else:
                db.execute('DELETE FROM games WHERE id=?',(room,))
        db.execute('UPDATE users SET room=NULL WHERE id=?',(key,))
        room=None
    if not room and action in ('join','private','quick'):
        chip=d['chip']
        if type(d["avatar"])!=int or chip not in CHIPS or type(chip)!=int or d['avatar'] not in range(1,6):
            raise ValueError
        if action=='join':
            room=str(d['code'])
        else:
            row=db.execute('SELECT id FROM games WHERE open=?',(chip,)).fetchone() if action=='quick' else None
            room=row[0] if row else secrets.token_hex(4)
            if not row:
                g=dict(ids=[],players=[],score=[0,0],king=rng.randrange(4),chip=chip)
                db.execute('INSERT INTO games VALUES (?,?,?)',(room,json.dumps(g),chip if action=='quick' else None))
        db.execute('UPDATE users SET room=? WHERE id=?',(room,key))
    if not room:
        return dict(points=points)
    row=db.execute('SELECT state,open FROM games WHERE id=?',(room,)).fetchone()
    if not row:
        raise ValueError
    g, pool=json.loads(row[0]),row[1]
    if action=='join' and key not in g['ids'] and g['chip']==-1 and chip!=-1:
        raise ValueError
    ids=g['ids']
    if key not in ids:
        if 'h' in g or None not in ids and len(ids)>=4:
            raise ValueError
        seat=ids.index(None) if None in ids else len(ids)
        if seat==len(ids):
            ids.append(None)
            g['players'].append(None)
        ids[seat]=key
        g['players'][seat]=[str(d['name'])[:14],d['avatar']]
        if g['chip']==-1:
            points=-1
            db.execute('UPDATE users SET points=-1 WHERE id=?',(key,))
    me=ids.index(key)
    if 'h' not in g and (sum(map(bool,ids))==4 or action=='bots' and me==next(i for i,v in enumerate(ids) if v)):
        while len(ids)<4:
            ids.append(None)
            g['players'].append(None)
        deal(g)
        pool=None
    if 'h' in g and 'win' not in g:
        if action=='play' and g['turn']==me and d['step']==g.get('step',0):
            play(g,d['card'])
            g['step']=g.get('step',0)+1
        elif time.time()-g['since']>(35 if ids[g['turn']] else 0.85):
            play(g,rng.choice(legal(g)))
            g['step']=g.get('step',0)+1
        if 'win' in g:
            for uid in ids[g['win']::2]:
                db.execute('UPDATE users SET points=points+? WHERE id=? AND points>=0',(g['chip'],uid))
            points=db.execute('SELECT points FROM users WHERE id=?',(key,)).fetchone()[0]
    db.execute('UPDATE games SET state=?,open=? WHERE id=?',(json.dumps(g),pool,room))
    out=dict(g,me=me,room=room,points=points,host=me==next(i for i,v in enumerate(ids) if v))
    del out['ids']
    out.pop("order",None)
    out['players']=[p if uid else (['ربات',i+1] if 'h' in g else None) for i,(uid,p) in enumerate(zip(ids,g['players']))]
    if 'h' in g:
        out['hand']=out.pop('h')[me]
        if g['trump'] is None:
            out['hand']=sorted(g['h'][me],key=lambda c:g['order'].index(c))[:5] if me==g['king'] else []
        out['allowed']=legal(g) if me==g['turn'] and 'win' not in g else []
    return out


def application(env,start):
    path=env['PATH_INFO']
    status='200 OK'
    headers=[('Cache-Control','no-store')]
    if path=='/api':
        if env.get('HTTP_ORIGIN')=='null':
            headers.extend([('Access-Control-Allow-Origin','null'),('Access-Control-Allow-Headers','Content-Type'),('Access-Control-Allow-Methods','POST')])
        if env['REQUEST_METHOD']=='OPTIONS':
            start('204 No Content',headers)
            return []
        mime='application/json'
        try:
            if env['REQUEST_METHOD']!='POST' or env.get('CONTENT_TYPE')!='application/json':
                raise ValueError
            d=json.loads(env['wsgi.input'].read(min(2048,int(env['CONTENT_LENGTH']))))
            db=sqlite3.connect(os.getenv('HOKM_DB','hokm.db'))
            with db:
                db.execute('CREATE TABLE IF NOT EXISTS users(id TEXT PRIMARY KEY,points INTEGER,room TEXT)')
                db.execute('CREATE TABLE IF NOT EXISTS games(id TEXT PRIMARY KEY,state TEXT,open INTEGER)')
                body=json.dumps(api(d,db)).encode()
            db.close()
        except (ValueError,KeyError,TypeError):
            status,body='400 Bad Request',b'{}'
    else:
        f=WEB/(path[1:] or 'index.html')
        if f.parent!=WEB or not f.is_file():
            status,body,mime='404 Not Found',b'', 'text/plain'
        else:
            body,mime=f.read_bytes(),mimetypes.guess_type(f.name)[0]
    start(status,headers+[('Content-Type',mime)])
    return [body]


if __name__=='__main__':
    make_server('0.0.0.0',int(os.getenv('PORT','4676')),application).serve_forever()
