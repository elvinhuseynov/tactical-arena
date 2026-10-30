# Proposal: three future team instructions

**Status:** proposal only. Nothing here is playable or implemented. Each needs a PROPOSED row in `DECISIONS.md` and owner approval before engine work starts.

**Current orders:**
- build-up (Short/Mixed/Direct);
- defensive block (Low/Mid/High);
- attack focus (Left/Centre/Right/Balanced);
- defensive width (Narrow/Balanced/Wide);
- after regain (Counter/Secure);
- a targeted order.

## 1. Pressing behaviour: Conservative / Balanced / Aggressive

**Football meaning:** how hard and how many players engage the ball, separate from where the block stands.

**Overlap today:** the defensive block sets both the block height and the number of pressers. `Pressing.lowOwnHalf…highOppHalf` gives 1-0, 2-1 and 2-2, with at least 3 in the own third. So "High" today means high *and* aggressive.

**Expected engine behaviour if added:**
- **Separate the two:** block = height and compactness only; pressing = number of pressers and trigger distance.
- **Conservative:** one presser, engaging only within ~8 m.
- **Balanced:** today's MID counts.
- **Aggressive:** two or three pressers, engaging earlier. Sprint cost (`Stamina.sprintFactor`) and the bypassed-presser delay (D-083) already price it.
- **Config:** pressers per half per setting, and an engage distance per setting.

**Testing complexity:** high.
- It changes the meaning of an existing order. Every report and bot threshold built on "High" would need re-deriving (D-039).
- A deep block with aggressive pressing, or a high block with conservative pressing, are new combinations that need realism checks (stamina by posture, goals from high regains).

## 2. Attacking support: Cautious / Balanced / Commit

**Football meaning:** how many players join attacks in settled possession, and how many stay back as rest defence.

**Overlap today:**
- After regain: Counter pushes full-backs and central midfielders forward, but only in the regain window.
- D-088 (candidate) already adds a rest-defence minimum for Counter.
- Build-up's runner offsets also decide how far forward runners stay.

**Expected engine behaviour if added:**
- A settled-possession push for full-backs and central midfielders, plus a rest-defence minimum: Cautious 6 behind the ball, Balanced 5, Commit 4.
- This would reuse `counterCommitters` and `Exposure` (D-087), so committing more raises the decision-maker's own loss cost.

**Testing complexity:** medium.
- Interacts with Counter/Secure. Counter + Commit would be the most exposed plan, so the transition trace (`lab transitions`) and P1 recovery runs must show that exposure costs something.

## 3. Attacking width: Narrow / Balanced / Wide

**Football meaning:** how wide the team spreads with the ball, as opposed to without it.

**Overlap today:**
- Attack focus shifts midfielders and wingers toward one channel or squeezes them centrally (`centerFocusSqueeze`).
- In possession, width otherwise comes from the formation slots.
- Defensive width covers only out of possession.

**Expected engine behaviour if added:**
- A multiplier on in-possession lateral spread, like `widthNarrow…widthWide` out of possession.
- Wide would stretch the opponent's block, creating crossing chances (D-082) and fewer central overloads.
- It must be checked against attack focus: Centre focus with Wide width is contradictory and needs a precedence rule.

**Testing complexity:** medium.
- Interacts with crossing volume, the focus matrix and the local-numbers term (D-085).

## Cost of adding all three
- **Plan space:** 216 → 5,832 plans. The D-084 gate's 18- and 12-plan matrices would no longer cover the game.
- **Validation:** the two-stage method (screen then confirm on fresh seeds, `lab validate216`) scales, but a full screen at today's 10 pairs per pairing would need about 340 million matches (17 million pairings × 20). The gate would have to sample plans or work per control family.
- **Recommendation:** add at most one at a time, starting with **attacking support**. It has the clearest football meaning, reuses D-087 and D-088, and its failure mode (unpunished exposure) is already measured.
