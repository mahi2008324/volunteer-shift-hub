package edu.sst.volunteershifthub.exception;

public class DuplicateOrganizerProfileEmailException extends RuntimeException {

    public DuplicateOrganizerProfileEmailException(String email) {
        super("Contact email is already in use: " + email);
    }
}
