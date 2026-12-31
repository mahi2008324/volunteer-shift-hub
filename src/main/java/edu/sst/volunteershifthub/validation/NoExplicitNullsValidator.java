package edu.sst.volunteershifthub.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Set;

public class NoExplicitNullsValidator implements ConstraintValidator<NoExplicitNulls, PartialUpdate> {

    @Override
    public boolean isValid(PartialUpdate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        Set<String> nullFields = value.explicitNullFields();
        if (nullFields.isEmpty()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        for (String field : nullFields) {
            // Report the violation on the field itself so it appears in the errors map.
            context.buildConstraintViolationWithTemplate(field + " must not be null")
                    .addPropertyNode(field)
                    .addConstraintViolation();
        }
        return false;
    }
}
