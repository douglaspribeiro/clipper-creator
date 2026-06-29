package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.youtube.YoutubeUrlParser;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class YoutubeUrlValidator implements ConstraintValidator<YoutubeUrl, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.isBlank() || YoutubeUrlParser.extractVideoId(value).isPresent();
    }
}
