package com.roti.ledger.settings;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsRepository settings;

    public SettingsController(SettingsRepository settings) {
        this.settings = settings;
    }

    @GetMapping
    public Settings get() {
        return settings.get();
    }

    /** Changes the price for NEW entries only. Old entries keep the price they were billed at. */
    @PutMapping
    public Settings update(@Valid @RequestBody Settings body) {
        return settings.update(body);
    }
}
