package com.solveon.dto.user;

import jakarta.validation.constraints.Pattern;

public record UpdateSettingsRequest(
        @Pattern(regexp = "^(dark|light)$", message = "Theme must be dark or light")
        String themePreference,
        Boolean notifySolutions,
        Boolean notifyComments,
        Boolean notifyMessages,
        Boolean notifyUpvotes,
        String primaryDomainSlug,
        Boolean aiAutoTriage
) {}
