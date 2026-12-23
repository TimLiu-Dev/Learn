from lesson import *
C=dict(
 slug='optional-raft-consensus', key='cm2027_lesson_52', tags='systems springboot', badge='OPTIONAL',
 title='Lesson 52 — Optional: Raft and Consensus', short='Lesson 52 · Raft',
 eyebrow='Optional · Beyond the JVM · Lesson 52', h1='Raft: How Servers Agree Although Some Are Dead',
 sub='etcd (inside Kubernetes), Kafka\'s controllers and CockroachDB use Raft. By the end you can explain how five servers elect a leader, when a write is really saved, and why it survives two crashes.',
 summary='How servers elect a leader and agree on one order of writes, although some of them are dead.',
 practice='watch '+link('https://thesecretlivesofdata.com/raft/','The Secret Lives of Data: Raft')+' (10 minutes, animated). Then open the simulator on '+link('https://raft.github.io/','raft.github.io')+' and stop the leader.',
 ask='<em>"Be a Raft cluster of five. I will break things, and you tell me what happens."</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://raft.github.io/raft.pdf','In Search of an Understandable Consensus Algorithm')+', sections 5.1 to 5.4. It was written to be understood.</p><p>More, if you like it: '+link('https://eli.thegreenplace.net/2020/implementing-raft-part-0-introduction/','Implementing Raft in Go')+' and '+link('https://etcd.io/docs/v3.6/learning/','How etcd works')+'.</p>',
 model='''      <h2>One Idea: The Majority</h2>
      <p class="section-lead">Any two majorities of the same group share at least one server. So a new decision always meets someone who remembers the old one.</p>'''
 +table(['Servers','Majority','May fail'],[['3','2','1'],['4','3','1'],['5','3','2']])
 +'''<p>Four servers are no better than three. That is why clusters have an odd number.</p>
      <h3>1. Elect a leader</h3>
      <p>Everyone starts as a <strong>follower</strong>. The leader sends a heartbeat many times a second. A follower that hears nothing for a random time (150 to 300ms in the paper) becomes a <strong>candidate</strong>. It raises the <strong>term</strong>, a number that only grows, votes for itself, and asks the others. Each server has <strong>one vote per term</strong>. A majority makes a leader. Because the waiting time is random, two rarely start together.</p>
      <h3>2. Copy the log</h3>
      <p>All writes go to the leader. It adds the write to its log and sends it to the followers. When a <strong>majority</strong> has stored it, the entry is <strong>committed</strong>, and the leader answers "saved".</p>
      <h3>3. Never lose a committed entry</h3>
      <p>A server refuses to vote for a candidate whose log is <strong>older</strong> than its own. A committed entry is on a majority, and a winner needs a majority. So somebody in that group has the entry, and would refuse a candidate without it.</p>
      <h3>You know this already</h3>'''
 +table(['Raft','In this course'],[
  ['The term','A fencing token (Lesson 18): an old leader with a lower number is refused'],
  ['One leader orders all writes','An actor, or a Kafka partition (Lessons 10 and 25)'],
  ['The log','An outbox: write it down first, then act'],
  ['No majority, no writes','Consistent instead of available (CAP, Lesson 18)']])
 +'<div class="callout tip"><strong>Do not write your own Raft at work.</strong> Use etcd, ZooKeeper or your database. Know it so that you understand why your cluster stops when 2 of 3 servers are gone, and why that is right.</div>',
 sim_h='Five Servers', sim_lead='Predict whether a write can still be saved.',
 sim={
  'crash':dict(label='The leader crashes',lanes=['S1','S2','S3','S4','S5'],verdict='A short pause, then a new leader with every committed write.',steps=S(
   ('','S1 leads in term 1. x=5 is stored on three servers: committed.','ta:leader x=5','tb:x=5','tb:x=5','idle:','idle:'),
   ('bad','S1 dies. No more heartbeats.','bad:dead','tb:x=5','tb:x=5','idle:','idle:'),
   ('warn','S4 wakes up first and asks for votes in term 2. S2 and S3 refuse: its log is older.','bad:dead','sw:no','sw:no','sw:candidate','tb:yes'),
   ('good','S2 tries in term 3, and gets the votes of S3, S4 and S5.','bad:dead','ta:leader x=5','tb:yes','tb:yes','tb:yes'),
   ('good','S2 copies its log to the others. x=5 has survived.','bad:dead','ta:leader x=5','tb:x=5','tb:x=5','tb:x=5'))),
  'split':dict(label='The network splits',lanes=['S1','S2','S3','S4','S5'],verdict='The smaller side cannot commit anything. There are never two truths.',steps=S(
   ('','S1 leads. The network splits: S1 and S2 on one side, the rest on the other.','ta:leader t1','tb:follower','idle:?','idle:?','idle:?'),
   ('','S3 gets 3 of 5 votes, and leads in term 2.','ta:leader t1','tb:follower','ta:leader t2','tb:follower','tb:follower'),
   ('warn','A client writes to S1. It reaches 2 of 5, so it is never committed.','sw:y=1 waits','sw:y=1 waits','ta:leader t2','tb:follower','tb:follower'),
   ('good','The network heals. S1 sees term 2, steps down, and drops y=1.','tb:follower','tb:follower','ta:leader t2','tb:follower','tb:follower')))},
 compare=[('Choosing one server for a job','TRAP: decide alone','''val alive = servers.filter { ping(it) }
if (me == alive.min()) runJob()
// When the network splits, each side has a
// "smallest" server, and the job runs twice.''','PATTERN: ask a system that has consensus','''// etcd, ZooKeeper, or one database row:
val lease = etcd.grant(ttl = 10.seconds)
if (etcd.putIfAbsent("leader", me, lease)) {
    runJob(fencing = etcd.revision("leader"))
}
// The number protects you if you are too slow.
// (Simplified: real clients have longer names.)''')],
 after_compare='',
 labs=[
  lab('LAB 52.1 · VOTING','Vote Like a Raft Server','Implement <code>handleVote(state, req)</code>.','<code>state</code> is <code>{ term, votedFor, lastTerm, lastIndex }</code>, and <code>req</code> is <code>{ term, candidate, lastTerm, lastIndex }</code>. Return <code>true</code> or <code>false</code>, and change <code>state</code>. Refuse an older term. A newer term is adopted, and clears <code>votedFor</code>. Vote only if you have not voted for <strong>someone else</strong> in this term, and the candidate\'s log is at least as new: a higher <code>lastTerm</code> wins, and with equal terms, a <code>lastIndex</code> that is at least yours.','lab_52_1_vote.js','handleVote',
   'function handleVote(state, req) {\n  if (req.term < state.term) return false;\n  state.term = req.term;\n  state.votedFor = req.candidate; // BUG: votes twice, and for old logs\n  return true;\n}',
   ['If req.term > state.term: set state.term, and set votedFor to null. Do this even if you refuse later.','upToDate = req.lastTerm > state.lastTerm || (req.lastTerm === state.lastTerm && req.lastIndex >= state.lastIndex)','The same candidate may ask twice, because messages get lost: votedFor === req.candidate is fine.'],
   'function handleVote(state, req) {\n  if (req.term < state.term) return false;\n  if (req.term > state.term) {\n    state.term = req.term;\n    state.votedFor = null;\n  }\n  const free = state.votedFor === null || state.votedFor === req.candidate;\n  const upToDate = req.lastTerm > state.lastTerm ||\n    (req.lastTerm === state.lastTerm && req.lastIndex >= state.lastIndex);\n  if (!free || !upToDate) return false;\n  state.votedFor = req.candidate;\n  return true;\n}',
   '// term and votedFor must be saved to DISK before you answer.\n// If not, a server that restarts could vote twice in one term,\n// and there could be two leaders.',
   '''async (fn) => { const st = (o) => ({ term: 1, votedFor: null, lastTerm: 1, lastIndex: 5, ...o }); const rq = (o) => ({ term: 2, candidate: 'B', lastTerm: 1, lastIndex: 5, ...o }); return runTestCases([
          { name: 'A newer term with a good log gets the vote', run: () => { const s = st({ votedFor: 'A' }); assertEq(fn(s, rq({})), true); assertEq(s.term, 2); assertEq(s.votedFor, 'B'); } },
          { name: 'One vote per term', run: () => { const s = st({}); assertEq(fn(s, rq({ candidate: 'B' })), true); assertEq(fn(s, rq({ candidate: 'C' })), false); assertEq(fn(s, rq({ candidate: 'B' })), true, 'A repeated request gets the same answer'); } },
          { name: 'Refuses an old term', run: () => { const s = st({ term: 3 }); assertEq(fn(s, rq({})), false); assertEq(s.term, 3); } },
          { name: 'Refuses an old log, but learns the term', run: () => { const s = st({}); assertEq(fn(s, rq({ lastIndex: 4 })), false); assertEq(s.term, 2); assertEq(s.votedFor, null); } },
          { name: 'A newer last term beats a longer log', run: () => { assertEq(fn(st({}), rq({ term: 4, lastTerm: 3, lastIndex: 1 })), true); assertEq(fn(st({ lastTerm: 2 }), rq({ term: 4, lastTerm: 1, lastIndex: 99 })), false); } }
        ]); }''')],
 quizzes=[
  q('1. Why do clusters have 3 or 5 servers, and rarely 4?','',['A vote with 4 servers always ends in a draw','Each server of a pair must know its partner','Four servers survive no more failures than three','Raft does not work with an even number at all'],2,['A draw is possible, but not always, and it is simply repeated.','Raft has no pairs.','The majority of 4 is 3, so only one may fail.','It works. It is just not worth it.']),
  q('2. When may the leader tell the client that a write is saved?','',['When a majority has stored the write','When all the servers have stored the write','When the leader itself has stored the write','When the next heartbeat has been sent out'],0,['Then it survives the loss of any minority.','One dead server would stop everything.','It could die a moment later.','A heartbeat alone proves nothing.']),
  q('3. A split leaves 2 of 5 servers with the old leader. What happens to writes on that side?','',['They are saved, and merged with the others later','They are never committed, so they are not lost data','They are sent to the other side through the clients','They are saved, and the other side is overwritten'],1,['Raft never merges. CRDTs do that (Lesson 18).','The client never got a "saved", so nothing was promised.','The clients do not carry data between servers.','The majority wins, and not the older leader.']),
  q('4. Which idea from this course is closest to a Raft term?','',['A cache expiry time','A semaphore permit','A coroutine context','A fencing token'],3,['It is a time, and terms contain no time.','It limits how many may enter.','It carries settings for a coroutine.','A growing number, by which old owners are recognised and refused.'])])
