package com.grocery.exception;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.grocery.category.domain.CategoryInUseException;
import com.grocery.category.domain.CategoryNotFoundException;
import com.grocery.category.domain.DuplicateCategoryNameException;
import com.grocery.category.domain.InvalidCategoryNameException;
import com.grocery.category.domain.InvalidCategoryNamesException;
import com.grocery.grocery.domain.DuplicateGroceryItemNameException;
import com.grocery.grocery.domain.GroceryItemNotFoundException;
import com.grocery.grocery.domain.GroceryRuleViolationException;
import com.grocery.grocery.domain.InvalidGroceryItemException;
import com.grocery.response.ApiErrorResponse;
import com.grocery.response.ApiErrorResponse.ApiError;
import com.grocery.response.ApiErrorResponse.FieldViolation;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception,
                                                             HttpServletRequest request) {
        List<FieldViolation> fields = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request, fields);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadable(HttpMessageNotReadableException exception,
                                                             HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(NoResourceFoundException exception, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "The requested resource does not exist.", request, null);
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleCategoryNotFound(CategoryNotFoundException exception,
                                                                   HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "The requested resource does not exist.", request, null);
    }

    @ExceptionHandler(DuplicateCategoryNameException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateName(DuplicateCategoryNameException exception,
                                                                HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "DUPLICATE_NAME", "A category with this name already exists.", request, null);
    }

    @ExceptionHandler(CategoryInUseException.class)
    public ResponseEntity<ApiErrorResponse> handleCategoryInUse(CategoryInUseException exception,
                                                                HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "CATEGORY_IN_USE",
                "Active grocery items still use this category.", request, null);
    }

    @ExceptionHandler(InvalidCategoryNameException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCategoryName(InvalidCategoryNameException exception,
                                                                      HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request,
                List.of(new FieldViolation("name", exception.getMessage())));
    }

    @ExceptionHandler(InvalidCategoryNamesException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCategoryNames(InvalidCategoryNamesException exception,
                                                                       HttpServletRequest request) {
        List<FieldViolation> fields = exception.violations().stream()
                .map(violation -> new FieldViolation(violation.field(), violation.message()))
                .toList();
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request, fields);
    }

    @ExceptionHandler(GroceryItemNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleGroceryItemNotFound(GroceryItemNotFoundException exception,
                                                                      HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "The requested resource does not exist.", request, null);
    }

    @ExceptionHandler(DuplicateGroceryItemNameException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateGroceryItem(DuplicateGroceryItemNameException exception,
                                                                       HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "DUPLICATE_NAME",
                "A grocery item with this name already exists in the category.", request, null);
    }

    @ExceptionHandler(GroceryRuleViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleGroceryRule(GroceryRuleViolationException exception,
                                                              HttpServletRequest request) {
        return error(HttpStatus.UNPROCESSABLE_CONTENT, "RULE_VIOLATION", exception.getMessage(), request, null);
    }

    @ExceptionHandler(InvalidGroceryItemException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidGroceryItem(InvalidGroceryItemException exception,
                                                                     HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request,
                List.of(new FieldViolation(exception.field(), exception.getMessage())));
    }

    @ExceptionHandler(RequestValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleRequestValidation(RequestValidationException exception,
                                                                    HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request, exception.fields());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception,
                                                               HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.", request,
                List.of(new FieldViolation(exception.getName(), "must be a valid value")));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        log.error("Unhandled error correlationId={}", request.getAttribute(CorrelationIdFilter.CORRELATION_ID), exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "The request could not be completed.", request, null);
    }

    private ResponseEntity<ApiErrorResponse> error(HttpStatus status, String code, String message,
                                                   HttpServletRequest request, List<FieldViolation> fields) {
        String correlationId = String.valueOf(request.getAttribute(CorrelationIdFilter.CORRELATION_ID));
        if ("null".equals(correlationId)) {
            correlationId = null;
        }
        return ResponseEntity.status(status)
                .body(new ApiErrorResponse(new ApiError(code, message, correlationId, fields)));
    }
}
