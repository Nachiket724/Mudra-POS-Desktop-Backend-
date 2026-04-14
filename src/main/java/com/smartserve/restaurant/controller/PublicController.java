package com.smartserve.restaurant.controller;

import com.smartserve.restaurant.dto.PublicOrderRequestDTO;
import com.smartserve.restaurant.entity.CustomerSession;
import com.smartserve.restaurant.service.CustomerSessionService;
import com.smartserve.restaurant.service.OrderService;
import com.smartserve.restaurant.service.TableService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final TableService tableService;
    private final CustomerSessionService customerSessionService;
    private final OrderService orderService;

    @PostMapping("/session/start")
    public ResponseEntity<String> startSession(@RequestParam String token, @RequestParam String phone) {
        return ResponseEntity.ok(customerSessionService.startSession(token, phone));
    }

    @PostMapping("/order")
    public ResponseEntity<String> placeOrder(@RequestBody PublicOrderRequestDTO publicOrderRequestDTO) {
        return ResponseEntity.ok(orderService.placeOrder(publicOrderRequestDTO));
    }

}
