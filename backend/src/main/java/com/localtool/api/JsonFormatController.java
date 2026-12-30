package com.localtool.api;

import com.localtool.text.JsonFormatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;

@RestController
@RequestMapping("/api")
public class JsonFormatController {

    private final JsonFormatService jsonFormatService;

    public JsonFormatController(JsonFormatService jsonFormatService) {
        this.jsonFormatService = jsonFormatService;
    }

    @PostMapping("/json-format")
    public ResponseEntity<JsonFormatResponse> format(@RequestBody JsonFormatRequest request) {
        try {
            return ResponseEntity.ok(
                    new JsonFormatResponse(jsonFormatService.format(request.text()), null));
        } catch (JacksonException e) {
            return ResponseEntity.badRequest()
                    .body(new JsonFormatResponse(null, e.getOriginalMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(new JsonFormatResponse(null, e.getMessage()));
        }
    }
}