package com.tbpvital.weight;

import com.tbpvital.weight.dto.CreateWeightRequest;
import com.tbpvital.weight.dto.WeightResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/weight")
public class WeightController {

    private final WeightService weightService;

    public WeightController(WeightService weightService) {
        this.weightService = weightService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WeightResponse createWeight(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateWeightRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return weightService.createWeight(userId, request);
    }

    @GetMapping
    public List<WeightResponse> getWeightHistory(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return weightService.getWeightHistory(userId);
    }

    @GetMapping("/{id}")
    public WeightResponse getWeightById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return weightService.getWeightById(userId, id);
    }

    @PutMapping("/{id}")
    public WeightResponse updateWeight(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody CreateWeightRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return weightService.updateWeight(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWeight(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        weightService.deleteWeight(userId, id);
    }
}
