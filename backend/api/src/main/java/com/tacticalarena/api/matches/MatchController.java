package com.tacticalarena.api.matches;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Simulates whole matches for the match viewer. {@code POST /api/matches} returns only public shapes;
 * the orders behind them come from {@code POST /api/matches/reveal}, which the viewer calls once its replay
 * reaches full time. Both run the match to full time before responding, so the reveal never precedes it.
 */
@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final MatchService matches;

    public MatchController(MatchService matches) {
        this.matches = matches;
    }

    @PostMapping
    public MatchReplay simulate(@RequestBody MatchSetup setup) {
        return matches.replay(setup);
    }

    @PostMapping("/reveal")
    public TacticalReveal reveal(@RequestBody MatchSetup setup) {
        return matches.reveal(setup);
    }

    /** Round-by-round play against a bot (D-078): your orders for rounds 1..k in, round k out. */
    @PostMapping("/play")
    public PlayRound play(@RequestBody PlayRequest request) {
        return matches.playRound(request);
    }

    /** Both plans of a round-by-round match, once all ten rounds have been played. */
    @PostMapping("/play/reveal")
    public TacticalReveal playReveal(@RequestBody PlayRequest request) {
        return matches.playReveal(request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalidSetup(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
