package com.highlight.post.aop;

import com.highlight.post.entity.response.CommonResponse;
import com.highlight.post.util.DefaultCommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import java.security.Principal;

@Slf4j
@Aspect
@Component
public class ReelsControllerAspect {
    private static final String TOKEN_ERROR_MESSAGE = "Token should not be empty";

    // Updated pointcut to include both controllers
    @Pointcut("(within(com.highlight.post.controller.ReelsController) || " +
            "within(com.highlight.post.controller.CommentController)) && " +
            "@annotation(com.highlight.post.annotation.TrackExecutionTime)")
    public void controllerMethods() {}

    @Around("controllerMethods()")
    public Mono<CommonResponse> handlePrincipalValidationAndLogging(ProceedingJoinPoint joinPoint) throws Throwable {
        // Find Principal parameter
        Principal principal = findPrincipalParameter(joinPoint.getArgs());

        // Validate principal
        if (principal == null || principal.getName().isEmpty()) {
            return createErrorResponse("Token is not recognized", TOKEN_ERROR_MESSAGE);
        }

        // Log method entry
        logMethodEntry(joinPoint, principal);

        try {
            Object result = joinPoint.proceed();

            if (result instanceof Mono) {
                return handleMonoResult((Mono<?>) result, joinPoint);
            }

            return Mono.just((CommonResponse) result);
        } catch (Exception e) {
            return handleException(e, joinPoint);
        }
    }

    private Principal findPrincipalParameter(Object[] args) {
        for (Object arg : args) {
            if (arg instanceof Principal principal) {
                return principal;
            }
        }
        return null;
    }

    private Mono<CommonResponse> createErrorResponse(String message, String error) {
        CommonResponse errorResponse = new CommonResponse();
        return DefaultCommonResponse.errorOccurredMsg(
                errorResponse,
                message,
                error
        );
    }

    private void logMethodEntry(ProceedingJoinPoint joinPoint, Principal principal) {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        log.info("LOG :: {}::{} API called by user: {}", className, methodName, principal.getName());
    }

    @SuppressWarnings("unchecked")
    private Mono<CommonResponse> handleMonoResult(Mono<?> resultMono, ProceedingJoinPoint joinPoint) {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String errorMessage = String.format("Error occurred in %s.%s", className, methodName);

        return ((Mono<CommonResponse>) resultMono)
                .onErrorResume(e -> {
                    log.error("Error in {}: {}", methodName, e.getMessage(), e);
                    return createErrorResponse(errorMessage, e.getMessage());
                });
    }

    private Mono<CommonResponse> handleException(Exception e, ProceedingJoinPoint joinPoint) {
        String methodName = joinPoint.getSignature().getName();
        log.error("Unexpected error in {}: {}", methodName, e.getMessage(), e);
        return createErrorResponse(
                "Unexpected error occurred in " + methodName,
                e.getMessage()
        );
    }
}