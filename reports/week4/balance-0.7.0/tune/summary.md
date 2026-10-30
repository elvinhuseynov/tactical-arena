# Suite `tune`

engine `0.6.5-zone-v0`, balance `balance-0.6.5-unvalidated`, config hash `3cdd9005806d6484`, 200 pairs per matchup, base seed 1.

Coordinate descent (D-072 method, D-084 objective): 200 pairs per sweep control, 30 pairs per matrix cell, tuning seeds only; fixed plans and PASSIVE sides, never bot-vs-bot.

| Step | Objective | Sweep | Matrix | Focus matrix | Realism | Goals / shots / completion | Matrix best worst | Focus best worst |
|---|---:|---:|---:|---:|---:|---|---:|---:|
| start | 0.3172 | 0.1631 | 0.1361 | 0.0181 | 0.0000 | 2.65 / 27.5 / 84.4% | 0.567 | 0.492 |
| pass 1 choice.counterProgressBoost 0.230 → 0.330 ACCEPT | 0.2499 | 0.1972 | 0.0347 | 0.0181 | 0.0000 | 2.65 / 27.5 / 84.4% | 0.492 | 0.492 |
| pass 1 choice.counterProgressBoost 0.330 → 0.430 ACCEPT | 0.1980 | 0.1800 | 0.0000 | 0.0181 | 0.0000 | 2.65 / 27.5 / 84.4% | 0.433 | 0.492 |
| pass 1 choice.counterProgressBoost 0.430 → 0.530 reject | 0.2354 | 0.1951 | 0.0222 | 0.0181 | 0.0000 | 2.65 / 27.5 / 84.4% | 0.483 | 0.492 |
| pass 1 movement.counterCommitUnits 2400 → 3000 reject | 0.2934 | 0.1753 | 0.1000 | 0.0181 | 0.0000 | 2.65 / 27.5 / 84.4% | 0.550 | 0.492 |
| pass 1 movement.counterCommitUnits 2400 → 1800 reject | 0.3026 | 0.1672 | 0.1174 | 0.0181 | 0.0000 | 2.65 / 27.5 / 84.4% | 0.558 | 0.492 |
| pass 1 choice.secureSafetyBoost 0.800 → 1.100 reject | 0.2172 | 0.2102 | 0.0000 | 0.0069 | 0.0000 | 2.83 / 27.8 / 85.0% | 0.433 | 0.475 |
| pass 1 choice.secureSafetyBoost 0.800 → 0.500 ACCEPT | 0.1367 | 0.1193 | 0.0000 | 0.0174 | 0.0001 | 2.89 / 28.4 / 83.6% | 0.433 | 0.492 |
| pass 1 choice.secureSafetyBoost 0.500 → 0.200 ACCEPT | 0.1100 | 0.1099 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.433 | 0.450 |
| pass 1 choice.secureSafetyBoost 0.200 → 0 reject | 0.1376 | 0.0924 | 0.0000 | 0.0451 | 0.0000 | 2.86 / 28.2 / 81.9% | 0.433 | 0.517 |
| pass 1 choice.regainWindowSeconds 12 → 15 reject | 0.2347 | 0.1160 | 0.1174 | 0.0000 | 0.0014 | 2.97 / 29.2 / 82.7% | 0.558 | 0.442 |
| pass 1 choice.regainWindowSeconds 12 → 9 reject | 0.1997 | 0.1039 | 0.0840 | 0.0118 | 0.0000 | 2.82 / 27.7 / 82.5% | 0.542 | 0.483 |
| pass 1 choice.preferredLengthShortM 10 → 12 reject | 0.1179 | 0.1179 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.433 | 0.450 |
| pass 1 choice.preferredLengthShortM 10 → 8 reject | 0.1122 | 0.1122 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 choice.preferredLengthDirectM 28 → 31 reject | 0.2418 | 0.1057 | 0.1361 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.567 | 0.450 |
| pass 1 choice.preferredLengthDirectM 28 → 25 reject | 0.2246 | 0.1072 | 0.1174 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.558 | 0.450 |
| pass 1 choice.lengthPenaltyPer10m 0.800 → 1 reject | 0.2241 | 0.1241 | 0.1000 | 0.0000 | 0.0000 | 2.56 / 26.9 / 83.9% | 0.550 | 0.417 |
| pass 1 choice.lengthPenaltyPer10m 0.800 → 0.600 reject | 0.3236 | 0.0991 | 0.1778 | 0.0340 | 0.0127 | 3.18 / 30.3 / 80.5% | 0.583 | 0.508 |
| pass 1 movement.runnerLineOffsetDirect -120 → 0 reject | 0.2611 | 0.1048 | 0.1562 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.575 | 0.450 |
| pass 1 movement.runnerLineOffsetDirect -120 → -270 reject | 0.1435 | 0.1010 | 0.0424 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.500 | 0.450 |
| pass 1 movement.runnerLineOffsetShort -900 → -700 ACCEPT | 0.1005 | 0.1004 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.433 | 0.450 |
| pass 1 movement.runnerLineOffsetShort -700 → -500 ACCEPT | 0.0954 | 0.0953 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 movement.runnerLineOffsetShort -500 → -300 ACCEPT | 0.0947 | 0.0946 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 movement.postureShiftHigh 900 → 1200 reject | 0.1053 | 0.0879 | 0.0174 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.492 | 0.450 |
| pass 1 movement.postureShiftHigh 900 → 600 reject | 0.1134 | 0.1133 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.442 | 0.450 |
| pass 1 movement.compactHigh 0.950 → 1 reject | 0.0985 | 0.0985 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.433 | 0.450 |
| pass 1 movement.compactHigh 0.950 → 0.850 reject | 0.1067 | 0.1067 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 movement.forwardFollowHigh 1 → 0.800 reject | 0.1030 | 0.1029 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 movement.widthWide 0.950 → 1 reject | 0.1002 | 0.1001 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 movement.widthWide 0.950 → 0.900 ACCEPT | 0.0908 | 0.0908 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 movement.widthWide 0.900 → 0.850 ACCEPT | 0.0828 | 0.0827 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 movement.widthWide 0.850 → 0.800 ACCEPT | 0.0823 | 0.0822 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 choice.targetDefender 0.350 → 0.500 ACCEPT | 0.0806 | 0.0805 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 choice.targetDefender 0.500 → 0.650 reject | 0.0827 | 0.0827 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 1 choice.shotBias -1.200 → -1 reject | 0.3059 | 0.0840 | 0.2007 | 0.0035 | 0.0177 | 3.07 / 33.0 / 82.5% | 0.592 | 0.467 |
| pass 1 choice.shotBias -1.200 → -1.400 reject | 0.1582 | 0.0791 | 0.0347 | 0.0444 | 0.0000 | 2.52 / 23.9 / 82.4% | 0.508 | 0.517 |
| pass 1 shooting.bias 2.120 → 2.170 reject | 0.1061 | 0.0862 | 0.0174 | 0.0014 | 0.0012 | 2.98 / 28.8 / 82.4% | 0.492 | 0.458 |
| pass 1 shooting.bias 2.120 → 2.070 reject | 0.1874 | 0.0874 | 0.1000 | 0.0000 | 0.0000 | 2.67 / 27.9 / 82.5% | 0.550 | 0.450 |
| pass 2 choice.counterProgressBoost 0.430 → 0.480 reject | 0.1519 | 0.0678 | 0.0840 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.542 | 0.450 |
| pass 2 choice.counterProgressBoost 0.430 → 0.380 reject | 0.1535 | 0.0833 | 0.0701 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.533 | 0.450 |
| pass 2 movement.counterCommitUnits 2400 → 2700 reject | 0.1610 | 0.0915 | 0.0694 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.533 | 0.450 |
| pass 2 movement.counterCommitUnits 2400 → 2100 reject | 0.1090 | 0.0742 | 0.0347 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.492 | 0.450 |
| pass 2 choice.secureSafetyBoost 0.200 → 0.350 reject | 0.1083 | 0.0901 | 0.0007 | 0.0174 | 0.0002 | 2.94 / 28.0 / 83.1% | 0.458 | 0.492 |
| pass 2 choice.secureSafetyBoost 0.200 → 0.050 reject | 0.0829 | 0.0795 | 0.0007 | 0.0028 | 0.0000 | 2.75 / 27.8 / 82.0% | 0.458 | 0.467 |
| pass 2 choice.regainWindowSeconds 12 → 13.500 reject | 0.1435 | 0.0694 | 0.0556 | 0.0174 | 0.0011 | 2.99 / 28.5 / 82.6% | 0.517 | 0.483 |
| pass 2 choice.regainWindowSeconds 12 → 10.500 reject | 0.2290 | 0.0991 | 0.1174 | 0.0125 | 0.0000 | 2.76 / 27.4 / 82.5% | 0.558 | 0.475 |
| pass 2 choice.preferredLengthShortM 10 → 11 reject | 0.0813 | 0.0806 | 0.0007 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.458 | 0.450 |
| pass 2 choice.preferredLengthShortM 10 → 9 reject | 0.0813 | 0.0805 | 0.0007 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.458 | 0.450 |
| pass 2 choice.preferredLengthDirectM 28 → 29.500 reject | 0.1785 | 0.0785 | 0.1000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.550 | 0.450 |
| pass 2 choice.preferredLengthDirectM 28 → 26.500 reject | 0.0868 | 0.0840 | 0.0028 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.467 | 0.450 |
| pass 2 choice.lengthPenaltyPer10m 0.800 → 0.900 reject | 0.2977 | 0.0893 | 0.1361 | 0.0722 | 0.0000 | 2.59 / 27.3 / 83.4% | 0.567 | 0.533 |
| pass 2 choice.lengthPenaltyPer10m 0.800 → 0.700 reject | 0.1734 | 0.0655 | 0.1000 | 0.0028 | 0.0051 | 3.08 / 29.4 / 81.8% | 0.550 | 0.467 |
| pass 2 movement.runnerLineOffsetDirect -120 → -45 reject | 0.2109 | 0.0748 | 0.1361 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.567 | 0.450 |
| pass 2 movement.runnerLineOffsetDirect -120 → -195 reject | 0.1172 | 0.0803 | 0.0368 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.508 | 0.450 |
| pass 2 movement.runnerLineOffsetShort -300 → -400 reject | 0.0806 | 0.0805 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 2 movement.postureShiftHigh 900 → 1050 reject | 0.0817 | 0.0817 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 2 movement.postureShiftHigh 900 → 750 reject | 0.0919 | 0.0918 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.442 | 0.450 |
| pass 2 movement.compactHigh 0.950 → 1 reject | 0.0845 | 0.0844 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.433 | 0.450 |
| pass 2 movement.compactHigh 0.950 → 0.900 reject | 0.0900 | 0.0899 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.442 | 0.450 |
| pass 2 movement.forwardFollowHigh 1 → 0.900 reject | 0.0848 | 0.0847 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.442 | 0.450 |
| pass 2 movement.widthWide 0.800 → 0.825 reject | 0.0806 | 0.0806 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.417 |
| pass 2 choice.targetDefender 0.500 → 0.575 reject | 0.0847 | 0.0847 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 2 choice.targetDefender 0.500 → 0.425 ACCEPT | 0.0782 | 0.0781 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 2 choice.targetDefender 0.425 → 0.350 reject | 0.0823 | 0.0822 | 0.0000 | 0.0000 | 0.0001 | 2.88 / 28.3 / 82.6% | 0.450 | 0.450 |
| pass 2 choice.shotBias -1.200 → -1.100 reject | 0.1513 | 0.0764 | 0.0701 | 0.0007 | 0.0041 | 2.93 / 30.7 / 82.4% | 0.533 | 0.458 |
| pass 2 choice.shotBias -1.200 → -1.300 reject | 0.2587 | 0.0997 | 0.1361 | 0.0229 | 0.0000 | 2.67 / 26.1 / 82.7% | 0.567 | 0.492 |
| pass 2 shooting.bias 2.120 → 2.145 reject | 0.1154 | 0.0849 | 0.0174 | 0.0125 | 0.0006 | 2.96 / 28.5 / 82.6% | 0.483 | 0.483 |
| pass 2 shooting.bias 2.120 → 2.095 reject | 0.1038 | 0.0760 | 0.0250 | 0.0028 | 0.0000 | 2.81 / 28.2 / 82.6% | 0.500 | 0.467 |

