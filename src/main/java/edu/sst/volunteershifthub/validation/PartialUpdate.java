package edu.sst.volunteershifthub.validation;

import java.util.Set;

/** A PATCH body that knows which fields the client explicitly sent as null. */
public interface PartialUpdate {

    Set<String> explicitNullFields();
}
