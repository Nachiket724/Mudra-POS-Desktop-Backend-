package com.smartserve.restaurant.common.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartserve.restaurant.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    /**
     * Log an audit entry with raw string before/after values.
     */
    public void log(String action, String entityType, Long entityId,
                    Long targetUserId, String beforeValue, String afterValue) {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        Long performedByUserId = SecurityUtil.getCurrentUser().getId();

        AuditLog auditLog = AuditLog.builder()
                .restaurantId(restaurantId)
                .performedByUserId(performedByUserId)
                .targetUserId(targetUserId)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .beforeValue(beforeValue)
                .afterValue(afterValue)
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(auditLog);
        log.info("Audit log: action={}, entityType={}, entityId={}, performedBy={}, restaurant={}",
                action, entityType, entityId, performedByUserId, restaurantId);
    }

    /**
     * Log an audit entry, serializing before/after objects to JSON using Jackson ObjectMapper.
     */
    public void logWithObjects(String action, String entityType, Long entityId,
                               Long targetUserId, Object beforeObj, Object afterObj) {
        String beforeValue = serializeToJson(beforeObj);
        String afterValue = serializeToJson(afterObj);
        log(action, entityType, entityId, targetUserId, beforeValue, afterValue);
    }

    private String serializeToJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize audit log value: {}", e.getMessage());
            return obj.toString();
        }
    }
}
