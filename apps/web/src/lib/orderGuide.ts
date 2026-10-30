import type { TeamTactics } from '@tactical-arena/contracts';

/**
 * What each order does, for the planning screen. "In the engine" lines restate the documented control effects
 * (DECISIONS.md D-032 note and the rows it cites) with the engine's own numbers; trade-offs follow from those
 * mechanics. Nothing here claims an order wins more often: balance is measured separately (D-084).
 */
export type OrderOption<V extends string> = {
  value: V;
  label: string;
  /** One line a football fan recognises. */
  summary: string;
  engine: string[];
  tradeoffs: string[];
};

export type OrderGuide<K extends keyof TeamTactics = keyof TeamTactics> = {
  key: K;
  title: string;
  question: string;
  options: OrderOption<TeamTactics[K]>[];
};

const buildUp: OrderGuide<'buildUp'> = {
  key: 'buildUp', title: 'Build-up', question: 'How do you move the ball forward?',
  options: [
    {
      value: 'SHORT', label: 'Short', summary: 'Play out through short passes and players coming to the ball.',
      engine: ['Runners hold about 9.5 m short of the opponent’s last line.', 'Players prefer passes of about 10 m.'],
      tradeoffs: ['Shorter passes are completed more often: every extra 10 m lowers a pass’s odds.', 'Progress is slower, and fewer players wait beyond the defence.'],
    },
    {
      value: 'MIXED', label: 'Mixed', summary: 'A balance of short combinations and passes into space.',
      engine: ['Runners hold about 4 m short of the last line.', 'Players prefer passes of about 16 m.'],
      tradeoffs: ['Neither the safest nor the fastest way forward.'],
    },
    {
      value: 'DIRECT', label: 'Direct', summary: 'Get the ball forward early, often over the press.',
      engine: ['Runners stay on the opponent’s last line, ready to go in behind.', 'Players prefer passes of about 28 m.'],
      tradeoffs: [
        'Long passes are completed less often, and a long ball to a covered receiver becomes an aerial duel decided by heading.',
        'Skips a high press instead of playing through it.',
      ],
    },
  ],
};

const posture: OrderGuide<'defensivePosture'> = {
  key: 'defensivePosture', title: 'Without the ball', question: 'Where does your team defend?',
  options: [
    {
      value: 'LOW', label: 'Low block', summary: 'Drop deep and compact, protect the space behind.',
      engine: ['The block sits about 9.4 m deeper and tighter.', 'One player presses in your half, none in theirs (at least three near your own box).'],
      tradeoffs: ['Little space behind your defence and less running.', 'The opponent has time on the ball in midfield.'],
    },
    {
      value: 'MID', label: 'Mid block', summary: 'Hold a compact shape around halfway.',
      engine: ['Two players press in your half, one in theirs.', 'The block follows the ball partway into the opponent’s half.'],
      tradeoffs: ['A middle ground in both space conceded and running.'],
    },
    {
      value: 'HIGH', label: 'High press', summary: 'Push up and hunt the ball near their goal.',
      engine: ['The block sits about 9.4 m higher and follows the ball upfield.', 'Two players press everywhere.'],
      tradeoffs: [
        'Wins the ball higher up, closer to their goal.',
        'Pressing sprints drain energy faster, and a presser the ball gets past is left behind the play.',
        'Leaves space behind your back line.',
      ],
    },
  ],
};

const focus: OrderGuide<'attackFocus'> = {
  key: 'attackFocus', title: 'Attack through', question: 'Which channel do you attack?',
  options: [
    {
      value: 'LEFT', label: 'Left', summary: 'Overload the left flank.',
      engine: ['Midfielders and wingers shift about 7.5 m toward the left off the ball.', 'Passes into the left channel are preferred.'],
      tradeoffs: ['More players on one flank; the far side is thinner.'],
    },
    {
      value: 'CENTER', label: 'Centre', summary: 'Attack through the middle.',
      engine: ['Midfielders and wingers squeeze toward the centre.', 'Passes into the central channel are preferred.'],
      tradeoffs: ['Most direct route to goal, usually the most crowded.'],
    },
    {
      value: 'RIGHT', label: 'Right', summary: 'Overload the right flank.',
      engine: ['Midfielders and wingers shift about 7.5 m toward the right off the ball.', 'Passes into the right channel are preferred.'],
      tradeoffs: ['More players on one flank; the far side is thinner.'],
    },
    {
      value: 'BALANCED', label: 'Balanced', summary: 'Use the whole width as play allows.',
      engine: ['No shift and no channel preference; strikers are unaffected by focus in any case.'],
      tradeoffs: ['Harder for the opponent to predict, no extra numbers anywhere.'],
    },
  ],
};

const width: OrderGuide<'defensiveWidth'> = {
  key: 'defensiveWidth', title: 'Defensive width', question: 'How wide does your shape spread without the ball?',
  options: [
    {
      value: 'NARROW', label: 'Narrow', summary: 'Stay tight and protect the middle.',
      engine: ['Out of possession the shape spreads to 65% of its formation width.'],
      tradeoffs: ['Few gaps between players centrally; the flanks are open.'],
    },
    {
      value: 'BALANCED', label: 'Balanced', summary: 'The formation’s normal width.',
      engine: ['The shape spreads to 80% of its formation width.'],
      tradeoffs: ['No flank or centre left especially open.'],
    },
    {
      value: 'WIDE', label: 'Wide', summary: 'Cover the flanks.',
      engine: ['The shape spreads to 95% of its formation width.'],
      tradeoffs: ['Wide attacks and crosses meet a defender sooner; gaps open between players in the middle.'],
    },
  ],
};

const regain: OrderGuide<'afterRegain'> = {
  key: 'afterRegain', title: 'After winning it', question: 'What happens the moment you win the ball?',
  options: [
    {
      value: 'COUNTER', label: 'Counter', summary: 'Attack at once, before they reorganise.',
      engine: [
        'For up to 12 s after winning the ball, full-backs and central midfielders push about 25 m forward.',
        'Forward passes are valued more highly in that window.',
      ],
      tradeoffs: ['Gets the ball away from your goal quickly.', 'If the attack breaks down, the players who pushed forward have ground to make up.'],
    },
    {
      value: 'SECURE', label: 'Secure', summary: 'Keep the ball first, attack once settled.',
      engine: [
        'For up to 12 s after winning the ball, the back line holds within about 31 m of your goal and central midfielders within about 47 m.',
        'Safer passes are valued more highly in that window.',
      ],
      tradeoffs: ['Fewer players caught upfield if the ball is lost.', 'Fewer runners forward to exploit a disorganised opponent.'],
    },
  ],
};

/** The five team orders in the order the planning screen shows them. */
export const ORDER_GUIDE = [buildUp, posture, focus, width, regain] as const;
