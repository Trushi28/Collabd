package io.collabd.crdt;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = InsertOperation.class, name = "INSERT"),
        @JsonSubTypes.Type(value = DeleteOperation.class, name = "DELETE")
})
public sealed interface CrdtOperation permits DeleteOperation, InsertOperation {
    String documentId();
    String operationId();
    String actor();
    long timestamp();
}
