package shop.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.UUID;
import shop.service.UserService;
import shop.model.User;
import shop.dto.OrderDTO;
import shop.dto.OrderRequestDTO;
import shop.mapper.OrderMapper;
import shop.model.Order;
import shop.service.OrderService;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderMapper orderMapper;
    private final UserService userService;

    @PostMapping
    public ResponseEntity<OrderDTO> createOrder(
            @Valid @RequestBody OrderRequestDTO request,
            Authentication authentication) {

        User user = userService.findByUsername(
                authentication.getName());

        if (!user.getId().equals(request.userId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cannot create an order for another user");
        }

        Order order = orderService.createOrder(
                orderMapper.toModel(request));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderMapper.toDTO(order));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(
            @PathVariable UUID id) {

        orderService.deleteOrder(id);

        return ResponseEntity.noContent().build();
    }
}