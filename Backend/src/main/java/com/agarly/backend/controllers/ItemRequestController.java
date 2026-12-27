package com.agarly.backend.controllers;

import com.agarly.backend.models.ItemRequest;
import com.agarly.backend.models.UserPrincipal;
import com.agarly.backend.services.ItemRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/item-requests")
@RequiredArgsConstructor
public class ItemRequestController {

    private final ItemRequestService itemRequestService;

    @GetMapping
    public ResponseEntity<List<ItemRequest>> getAllRequests() {
        return ResponseEntity.ok(itemRequestService.getAllRequests());
    }

    @GetMapping("/my")
    public ResponseEntity<List<ItemRequest>> getMyRequests(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(itemRequestService.getRequestsByUserId(principal.getId()));
    }

    @PostMapping
    public ResponseEntity<ItemRequest> createRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody ItemRequest request) {
        return ResponseEntity.ok(itemRequestService.createRequest(principal.getId(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        itemRequestService.deleteRequest(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemRequest> getRequestById(@PathVariable Long id) {
        return itemRequestService.getRequestById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
