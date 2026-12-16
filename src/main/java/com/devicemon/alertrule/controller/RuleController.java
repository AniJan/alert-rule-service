package com.devicemon.alertrule.controller;

import com.devicemon.alertrule.dto.RuleDtos.CreateRuleRequest;
import com.devicemon.alertrule.dto.RuleDtos.RuleResponse;
import com.devicemon.alertrule.dto.RuleDtos.UpdateRuleRequest;
import com.devicemon.alertrule.service.RuleService;
import com.devicemon.common.security.CurrentUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','CUSTOMER')")
    public ResponseEntity<RuleResponse> create(CurrentUser user, @Valid @RequestBody CreateRuleRequest req) {
        var rule = service.create(user, req.deviceId(), req.toCommand());
        return ResponseEntity.created(URI.create("/api/v1/rules/" + rule.getId()))
                .eTag("\"" + rule.getVersion() + "\"")
                .body(RuleResponse.from(rule));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CUSTOMER','TECHNICIAN')")
    public ResponseEntity<RuleResponse> get(CurrentUser user, @PathVariable UUID id) {
        var rule = service.get(user, id);
        return ResponseEntity.ok().eTag("\"" + rule.getVersion() + "\"").body(RuleResponse.from(rule));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','CUSTOMER','TECHNICIAN')")
    public Page<RuleResponse> search(CurrentUser user,
                                     @RequestParam(required = false) UUID deviceId,
                                     @RequestParam(required = false) String metricName,
                                     @PageableDefault(size = 50) Pageable pageable) {
        return service.search(user, deviceId, metricName, pageable).map(RuleResponse::from);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CUSTOMER')")
    public ResponseEntity<RuleResponse> update(CurrentUser user, @PathVariable UUID id,
                                               @RequestHeader(value = "If-Match", required = false) String ifMatch,
                                               @Valid @RequestBody UpdateRuleRequest req) {
        Long expected = ifMatch == null ? null : Long.parseLong(ifMatch.replace("W/", "").replace("\"", "").trim());
        var rule = service.update(user, id, expected, req.toCommand());
        return ResponseEntity.ok().eTag("\"" + rule.getVersion() + "\"").body(RuleResponse.from(rule));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CUSTOMER')")
    public ResponseEntity<Void> delete(CurrentUser user, @PathVariable UUID id) {
        service.delete(user, id);
        return ResponseEntity.noContent().build();
    }
}
