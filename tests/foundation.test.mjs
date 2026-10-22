import test from 'node:test';
import assert from 'node:assert/strict';
import { createFixture } from '../dist/packages/game-data/src/index.js';
import { validateOrders } from '../dist/packages/tactics/src/index.js';
import { validateMatchState, publicMatchView, nextRandom, randomSequence, assertFormationsAreLegal, ALL_ZONES, FORMATION_SLOTS } from '../dist/packages/match-engine/src/index.js';
import { ROUND_SECONDS, HALF_TIME_SECONDS, FULL_TIME_SECONDS } from '../dist/packages/shared-types/src/index.js';

test('each legal formation has 11 unique slots with one goalkeeper', () => {
  assert.doesNotThrow(assertFormationsAreLegal);
  for (const slots of Object.values(FORMATION_SLOTS)) {
    assert.equal(slots.length, 11);
    assert.equal(slots.filter(p => p.position === 'GK').length, 1);
  }
  assert.equal(ALL_ZONES.length,20);
  assert.equal(new Set(ALL_ZONES.map(z => `${z.band}:${z.lane}`)).size,20);
});

test('creates 22 independently represented footballers with valid attributes', () => {
  for (const formations of [['4-3-3','4-4-2'], ['4-2-3-1','4-3-3']]) {
    const s = createFixture({ blueFormation: formations[0], redFormation: formations[1] });
    assert.doesNotThrow(() => validateMatchState(s));
    assert.equal(s.players.length,22);
    assert.equal(new Set(s.players.map(x=>x.id)).size,22);
  }
});

test('preserves expected halftime after five of ten nine-minute rounds', () => {
  assert.equal(ROUND_SECONDS * 5, HALF_TIME_SECONDS);
  assert.equal(ROUND_SECONDS * 10, FULL_TIME_SECONDS);
});

test('serializable seeded RNG is repeatable', () => {
  assert.deepEqual(randomSequence(2026,100), randomSequence(2026,100));
  assert.notDeepEqual(randomSequence(2026,12), randomSequence(2027,12));
  const first = nextRandom(123);
  assert.equal(nextRandom(123).value, first.value);
  assert.equal(nextRandom(first.state).value, randomSequence(123,2)[1]);
});

test('validates orders and rejects illegal targets or fake tactics', () => {
  const s = createFixture();
  const blue = structuredClone(s.activeOrders.BLUE);
  assert.doesNotThrow(() => validateOrders(blue,'BLUE',s));
  assert.throws(()=>validateOrders({ ...blue, tactics: { ...blue.tactics, buildUp: 'CHEAT' } },'BLUE',s));
  assert.throws(()=>validateOrders({ ...blue, targetedOrder: { type:'MARK_PLAYER', targetOpponentPlayerId: s.players[0].id } },'BLUE',s));
  const redCB = s.players.find(p=>p.teamId==='RED'&&p.position==='CB');
  assert.ok(redCB);
  assert.doesNotThrow(()=>validateOrders({ ...blue, targetedOrder: { type:'TARGET_DEFENDER', targetOpponentPlayerId: redCB.id } },'BLUE',s));
});

test('public projection never contains seed or secret orders', () => {
  const s = createFixture();
  const pub = publicMatchView(s);
  assert.equal(Object.hasOwn(pub,'activeOrders'), false);
  assert.equal(Object.hasOwn(pub,'rngState'), false);
  assert.equal(pub.players.length, 22);
  assert.equal(pub.score.BLUE, 0);
});

test('rejects invalid fixture states', () => {
  const s = createFixture();
  s.players[0].energy = -1;
  assert.throws(() => validateMatchState(s), /Invalid energy/);
});
