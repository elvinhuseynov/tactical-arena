import { createFixture } from '../../dist/packages/game-data/src/index.js';
import { assertFormationsAreLegal, validateMatchState } from '../../dist/packages/match-engine/src/index.js';
import { zoneId } from '../../dist/packages/match-engine/src/zones.js';

const fixture = createFixture();
assertFormationsAreLegal();
validateMatchState(fixture);
console.log('Tactical Arena — Week 1 Fixture Validator');
console.log(`Round ${fixture.roundIndex + 1}/10; score ${fixture.score.BLUE}:${fixture.score.RED}`);
for (const id of ['BLUE', 'RED']) {
  console.log(`\n${id} (${fixture.activeOrders[id].formation}):`);
  for (const p of fixture.players.filter(p=>p.teamId === id)) {
    console.log(`  ${p.id.padEnd(22)} ${p.position.padEnd(2)} ${zoneId(p.zone).padEnd(28)} (${p.x},${p.y}) ${p.name}`);
  }
}
console.log('\n22-player fixture validated. No match actions/goals are simulated in Week 1.');