## Current values

| Coefficient | Value |
|---|---:|
| `choice.counterProgressBoost` | 0.430 |
| `movement.counterCommitUnits` | 2400 |
| `choice.secureSafetyBoost` | 0.200 |
| `choice.regainWindowSeconds` | 12 |
| `choice.preferredLengthShortM` | 10 |
| `choice.preferredLengthDirectM` | 28 |
| `choice.lengthPenaltyPer10m` | 0.800 |
| `movement.runnerLineOffsetDirect` | -120 |
| `movement.runnerLineOffsetShort` | -300 |
| `movement.postureShiftHigh` | 900 |
| `movement.compactHigh` | 0.950 |
| `movement.forwardFollowHigh` | 1 |
| `movement.widthWide` | 0.800 |
| `choice.targetDefender` | 0.425 |
| `choice.shotBias` | -1.200 |
| `shooting.bias` | 2.120 |

## Last scored single controls

| Control | Points share |
|---|---:|
| buildUp=SHORT | 0.524 |
| buildUp=DIRECT | 0.593 |
| defensivePosture=LOW | 0.508 |
| defensivePosture=HIGH | 0.365 |
| attackFocus=LEFT | 0.526 |
| attackFocus=CENTER | 0.546 |
| attackFocus=RIGHT | 0.514 |
| defensiveWidth=NARROW | 0.530 |
| defensiveWidth=WIDE | 0.500 |
| afterRegain=COUNTER | 0.696 |
| targetedOrder=MARK_STRIKER | 0.523 |
| targetedOrder=TARGET_CB | 0.575 |

Matrix gate: FAIL: best worst-matchup 0.500 (D-M-BB-C, needs ≤ 0.45), equilibrium support 1 (needs ≥ 3), largest weight 100.0% (needs ≤ 50%)

Focus gate: FAIL: best worst-matchup 0.467 (M-M-BN-S, needs ≤ 0.45), equilibrium support 3 (needs ≥ 3), largest weight 44.0% (needs ≤ 50%)
