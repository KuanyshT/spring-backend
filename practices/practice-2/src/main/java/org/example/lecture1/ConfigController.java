package org.example.lecture1;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ConfigController {

    private final AppProperties appProperties;

    @GetMapping("/config")
    public AppProperties config() {
        return appProperties;
    }
}
