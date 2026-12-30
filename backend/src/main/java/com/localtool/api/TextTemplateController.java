package com.localtool.api;

import com.localtool.api.TextTemplateApi.ErrorResponse;
import com.localtool.api.TextTemplateApi.RenderRequest;
import com.localtool.api.TextTemplateApi.RenderResponse;
import com.localtool.api.TextTemplateApi.SaveRequest;
import com.localtool.api.TextTemplateApi.TemplateResponse;
import com.localtool.text.InvalidTemplateException;
import com.localtool.text.TemplateNotFoundException;
import com.localtool.text.TextTemplate;
import com.localtool.text.TextTemplateService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api/text-templates")
public class TextTemplateController {

    private final TextTemplateService service;

    public TextTemplateController(TextTemplateService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<TemplateResponse>> list() {
        List<TemplateResponse> templates = service.list().stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(templates);
    }

    @PostMapping
    public ResponseEntity<TemplateResponse> create(@RequestBody SaveRequest request) {
        TextTemplate created = service.create(request.title(), request.content());
        return ResponseEntity.status(201).body(toResponse(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TemplateResponse> update(@PathVariable UUID id,
            @RequestBody SaveRequest request) {
        TextTemplate updated = service.update(id, request.title(), request.content());
        return ResponseEntity.ok(toResponse(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/render")
    public ResponseEntity<RenderResponse> render(@PathVariable UUID id,
            @RequestBody RenderRequest request) {
        String result = service.render(id, request.values());
        return ResponseEntity.ok(new RenderResponse(result));
    }

    @ExceptionHandler(InvalidTemplateException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTemplate(InvalidTemplateException exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse(exception.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse("Malformed request body."));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse("Invalid template id."));
    }

    @ExceptionHandler(TemplateNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(TemplateNotFoundException exception) {
        return ResponseEntity.status(404).body(new ErrorResponse("Template not found."));
    }

    private TemplateResponse toResponse(TextTemplate template) {
        return new TemplateResponse(template.id(), template.title(), template.content(),
                service.variables(template.content()));
    }
}