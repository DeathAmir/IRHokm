import sqlite3, unittest
from app import api, legal, play

class GameTest(unittest.TestCase):
    def test_match(self):
        db=sqlite3.connect(':memory:')
        db.executescript('CREATE TABLE users(id TEXT PRIMARY KEY,points INTEGER,room TEXT); CREATE TABLE games(id TEXT PRIMARY KEY,state TEXT,open INTEGER);')
        def call(i,action='state',**args):
            with db:
                return api(dict(key=str(i)*32,avatar=1,name='player',chip=5000,action=action,**args),db)
        for i in range(4):
            s=call(i,'quick')
        self.assertEqual(len(call(s['king'])['hand']),5)
        for _ in range(800):
            if 'win' in s:break
            i=s['turn']
            view=call(i)
            for field in ('ids','order','h'):
                self.assertNotIn(field,view)
            self.assertFalse(call((i+1)%4)['allowed'])
            s=call(i,'play',step=view.get('step',0),card=view['allowed'][0])
        self.assertGreaterEqual(s['score'][s['win']],7)
        for i in range(4):
            self.assertEqual(call(i)['points'],5000 if i%2==s['win'] else 0)

    def test_follow_and_trump(self):
        g=dict(turn=0,h=[[10],[12,17],[13],[51]],trump=1,pile=[],tricks=[0,0])
        play(g,10)
        self.assertEqual(legal(g),[12])
        self.assertRaises(ValueError,play,g,17)
        for c in [12,13,51]:play(g,c)
        self.assertEqual(g['turn'],2)

    def test_daily(self):
        db=sqlite3.connect(':memory:')
        db.execute('CREATE TABLE users(id TEXT PRIMARY KEY,points INTEGER,room TEXT)')
        for reward in (5000,0):
            with db:
                self.assertEqual(api(dict(key='b'*32,action='daily'),db),dict(points=5000,reward=reward))
        with db:
            db.execute('UPDATE users SET points=-1')
            db.execute('UPDATE daily SET day=day-1')
        with db:
            self.assertEqual(api(dict(key='b'*32,action='daily'),db)['points'],-1)
