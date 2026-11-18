package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.PlacementDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.PlacementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Placement outcomes. Authorisation is in {@link PlacementService}, because students and several staff roles share these URLs. */
@RestController
@RequestMapping("/api/placements")
public class PlacementController {

    private final PlacementService service;

    public PlacementController(PlacementService service) {
        this.service = service;
    }

    @GetMapping
    public List<PlacementView> list(@AuthenticationPrincipal UserPrincipal me, @RequestParam(required = false) Long departmentId) {
        return service.list(me, departmentId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlacementView add(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody PlacementInput in) {
        return service.add(me, in);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        service.delete(me, id);
    }
}
