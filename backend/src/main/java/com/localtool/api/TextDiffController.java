package com.localtool.api;

import com.localtool.text.TextDiffService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TextDiffController {

    private final TextDiffService textDiffService;

    public TextDiffController(TextDiffService textDiffService) {
        this.textDiffService = textDiffService;
    }

    @PostMapping("/text-compare")
    public CompareResponse compare(@RequestBody CompareRequest request) {
        return textDiffService.compare(request.textLeft(), request.textRight());
    }
}