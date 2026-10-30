package com.tacticalarena.api.rooms;

import com.tacticalarena.api.matches.PlayRequest;
import com.tacticalarena.api.matches.TacticalReveal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Two managers on one match (D-091). The first creates a room and plays Blue; the second joins with the code and plays
 * Red. Each request after that carries the manager's seat token in {@code X-Seat-Token}; clients poll the room view
 * while waiting for the other manager.
 */
@RestController
@RequestMapping("/api/rooms")
public class RoomController {
    static final String TOKEN = "X-Seat-Token";
    private final RoomService rooms;

    public RoomController(RoomService rooms) {
        this.rooms = rooms;
    }

    @PostMapping
    public Seat create(@RequestBody RoomSide side) {
        return rooms.create(side);
    }

    /** This computer's private-network addresses, for invite links that work from other devices on the same network. */
    @GetMapping("/addresses")
    public List<String> addresses() {
        return rooms.lanAddresses();
    }

    @PostMapping("/{code}/join")
    public Seat join(@PathVariable String code, @RequestBody RoomSide side) {
        return rooms.join(code, side);
    }

    @GetMapping("/{code}")
    public RoomView view(@PathVariable String code, @RequestHeader(value = TOKEN, required = false) String token,
                         @RequestParam(defaultValue = "0") int from) {
        return rooms.view(code, token, from);
    }

    @PostMapping("/{code}/orders")
    public RoomView seal(@PathVariable String code, @RequestHeader(value = TOKEN, required = false) String token,
                         @RequestBody PlayRequest.RoundOrders orders) {
        return rooms.seal(code, token, orders);
    }

    @GetMapping("/{code}/reveal")
    public TacticalReveal reveal(@PathVariable String code, @RequestHeader(value = TOKEN, required = false) String token) {
        return rooms.reveal(code, token);
    }
}
