
package com.devtrack.backend.exception;

public class OtpVerificationException
        extends BadRequestException {

    public OtpVerificationException(String message) {

        super(message);
    }
}
