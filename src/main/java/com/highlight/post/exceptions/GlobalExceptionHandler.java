package com.highlight.post.exceptions;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends Exception {

    private static final String FLASH_MESSAGE = "message";

    @ExceptionHandler(MultipartException.class)
    public String handleError1(MultipartException e, RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(FLASH_MESSAGE, e.getCause().getMessage());
        return e.getCause().getMessage();

    }

    @ExceptionHandler(DataIngestionException.class)
    public String handleError1(DataIngestionException e, RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(FLASH_MESSAGE, e.getCause().getMessage());
        return e.getCause().getMessage();

    }

    @ExceptionHandler(InternalServerError.class)
    public String handleError1(InternalServerError e, RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(FLASH_MESSAGE, e.getCause().getMessage());
        return e.getCause().getMessage();

    }

    @ExceptionHandler(ProcessingException.class)
    public String handleError1(ProcessingException e, RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(FLASH_MESSAGE, e.getCause().getMessage());
        return e.getCause().getMessage();

    }

    @ExceptionHandler(CustomIllegalArgumentException.class)
    public String handleCustomIllegalArgumentException(CustomIllegalArgumentException e, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(FLASH_MESSAGE, e.getCause().getMessage());
        return e.getCause().getMessage();
    }
}
